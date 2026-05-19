package com.example.attendtrack;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Gestion des présences par session + SMS via Tunisie Telecom. */
public class AttendanceActivity extends AppCompatActivity {

    private static final String TAG          = "AttendTrack_SMS";
    private static final String DESTINATAIRE = "92119750";
    private static final String TUNTEL_MCC   = "605";
    private static final String TUNTEL_MNC   = "02";

    private static final String[] SMS_PERMISSIONS = {
            android.Manifest.permission.SEND_SMS,
            android.Manifest.permission.READ_PHONE_STATE
    };
    private static final int PERM_CODE = 1;

    RecyclerView      recyclerView;
    StudentAdapter    adapter;
    List<Student>     students;
    DatabaseReference attendanceRef;  // pointe vers attendance/{teacherUid}/{sessionId}
    Button            btnSms;
    TextView          tvSessionDate;
    String            sessionId;
    String            teacherUid;     // uid reçu depuis TeacherDashboardActivity via Intent

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance);

        recyclerView  = findViewById(R.id.recyclerViewAttendance);
        tvSessionDate = findViewById(R.id.tvSessionDate);
        btnSms        = findViewById(R.id.btnSms);

        // Récupère l'uid transmis par TeacherDashboardActivity via Intent.putExtra()
        teacherUid = getIntent().getStringExtra("teacherUid");

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        students = new ArrayList<>();

        loadSession(todayString());
        tvSessionDate.setOnClickListener(v -> pickSessionDate());
        btnSms.setOnClickListener(v -> checkPermissionsAndSend());
    }

    // ── Session ───────────────────────────────────────────────────────

    /** Charge la session sous attendance/{teacherUid}/{date} — données isolées par enseignant. */
    private void loadSession(String date) {
        sessionId     = date;
        attendanceRef = FirebaseDatabase.getInstance()
                .getReference("attendance")
                .child(teacherUid)   // ← chaque enseignant écrit sous son propre uid
                .child(sessionId);
        tvSessionDate.setText("Session: " + sessionId + "  ✏️");
        adapter = new StudentAdapter(students, attendanceRef);
        recyclerView.setAdapter(adapter);
        loadStudentsWithAttendance();
    }

    /** DatePickerDialog : calendrier système pour naviguer vers une session passée. */
    private void pickSessionDate() {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this,
                (v, y, m, d) -> loadSession(
                        String.format(Locale.getDefault(), "%04d-%02d-%02d", y, m + 1, d)),
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    /**
     * Lecture unique Firebase sur deux nœuds :
     * attendance/{teacherUid}/{sessionId} × users/ → liste avec état présence.
     * uid absent du nœud attendance = absent par défaut.
     */
    private void loadStudentsWithAttendance() {
        attendanceRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapAtt) {
                FirebaseDatabase.getInstance().getReference("users")
                        .addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(DataSnapshot snapUsers) {
                                students.clear();
                                for (DataSnapshot child : snapUsers.getChildren()) {
                                    if (!"student".equals(child.child("role").getValue(String.class)))
                                        continue;
                                    String uid      = child.getKey();
                                    String name     = child.child("name").getValue(String.class);
                                    Boolean present = snapAtt.child(uid).getValue(Boolean.class);
                                    students.add(new Student(uid,
                                            name != null ? name : "Unknown",
                                            Boolean.TRUE.equals(present)));
                                }
                                adapter.notifyDataSetChanged();
                            }
                            @Override public void onCancelled(DatabaseError e) { toast("Erreur étudiants"); }
                        });
            }
            @Override public void onCancelled(DatabaseError e) { toast("Erreur attendance"); }
        });
    }

    // ── SMS ───────────────────────────────────────────────────────────

    /** Vérifie les permissions runtime avant envoi (exigées depuis Android 6). */
    private void checkPermissionsAndSend() {
        boolean hasSms   = checkSelfPermission(android.Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED;
        boolean hasPhone = checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE)
                == PackageManager.PERMISSION_GRANTED;
        if (hasSms && hasPhone) sendSms();
        else requestPermissions(SMS_PERMISSIONS, PERM_CODE);
    }

    /**
     * Envoie le SMS via la SIM Tunisie Telecom (MCC=605, MNC=02).
     * PendingIntent : déclenché par le système après l'envoi GSM.
     * FLAG_MUTABLE (API 31+) : permet au système d'injecter le code résultat.
     * RECEIVER_EXPORTED (API 33+) : autorise le broadcast système à atteindre le receiver.
     */
    private void sendSms() {
        String message = "Présence validée — session " + sessionId;
        Log.d(TAG, "sendSms() → " + DESTINATAIRE);
        try {
            SmsManager smsManager = getTuntelSmsManager();
            if (smsManager == null) { toast("SIM Tunisie Telecom introuvable"); return; }

            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? PendingIntent.FLAG_MUTABLE : 0);

            PendingIntent sentPI = PendingIntent.getBroadcast(
                    this, 0, new Intent("ATTENDTRACK_SMS_SENT"), piFlags);

            // BroadcastReceiver : écoute le résultat GSM après tentative d'envoi
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent intent) {
                    int code = getResultCode(); // 0=OK  1=rejeté opérateur  3=pas réseau
                    Log.d(TAG, "SMS result = " + code);
                    toast(code == Activity.RESULT_OK ? "✅ SMS envoyé !" : "❌ Échec (code " + code + ")");
                }
            };

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                registerReceiver(receiver, new IntentFilter("ATTENDTRACK_SMS_SENT"), Context.RECEIVER_EXPORTED);
            else
                registerReceiver(receiver, new IntentFilter("ATTENDTRACK_SMS_SENT"));

            smsManager.sendTextMessage(DESTINATAIRE, null, message, sentPI, null);

        } catch (SecurityException se) { toast("Permission manquante"); Log.e(TAG, se.getMessage()); }
        catch (Exception e)          { toast("Erreur: " + e.getMessage()); Log.e(TAG, e.getMessage(), e); }
    }

    /**
     * Cible la SIM par MCC+MNC (codes ITU permanents) plutôt que subId (instable).
     * getSmsManagerForSubscriptionId() force l'envoi via cette SIM précise.
     */
    private SmsManager getTuntelSmsManager() {
        try {
            SubscriptionManager subMgr = (SubscriptionManager)
                    getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            if (subMgr == null) return null;
            List<SubscriptionInfo> sims = subMgr.getActiveSubscriptionInfoList();
            if (sims == null || sims.isEmpty()) return null;
            for (SubscriptionInfo sim : sims) {
                if (TUNTEL_MCC.equals(sim.getMccString()) && TUNTEL_MNC.equals(sim.getMncString())) {
                    Log.d(TAG, "TUNTEL → subId=" + sim.getSubscriptionId());
                    return SmsManager.getSmsManagerForSubscriptionId(sim.getSubscriptionId());
                }
            }
        } catch (Exception e) { Log.e(TAG, "getTuntelSmsManager: " + e.getMessage()); }
        return null;
    }

    /** Callback système après réponse utilisateur à la popup de permissions. */
    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == PERM_CODE) {
            boolean ok = results.length > 0;
            for (int r : results) if (r != PackageManager.PERMISSION_GRANTED) ok = false;
            if (ok) sendSms(); else toast("Permissions SMS refusées");
        }
    }

    private String todayString() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    private void toast(String msg) { Toast.makeText(this, msg, Toast.LENGTH_LONG).show(); }
}