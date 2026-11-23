package com.example.libertieseventsandservices;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

/** First screen: log in with email + password (Firebase Authentication). */
public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        auth = FirebaseAuth.getInstance();

        // Already logged in from last time? Go straight to the main screen.
        if (auth.getCurrentUser() != null) {
            openMainScreen();
            return;
        }

        setContentView(R.layout.activity_login);
        setTitle("Log in");

        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        progressBar = findViewById(R.id.progressBar);
        Button loginButton = findViewById(R.id.loginButton);
        Button registerButton = findViewById(R.id.registerButton);
        TextView forgotPasswordText = findViewById(R.id.forgotPasswordText);

        loginButton.setOnClickListener(v -> login());
        registerButton.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        forgotPasswordText.setOnClickListener(v -> resetPassword());
    }

    private void login() {
        String email = String.valueOf(emailInput.getText()).trim();
        String password = String.valueOf(passwordInput.getText());

        if (email.isEmpty()) {
            emailInput.setError("Please enter your email");
            return;
        }
        if (password.isEmpty()) {
            passwordInput.setError("Please enter your password");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                openMainScreen();
            } else {
                Toast.makeText(this, "Login failed. Check your email and password.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void resetPassword() {
        String email = String.valueOf(emailInput.getText()).trim();
        if (email.isEmpty()) {
            emailInput.setError("Type your email first, then tap 'Forgot password?'");
            return;
        }
        auth.sendPasswordResetEmail(email).addOnCompleteListener(task ->
                Toast.makeText(this, task.isSuccessful()
                        ? "Password reset email sent to " + email
                        : "Could not send reset email", Toast.LENGTH_LONG).show());
    }

    private void openMainScreen() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
