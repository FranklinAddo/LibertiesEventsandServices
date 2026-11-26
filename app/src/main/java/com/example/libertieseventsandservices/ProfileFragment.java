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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.example.libertieseventsandservices.model.AppUser;
import com.example.libertieseventsandservices.model.Event;

// The "Me" tab - shows the user's details, the events they subscribed to, and a log out button.
// Admins also get an extra card with admin tools.
public class ProfileFragment extends Fragment {

    private FirebaseFirestore db;
    private String uid;

    private TextView nameText, emailText, roleText, emptyText;
    private View adminCard;
    private EventAdapter adapter;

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
        emptyText = view.findViewById(R.id.emptyText);
        adminCard = view.findViewById(R.id.adminCard);

        // reusing the same adapter as the What's on list
        RecyclerView recyclerView = view.findViewById(R.id.subscriptionsRecycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new EventAdapter();
        recyclerView.setAdapter(adapter);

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

    // onResume so the list updates when you come back from an event you just subscribed to
    @Override
    public void onResume() {
        super.onResume();
        loadProfile();
        loadSubscriptions();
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

    // 2 steps: first get the ids of the events this user subscribed to,
    // then load the events and only keep those ones
    private void loadSubscriptions() {
        db.collection("subscriptions").whereEqualTo("userId", uid).get()
                .addOnSuccessListener(subSnapshot -> {
                    Set<String> subscribedIds = new HashSet<>();
                    for (DocumentSnapshot doc : subSnapshot.getDocuments()) {
                        subscribedIds.add(doc.getString("eventId"));
                    }

                    db.collection("events").get().addOnSuccessListener(eventSnapshot -> {
                        if (!isAdded()) return;
                        List<Event> myEvents = new ArrayList<>();
                        for (DocumentSnapshot doc : eventSnapshot.getDocuments()) {
                            Event event = doc.toObject(Event.class);
                            // skip events that are over or got deleted
                            if (event != null && subscribedIds.contains(event.id) && Utils.isUpcoming(event)) {
                                myEvents.add(event);
                            }
                        }
                        Utils.sortByStartTime(myEvents);
                        adapter.setEvents(myEvents);
                        emptyText.setVisibility(myEvents.isEmpty() ? View.VISIBLE : View.GONE);
                    });
                });
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        CurrentUser.clear();
        // clear the back stack so pressing back doesn't go back into the app
        Intent intent = new Intent(getContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
