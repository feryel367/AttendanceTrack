package com.example.attendtrack;

import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

public class StudentDashboardActivity extends AppCompatActivity {

    private TextView tvWelcome;
    private TextView tvAvatar;
    private TextView tvPresentSessions;
    private TextView tvAbsentSessions;
    private TextView tvAttendanceRate;

    private String uid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_dashboard);

        tvWelcome         = findViewById(R.id.tvWelcome);
        tvAvatar          = findViewById(R.id.tvAvatar);
        tvPresentSessions = findViewById(R.id.tvPresentSessions);
        tvAbsentSessions  = findViewById(R.id.tvAbsentSessions);
        tvAttendanceRate  = findViewById(R.id.tvAttendanceRate);

        Animation anim = AnimationUtils.loadAnimation(this, android.R.anim.slide_in_left);
        tvWelcome.startAnimation(anim);

        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        loadStudentName();
        loadAttendanceStats();
    }

    private void loadStudentName() {
        FirebaseDatabase.getInstance().getReference()
                .child("users").child(uid).child("name")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        String name = snapshot.getValue(String.class);
                        if (name == null || name.isEmpty()) name = "Student";

                        tvWelcome.setText(name);

                        // ← Dynamic avatar: first letter of name
                        tvAvatar.setText(String.valueOf(name.charAt(0)).toUpperCase());
                    }
                    @Override public void onCancelled(DatabaseError e) {}
                });
    }

    /**
     * NEW structure: attendance/{teacherUid}/{sessionDate}/{studentUid}
     * We iterate: allTeachers → allSessions → check if this student's uid exists
     */
    private void loadAttendanceStats() {
        FirebaseDatabase.getInstance().getReference()
                .child("attendance")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot allTeachers) {
                        int presentCount = 0;
                        int absentCount  = 0;

                        // Loop through each teacher node
                        for (DataSnapshot teacherSnap : allTeachers.getChildren()) {
                            // Loop through each session date under this teacher
                            for (DataSnapshot sessionSnap : teacherSnap.getChildren()) {
                                if (sessionSnap.hasChild(uid)) {
                                    Boolean present = sessionSnap.child(uid)
                                            .getValue(Boolean.class);
                                    if (Boolean.TRUE.equals(present)) presentCount++;
                                    else absentCount++;
                                }
                                // If uid not in session, teacher hasn't marked them → skip
                                // (don't count as absent — teacher may not teach this student)
                            }
                        }

                        int total = presentCount + absentCount;

                        tvPresentSessions.setText(String.valueOf(presentCount));
                        tvAbsentSessions.setText(String.valueOf(absentCount));
                        tvAttendanceRate.setText(total > 0
                                ? (presentCount * 100 / total) + "%"
                                : "N/A");
                    }
                    @Override public void onCancelled(DatabaseError e) {}
                });
    }
}