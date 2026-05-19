package com.example.attendtrack;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Log;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

// Écran d'inscription : crée un compte Firebase Auth
// puis sauvegarde nom + rôle dans Realtime Database
// Structure Firebase créée : users/{uid}/name + role
public class SignUpActivity extends AppCompatActivity {

    EditText etName, etEmail, etPassword; // Champs de saisie
    RadioGroup roleGroup;                 // Groupe de boutons radio Teacher / Student
    Button btnSignUp;                     // Bouton valider l'inscription
    TextView tvBackToLogin;              // Lien retour vers LoginActivity
    ImageView ivTogglePassword;          // Icône œil toggle mot de passe

    FirebaseAuth mAuth;                  // Instance Firebase Auth
    boolean passwordVisible = false;     // État visibilité mot de passe

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        // Liaison variables Java ↔ vues XML
        etName           = findViewById(R.id.etName);
        etEmail          = findViewById(R.id.etEmail);
        etPassword       = findViewById(R.id.etPassword);
        roleGroup        = findViewById(R.id.roleGroup);
        btnSignUp        = findViewById(R.id.btnSignUp);
        tvBackToLogin    = findViewById(R.id.tvBackToLogin);
        ivTogglePassword = findViewById(R.id.ivTogglePassword);
        mAuth            = FirebaseAuth.getInstance();

        // Toggle visibilité mot de passe — même logique que LoginActivity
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
            etPassword.setSelection(etPassword.length());
        });

        btnSignUp.setOnClickListener(v -> {
            String name  = etName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String pass  = etPassword.getText().toString().trim();

            // Validation locale : vérifier les champs avant appel Firebase
            if (name.isEmpty() || email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Tous les champs sont requis",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Firebase Auth exige un mot de passe d'au moins 6 caractères
            // On vérifie localement pour éviter un aller-retour réseau inutile
            if (pass.length() < 6) {
                Toast.makeText(this, "Mot de passe trop court (min 6)",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Lire le rôle sélectionné dans le RadioGroup
            // getCheckedRadioButtonId() retourne l'id du bouton coché
            // Si rbTeacher est coché → "teacher", sinon → "student" par défaut
            int selectedId = roleGroup.getCheckedRadioButtonId();
            String role = (selectedId == R.id.rbTeacher) ? "teacher" : "student";

            // Étape 1 : créer le compte Firebase Authentication
            // createUserWithEmailAndPassword → appel asynchrone
            mAuth.createUserWithEmailAndPassword(email, pass)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // Compte Auth créé → récupérer l'UID généré par Firebase
                            String uid = mAuth.getCurrentUser().getUid();

                            // Étape 2 : sauvegarder les données dans Realtime Database
                            // HashMap → structure clé/valeur sérialisable par Firebase
                            Map<String, Object> userMap = new HashMap<>();
                            userMap.put("name", name);
                            userMap.put("role", role);

                            // setValue() écrit le HashMap dans users/{uid}
                            // Résultat : users/{uid}/name = "..." et users/{uid}/role = "..."
                            FirebaseDatabase.getInstance()
                                    .getReference("users")
                                    .child(uid)
                                    .setValue(userMap)
                                    .addOnSuccessListener(aVoid -> {
                                        Toast.makeText(this, "Inscription réussie",
                                                Toast.LENGTH_SHORT).show();
                                        // Retour vers Login après inscription réussie
                                        // finish() empêche de revenir sur cet écran
                                        startActivity(new Intent(this,
                                                LoginActivity.class));
                                        finish();
                                    })
                                    .addOnFailureListener(e ->
                                            Toast.makeText(this,
                                                    "Erreur enregistrement: " + e.getMessage(),
                                                    Toast.LENGTH_LONG).show());
                        } else {
                            // Échec Auth : email déjà utilisé, format invalide…
                            // Log.e() enregistre l'erreur dans Logcat pour debug
                            String errorMsg = task.getException() != null
                                    ? task.getException().getMessage()
                                    : "Erreur inconnue";
                            Log.e("SignUp", "Erreur inscription", task.getException());
                            Toast.makeText(this,
                                    "Échec inscription: " + errorMsg,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
        });

        // Retour vers LoginActivity
        // finish() détruit SignUpActivity pour libérer la mémoire
        tvBackToLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
}