package com.example.libertieseventsandservices;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import com.example.libertieseventsandservices.model.AppUser;

/**
 * The "Me" tab: the user's details and a log-out button.
 * Admins also get an "Admin tools" card.
 */
public class ProfileFragment extends Fragment {

    private FirebaseFirestore db;
    private String uid;

    private TextView nameText, emailText, roleText;
    private View adminCard;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        uid = user != null ? user.getUid() : "";

        nameText = view.findViewById(R.id.nameText);
        emailText = view.findViewById(R.id.emailText);
        roleText = view.findViewById(R.id.roleText);
        adminCard = view.findViewById(R.id.adminCard);

        Button logoutButton = view.findViewById(R.id.logoutButton);
        logoutButton.setOnClickListener(v -> logout());

        Button sampleDataButton = view.findViewById(R.id.sampleDataButton);
        sampleDataButton.setOnClickListener(v -> {
            sampleDataButton.setEnabled(false);
            SampleData.addSampleEvents(uid, success -> {
                if (!isAdded()) return;
                sampleDataButton.setEnabled(true);
                Toast.makeText(getContext(), success
                        ? "Sample Liberties events added"
                        : "Could not add sample events", Toast.LENGTH_LONG).show();
            });
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadProfile();
    }

    private void loadProfile() {
        db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
            if (!isAdded()) return;
            AppUser user = doc.toObject(AppUser.class);
            if (user == null) return;
            boolean admin = "admin".equals(user.role);
            nameText.setText(user.name);
            emailText.setText(user.email);
            roleText.setText(admin ? "Administrator" : "Member");
            adminCard.setVisibility(admin ? View.VISIBLE : View.GONE);
        });
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        CurrentUser.clear();
        Intent intent = new Intent(getContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
