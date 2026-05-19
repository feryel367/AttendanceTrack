package com.example.attendtrack;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

// Premier écran de l'application
// Gère la connexion via Firebase Authentication
// Redirige vers le bon tableau de bord selon le rôle (teacher / student)
public class LoginActivity extends AppCompatActivity {

    EditText etEmail, etPassword; // Champs de saisie email et mot de passe
    Button btnLogin, btnSignUpLink; // Bouton connexion et lien vers inscription
    ImageView ivTogglePassword;   // Icône œil pour afficher/masquer le mot de passe
    FirebaseAuth mAuth;           // Instance Firebase Auth — gère sessions utilisateur
    boolean passwordVisible = false; // État courant de la visibilité du mot de passe

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Liaison variables Java ↔ vues XML
        etEmail          = findViewById(R.id.etEmail);
        etPassword       = findViewById(R.id.etPassword);
        btnLogin         = findViewById(R.id.btnLogin);
        btnSignUpLink    = findViewById(R.id.btnSignUpLink);
        ivTogglePassword = findViewById(R.id.ivTogglePassword);
        mAuth            = FirebaseAuth.getInstance();

        // Toggle visibilité mot de passe
        // HideReturnsTransformationMethod → affiche le texte en clair
        // PasswordTransformationMethod → masque avec des points
        // setSelection(length()) → remet le curseur à la fin après le changement
        ivTogglePassword.setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            if (passwordVisible) {
                etPassword.setTransformationMethod(
                        HideReturnsTransformationMethod.getInstance());
                ivTogglePassword.setImageResource(R.drawable.ic_eye_off);
            } else {
                etPassword.setTransformationMethod(
                        PasswordTransformationMethod.getInstance());
                ivTogglePassword.setImageResource(R.drawable.ic_eye);
            }
            // Sans cette ligne le curseur reviendrait au début du champ
            etPassword.setSelection(etPassword.length());
        });

        // Navigation vers SignUpActivity via Intent explicite
        btnSignUpLink.setOnClickListener(v ->
                startActivity(new Intent(this, SignUpActivity.class)));

        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String pass  = etPassword.getText().toString().trim();

            // Validation locale avant tout appel réseau
            // trim() supprime les espaces accidentels avant/après la saisie
            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // signInWithEmailAndPassword → appel asynchrone Firebase Auth
            // Le résultat arrive dans le listener addOnCompleteListener
            mAuth.signInWithEmailAndPassword(email, pass)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // Connexion réussie → récupérer l'UID de l'utilisateur connecté
                            String uid = mAuth.getCurrentUser().getUid();

                            // Lecture unique du nœud users/{uid} pour récupérer rôle et nom
                            // get() = lecture ponctuelle (pas d'écoute continue)
                            FirebaseDatabase.getInstance()
                                    .getReference("users")
                                    .child(uid)
                                    .get()
                                    .addOnSuccessListener(snapshot -> {
                                        String role = snapshot.child("role")
                                                .getValue(String.class);
                                        String name = snapshot.child("name")
                                                .getValue(String.class);

                                        // Sécurité : rôle absent en base → bloquer la navigation
                                        if (role == null) {
                                            Toast.makeText(this,
                                                    "No role found for this user",
                                                    Toast.LENGTH_SHORT).show();
                                            return;
                                        }

                                        // Redirection selon le rôle
                                        // putExtra("name", name) → transmet le nom
                                        // à l'Activity suivante via l'Intent
                                        if ("teacher".equals(role)) {
                                            Intent intent = new Intent(this,
                                                    TeacherDashboardActivity.class);
                                            intent.putExtra("name", name);
                                            startActivity(intent);
                                        } else if ("student".equals(role)) {
                                            Intent intent = new Intent(this,
                                                    StudentDashboardActivity.class);
                                            intent.putExtra("name", name);
                                            startActivity(intent);
                                        } else {
                                            Toast.makeText(this,
                                                    "Unknown role: " + role,
                                                    Toast.LENGTH_SHORT).show();
                                        }

                                        // finish() → détruit LoginActivity
                                        // empêche l'utilisateur de revenir en arrière
                                        // avec le bouton retour après connexion
                                        finish();
                                    })
                                    .addOnFailureListener(e ->
                                            Toast.makeText(this,
                                                    "Error reading user data: " + e.getMessage(),
                                                    Toast.LENGTH_SHORT).show());
                        } else {
                            // Échec Auth : mauvais email, mauvais mot de passe
                            // ou compte inexistant
                            Toast.makeText(this,
                                    "Login failed — check credentials",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }
}