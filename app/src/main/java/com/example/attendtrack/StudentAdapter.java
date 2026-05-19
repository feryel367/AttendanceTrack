package com.example.attendtrack;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DatabaseReference;

import java.util.List;

// Adapter interactif pour la liste de présence dans AttendanceActivity
// Contrairement à AttendanceReadAdapter, l'enseignant peut toggler chaque étudiant
// Chaque toggle met à jour Firebase en temps réel
public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.ViewHolder> {

    private final List<Student> students; // Liste des étudiants à afficher
    private final DatabaseReference dbRef; // Référence Firebase attendance/{sessionId}

    public StudentAdapter(List<Student> students, DatabaseReference dbRef) {
        this.students = students;
        this.dbRef    = dbRef;
    }

    // Gonfle le layout item_student.xml pour chaque nouvelle ligne visible
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student, parent, false);
        return new ViewHolder(v);
    }

    // Remplit une ligne avec les données de l'étudiant à la position donnée
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Student student = students.get(position);

        // Initiale = premier caractère du nom en majuscule pour l'avatar textuel
        String name = student.getName();
        String initial = name != null && !name.isEmpty()
                ? String.valueOf(name.charAt(0)).toUpperCase() : "?";
        holder.tvInitial.setText(initial);

        holder.tvName.setText(name);

        // Désactiver le listener AVANT setChecked pour éviter un déclenchement parasite
        // Sans cette ligne, setChecked() déclencherait onCheckedChanged()
        // ce qui écrirait inutilement dans Firebase à chaque scroll
        holder.cbPresent.setOnCheckedChangeListener(null);
        holder.cbPresent.setChecked(student.isPresent());
        updateBadge(holder, student.isPresent());

        // Toggle via la case à cocher uniquement
        holder.cbPresent.setOnCheckedChangeListener((btn, isChecked) -> {
            student.setPresent(isChecked);
            updateBadge(holder, isChecked);
            // Écriture Firebase : attendance/{sessionId}/{uid} = true ou false
            dbRef.child(student.getUid()).setValue(isChecked);
        });

        // Toggle en cliquant n'importe où sur la ligne
        // Inverse l'état, met à jour la case sans déclencher son listener
        // puis réattache le listener pour les interactions suivantes
        holder.itemView.setOnClickListener(v -> {
            boolean newState = !student.isPresent();
            student.setPresent(newState);

            // Détacher le listener avant setChecked pour éviter le double appel
            holder.cbPresent.setOnCheckedChangeListener(null);
            holder.cbPresent.setChecked(newState);
            updateBadge(holder, newState);

            // Écriture Firebase
            dbRef.child(student.getUid()).setValue(newState);

            // Réattacher le listener pour que la case reste interactive
            holder.cbPresent.setOnCheckedChangeListener((btn, isChecked) -> {
                student.setPresent(isChecked);
                updateBadge(holder, isChecked);
                dbRef.child(student.getUid()).setValue(isChecked);
            });
        });
    }

    // Met à jour le badge texte + couleur + fond selon l'état présence
    // setBackgroundResource → applique un drawable XML arrondi comme fond
    private void updateBadge(ViewHolder holder, boolean present) {
        if (present) {
            holder.tvStatus.setText("Present");
            holder.tvStatus.setTextColor(Color.parseColor("#4CAF82"));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_present);
        } else {
            holder.tvStatus.setText("Absent");
            holder.tvStatus.setTextColor(Color.parseColor("#E57373"));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_absent);
        }
    }

    @Override
    public int getItemCount() {
        return students.size();
    }

    // ViewHolder cache les références aux vues pour éviter findViewById() à chaque scroll
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvInitial, tvName, tvStatus;
        CheckBox cbPresent;

        public ViewHolder(View itemView) {
            super(itemView);
            tvInitial = itemView.findViewById(R.id.tvInitial);
            tvName    = itemView.findViewById(R.id.tvName);
            tvStatus  = itemView.findViewById(R.id.tvStatus);
            cbPresent = itemView.findViewById(R.id.cbPresent);
        }
    }
}