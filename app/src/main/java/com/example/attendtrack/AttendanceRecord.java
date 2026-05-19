package com.example.attendtrack;

// Modèle de données représentant un enregistrement de présence
// Utilisé par AttendanceReadAdapter et ReportsActivity
// Un "record" = une ligne dans le rapport : qui, quand, présent ou non
public class AttendanceRecord {

    private String session;  // Date de la session ex: "2026-05-18" (clé Firebase)
    private String student;  // Nom affiché de l'étudiant
    private boolean present; // true = présent / false = absent

    // Constructeur complet : les trois champs sont obligatoires
    // On ne peut pas avoir un record sans session, ni sans étudiant
    public AttendanceRecord(String session, String student, boolean present) {
        this.session = session;
        this.student = student;
        this.present = present;
    }

    // Getters uniquement → classe immuable après construction
    // Pas de setters car un rapport ne doit pas être modifié après lecture
    public String getSession() { return session; }
    public String getStudent() { return student; }
    public boolean isPresent() { return present; }
}