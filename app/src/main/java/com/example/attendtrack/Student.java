package com.example.attendtrack;

// Modèle de données représentant un étudiant dans la liste de présence
// Utilisé par StudentAdapter et AttendanceActivity
// Contrairement à AttendanceRecord, cet objet est mutable
// car l'enseignant peut toggler la présence en temps réel
public class Student {

    private String uid;      // Identifiant unique Firebase (clé du nœud "users")
    private String name;     // Nom affiché dans la liste
    private boolean present; // État de présence — modifiable via setPresent()

    // Constructeur : uid est obligatoire pour identifier l'étudiant dans Firebase
    // present est initialisé depuis Firebase ou à false par défaut
    public Student(String uid, String name, boolean present) {
        this.uid     = uid;
        this.name    = name;
        this.present = present;
    }

    public String getUid()   { return uid; }
    public String getName()  { return name; }
    public boolean isPresent() { return present; }

    // setPresent() est le seul setter de la classe
    // Appelé par StudentAdapter quand l'enseignant coche/décoche un étudiant
    // Met à jour l'état en mémoire avant l'écriture dans Firebase
    public void setPresent(boolean present) { this.present = present; }
}