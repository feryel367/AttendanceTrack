package com.example.attendtrack;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Rapports de présence filtrés par enseignant connecté. */
public class ReportsActivity extends AppCompatActivity {

    Spinner spinnerSessions;
    RecyclerView recyclerView;
    AttendanceReadAdapter adapter;
    List<AttendanceRecord> records;
    List<String> sessionList;
    TextView tvEmpty;
    String teacherUid; // uid reçu depuis TeacherDashboardActivity

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);

        spinnerSessions = findViewById(R.id.spinnerSessions);
        recyclerView    = findViewById(R.id.recyclerViewReports);
        tvEmpty         = findViewById(R.id.tvEmpty);
        teacherUid      = getIntent().getStringExtra("teacherUid");

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        records     = new ArrayList<>();
        sessionList = new ArrayList<>();
        adapter     = new AttendanceReadAdapter(records);
        recyclerView.setAdapter(adapter);

        loadAllSessions();
    }

    /**
     * Lit les clés sous attendance/{teacherUid} → sessions de CET enseignant uniquement.
     * Isolation totale : chaque enseignant ne lit que sous son propre uid.
     */
    private void loadAllSessions() {
        FirebaseDatabase.getInstance()
                .getReference("attendance")
                .child(teacherUid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        sessionList.clear();
                        for (DataSnapshot s : snapshot.getChildren())
                            sessionList.add(s.getKey());

                        if (sessionList.isEmpty()) { showEmpty("Aucune session enregistrée."); return; }

                        Collections.sort(sessionList, Collections.reverseOrder());

                        ArrayAdapter<String> sa = new ArrayAdapter<>(ReportsActivity.this,
                                android.R.layout.simple_spinner_item, sessionList);
                        sa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                        spinnerSessions.setAdapter(sa);
                        spinnerSessions.setSelection(0);

                        spinnerSessions.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                            @Override
                            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                                loadReportsForSession(sessionList.get(pos));
                            }
                            @Override public void onNothingSelected(AdapterView<?> p) {}
                        });
                    }
                    @Override
                    public void onCancelled(DatabaseError e) {
                        Toast.makeText(ReportsActivity.this, "Erreur sessions", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /** Croise attendance/{teacherUid}/{sessionId} × users/ → nom + état présence. */
    private void loadReportsForSession(String sessionId) {
        FirebaseDatabase.getInstance()
                .getReference("attendance").child(teacherUid).child(sessionId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapAtt) {
                        FirebaseDatabase.getInstance().getReference("users")
                                .addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override
                                    public void onDataChange(DataSnapshot snapUsers) {
                                        records.clear();
                                        for (DataSnapshot user : snapUsers.getChildren()) {
                                            if (!"student".equals(user.child("role").getValue(String.class))) continue;
                                            String uid  = user.getKey();
                                            String name = user.child("name").getValue(String.class);
                                            if (name == null) name = uid;
                                            Boolean p = snapAtt.child(uid).getValue(Boolean.class);
                                            records.add(new AttendanceRecord(sessionId, name, Boolean.TRUE.equals(p)));
                                        }
                                        if (records.isEmpty()) showEmpty("Aucun étudiant.");
                                        else { hideEmpty(); adapter.notifyDataSetChanged(); }
                                    }
                                    @Override public void onCancelled(DatabaseError e) {}
                                });
                    }
                    @Override public void onCancelled(DatabaseError e) {}
                });
    }

    private void showEmpty(String msg) { tvEmpty.setText(msg); tvEmpty.setVisibility(View.VISIBLE); recyclerView.setVisibility(View.GONE); }
    private void hideEmpty()           { tvEmpty.setVisibility(View.GONE); recyclerView.setVisibility(View.VISIBLE); }
}