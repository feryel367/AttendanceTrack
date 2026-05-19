package com.example.attendtrack;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Dashboard enseignant — affiche uniquement les sessions créées
 * par l'enseignant connecté, identifié par son uid Firebase Auth.
 *
 * Structure Firebase attendue :
 *   attendance/{teacherUid}/{sessionDate}/{studentUid} → true/false
 *
 * Chaque enseignant écrit sous son propre uid → isolation totale des données.
 */
public class TeacherDashboardActivity extends AppCompatActivity {

    LinearLayout btnAttendance;
    LinearLayout btnReports;

    TextView tvWelcome;
    TextView tvAvatar;        // cercle initial — mis à jour dynamiquement

    // Stats du jour (session courante uniquement)
    TextView tvTotalStudents;
    TextView tvPresentCount;
    TextView tvAbsentCount;

    // Stats globales (toutes sessions de CET enseignant)
    TextView tvTotalSessions;
    TextView tvGlobalPresent;
    TextView tvGlobalRate;

    String teacherUid;        // uid Firebase Auth de l'enseignant connecté

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_dashboard);

        btnAttendance   = findViewById(R.id.btnAttendance);
        btnReports      = findViewById(R.id.btnReports);
        tvWelcome       = findViewById(R.id.tvWelcome);
        tvAvatar        = findViewById(R.id.tvAvatar);
        tvTotalStudents = findViewById(R.id.tvTotalStudents);
        tvPresentCount  = findViewById(R.id.tvPresentCount);
        tvAbsentCount   = findViewById(R.id.tvAbsentCount);
        tvTotalSessions = findViewById(R.id.tvTotalSessions);
        tvGlobalPresent = findViewById(R.id.tvGlobalPresent);
        tvGlobalRate    = findViewById(R.id.tvGlobalRate);

        // Récupère l'uid de l'enseignant actuellement connecté via Firebase Auth
        // getCurrentUser() ne peut pas être null ici car LoginActivity redirige
        // vers ce dashboard uniquement après une authentification réussie
        teacherUid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Charge le nom depuis Firebase et met à jour bienvenue + avatar
        loadTeacherName();

        // Navigation : Intent explicite vers les autres écrans
        // On passe le teacherUid pour que AttendanceActivity et ReportsActivity
        // écrivent/lisent sous le bon nœud Firebase
        btnAttendance.setOnClickListener(v -> {
            Intent i = new Intent(this, AttendanceActivity.class);
            i.putExtra("teacherUid", teacherUid);
            startActivity(i);
        });

        btnReports.setOnClickListener(v -> {
            Intent i = new Intent(this, ReportsActivity.class);
            i.putExtra("teacherUid", teacherUid);
            startActivity(i);
        });

        // addValueEventListener : écoute continue — stats se mettent à jour
        // en temps réel si un étudiant est marqué pendant que le dashboard est ouvert
        loadTodayStats();
        loadGlobalStats();
    }

    /** Lit le nom de l'enseignant depuis users/{teacherUid}/name et met à jour l'UI. */
    private void loadTeacherName() {
        FirebaseDatabase.getInstance()
                .getReference("users")
                .child(teacherUid)
                .child("name")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        String name = snapshot.getValue(String.class);
                        if (name == null || name.isEmpty()) name = "Teacher";

                        tvWelcome.setText("Prof. " + name);

                        // Avatar : première lettre du nom, en majuscule
                        tvAvatar.setText(String.valueOf(name.charAt(0)).toUpperCase());
                    }
                    @Override public void onCancelled(DatabaseError e) {}
                });
    }

    /**
     * Stats du jour pour CET enseignant uniquement.
     * Chemin Firebase : attendance/{teacherUid}/{today}/{studentUid}
     * addValueEventListener → mise à jour live si un toggle est effectué
     */
    private void loadTodayStats() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());

        FirebaseDatabase.getInstance()
                .getReference("attendance")
                .child(teacherUid)   // ← filtre par enseignant
                .child(today)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        int total = 0, present = 0, absent = 0;
                        for (DataSnapshot child : snapshot.getChildren()) {
                            total++;
                            if (Boolean.TRUE.equals(child.getValue(Boolean.class))) present++;
                            else absent++;
                        }
                        tvTotalStudents.setText(String.valueOf(total));
                        tvPresentCount.setText(String.valueOf(present));
                        tvAbsentCount.setText(String.valueOf(absent));
                    }
                    @Override public void onCancelled(DatabaseError e) {}
                });
    }

    /**
     * Stats globales sur toutes les sessions de CET enseignant.
     * Chemin Firebase : attendance/{teacherUid}/{sessionDate}/{studentUid}
     */
    private void loadGlobalStats() {
        FirebaseDatabase.getInstance()
                .getReference("attendance")
                .child(teacherUid)   // ← filtre par enseignant
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot allSessions) {
                        int sessions = 0, totalPresent = 0, totalRecords = 0;

                        for (DataSnapshot session : allSessions.getChildren()) {
                            sessions++;
                            for (DataSnapshot record : session.getChildren()) {
                                totalRecords++;
                                if (Boolean.TRUE.equals(record.getValue(Boolean.class)))
                                    totalPresent++;
                            }
                        }

                        tvTotalSessions.setText(String.valueOf(sessions));
                        tvGlobalPresent.setText(String.valueOf(totalPresent));
                        tvGlobalRate.setText(totalRecords > 0
                                ? (totalPresent * 100 / totalRecords) + "%"
                                : "N/A");
                    }
                    @Override public void onCancelled(DatabaseError e) {}
                });
    }
}