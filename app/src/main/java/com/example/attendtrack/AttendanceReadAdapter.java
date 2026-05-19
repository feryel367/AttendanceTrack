package com.example.attendtrack;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

// Adapter en lecture seule pour afficher les rapports de présence
// Contrairement à StudentAdapter, aucune interaction utilisateur ici
// On affiche uniquement : initiale, nom, date session, statut coloré
public class AttendanceReadAdapter
        extends RecyclerView.Adapter<AttendanceReadAdapter.ViewHolder> {

    // Liste des rapports injectée depuis ReportsActivity
    // final → la référence ne change pas, seul le contenu de la liste évolue
    private final List<AttendanceRecord> records;

    // Constructeur : RecyclerView ne crée pas l'adapter lui-même
    // ReportsActivity le construit et lui passe la liste
    public AttendanceReadAdapter(List<AttendanceRecord> records) {
        this.records = records;
    }

    // Appelé par RecyclerView quand il a besoin d'une nouvelle ligne visuelle
    // On gonfle (inflate) le XML item_report.xml pour créer la vue
    // parent = le RecyclerView lui-même, nécessaire pour le contexte
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_report, parent, false);
        return new ViewHolder(v);
    }

    // Appelé par RecyclerView pour remplir une ligne existante avec les données
    // position = index de l'item dans la liste
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AttendanceRecord r = records.get(position);

        // Initiale = premier caractère du nom en majuscule
        // Utile pour un avatar textuel sans image
        String name = r.getStudent();
        holder.tvInitial.setText(name != null && !name.isEmpty()
                ? String.valueOf(name.charAt(0)).toUpperCase() : "?");

        holder.tvStudentName.setText(name);

        // Affiche la date de la session ex: "2026-05-18"
        holder.tvSession.setText(r.getSession());

        // Badge coloré selon le statut
        // Vert = présent / Rouge = absent
        // setBackgroundResource → applique un drawable XML comme fond du TextView
        if (r.isPresent()) {
            holder.tvStatus.setText("Present");
            holder.tvStatus.setTextColor(Color.parseColor("#4CAF82"));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_present);
        } else {
            holder.tvStatus.setText("Absent");
            holder.tvStatus.setTextColor(Color.parseColor("#E57373"));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_absent);
        }
    }

    // RecyclerView appelle getItemCount() pour savoir combien de lignes créer
    @Override
    public int getItemCount() {
        return records.size();
    }

    // ViewHolder = cache les références aux vues d'une ligne
    // Sans ViewHolder, findViewById() serait appelé à chaque scroll → lent
    // static → pas besoin d'instance de l'adapter pour l'utiliser
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvInitial, tvStudentName, tvSession, tvStatus;

        public ViewHolder(View itemView) {
            super(itemView);
            tvInitial     = itemView.findViewById(R.id.tvInitial);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvSession     = itemView.findViewById(R.id.tvSession);
            tvStatus      = itemView.findViewById(R.id.tvStatus);
        }
    }
}