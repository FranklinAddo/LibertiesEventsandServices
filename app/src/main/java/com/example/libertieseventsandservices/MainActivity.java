package com.example.libertieseventsandservices;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import com.example.libertieseventsandservices.model.AppUser;

/**
 * The home screen. A bottom navigation bar switches between the app's main tabs:
 * "What's on" (the event list) and "Me" (profile). More tabs are added in the next steps.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            // Not logged in - go back to the login screen
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            showScreen(item);
            return true;
        });

        if (savedInstanceState == null) {
            showScreen(bottomNav.getMenu().findItem(R.id.nav_list));
        } else {
            setTitle(bottomNav.getMenu().findItem(bottomNav.getSelectedItemId()).getTitle());
        }

        loadUserRole(user.getUid());
    }

    /** Swaps the fragment in the middle of the screen. */
    private void showScreen(MenuItem item) {
        Fragment fragment;
        if (item.getItemId() == R.id.nav_profile) {
            fragment = new ProfileFragment();
        } else {
            fragment = new EventListFragment();
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
        setTitle(item.getTitle());
    }

    /** Reads users/{uid} to find out if this person is an admin. */
    private void loadUserRole(String uid) {
        FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    AppUser appUser = doc.toObject(AppUser.class);
                    if (appUser != null) {
                        CurrentUser.name = appUser.name;
                        CurrentUser.isAdmin = "admin".equals(appUser.role);
                    }
                });
    }
}
