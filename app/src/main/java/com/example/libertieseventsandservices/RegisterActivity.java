package com.example.libertieseventsandservices;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import com.example.libertieseventsandservices.model.AppUser;

/**
 * Create a new account. Firebase Authentication stores the email/password,
 * and we also save a users/{uid} document in Firestore with the name and role.
 * Every new account is a normal "user". An admin is made by changing role to "admin"
 * in the Firebase console.
 */
public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText nameInput, emailInput, passwordInput, confirmInput;
    private ProgressBar progressBar;
    private Button createButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        setTitle("Create an account");
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmInput = findViewById(R.id.confirmInput);
        progressBar = findViewById(R.id.progressBar);
        createButton = findViewById(R.id.createAccountButton);

        createButton.setOnClickListener(v -> register());
    }

    private void register() {
        String name = String.valueOf(nameInput.getText()).trim();
        String email = String.valueOf(emailInput.getText()).trim();
        String password = String.valueOf(passwordInput.getText());
        String confirm = String.valueOf(confirmInput.getText());

        // Check the form before talking to Firebase
        if (name.isEmpty()) {
            nameInput.setError("Please enter your name");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Please enter a valid email");
            return;
        }
        if (password.length() < 6) {
            passwordInput.setError("Password must be at least 6 characters");
            return;
        }
        if (!password.equals(confirm)) {
            confirmInput.setError("Passwords don't match");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        createButton.setEnabled(false);

        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || auth.getCurrentUser() == null) {
                progressBar.setVisibility(View.GONE);
                createButton.setEnabled(true);
                String reason = task.getException() != null ? task.getException().getMessage() : "";
                Toast.makeText(this, "Could not create account. " + reason, Toast.LENGTH_LONG).show();
                return;
            }

            // Save the profile in Firestore: users/{uid}
            String uid = auth.getCurrentUser().getUid();
            AppUser user = new AppUser(uid, name, email, "user");
            FirebaseFirestore.getInstance().collection("users").document(uid).set(user)
                    .addOnSuccessListener(unused -> {
                        Intent intent = new Intent(this, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    })
                    .addOnFailureListener(e -> {
                        progressBar.setVisibility(View.GONE);
                        createButton.setEnabled(true);
                        Toast.makeText(this, "Could not save profile: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    });
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
