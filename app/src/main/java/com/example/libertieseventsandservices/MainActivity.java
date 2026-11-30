package com.example.libertieseventsandservices;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import com.example.libertieseventsandservices.model.AppUser;

// Home screen of the app. The bottom bar switches between the tabs
// (What's on, Map, Calendar and Me). Admins also get an Add event button.
// The events from community_events.json get loaded into firebase automatically here.
public class MainActivity extends AppCompatActivity {

    private ExtendedFloatingActionButton addEventButton;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // if nobody is logged in send them back to the login screen
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        // needed for the event reminders
        ReminderHelper.createNotificationChannel(this);
        askForNotificationPermission();

        addEventButton = findViewById(R.id.addEventButton);
        addEventButton.setOnClickListener(v ->
                startActivity(new Intent(this, AddEventActivity.class)));

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            showScreen(item);
            return true;
        });

        // first time in -> show What's on. After a rotation just put the title back
        if (savedInstanceState == null) {
            showScreen(bottomNav.getMenu().findItem(R.id.nav_list));
        } else {
            setTitle(bottomNav.getMenu().findItem(bottomNav.getSelectedItemId()).getTitle());
        }

        loadUserRole(user.getUid());
    }

    // swaps the fragment in the middle of the screen depending on which tab was tapped
    private void showScreen(MenuItem item) {
        Fragment fragment;
        int id = item.getItemId();
        if (id == R.id.nav_map) {
            fragment = new EventMapFragment();
        } else if (id == R.id.nav_calendar) {
            fragment = new CalendarFragment();
        } else if (id == R.id.nav_profile) {
            fragment = new ProfileFragment();
        } else {
            fragment = new EventListFragment();
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
        setTitle(item.getTitle());
    }

    // reads users/{uid} from Firestore to check if this person is an admin
    private void loadUserRole(String uid) {
        FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    AppUser appUser = doc.toObject(AppUser.class);
                    if (appUser != null) {
                        CurrentUser.name = appUser.name;
                        CurrentUser.isAdmin = "admin".equals(appUser.role);
                    }
                    // only show the add button to admins
                    addEventButton.setVisibility(CurrentUser.isAdmin ? View.VISIBLE : View.GONE);

                    // only admins are allowed to write events (see firestore.rules),
                    // so the json gets loaded in when an admin opens the app
                    if (CurrentUser.isAdmin) {
                        loadEventsFromJson(uid);
                    }
                });
    }

    // copies the events from assets/community_events.json into firestore, like reading
    // recipes.json in the recipe lab. EventImporter skips any that are already there,
    // so after the first time this doesn't add anything
    private void loadEventsFromJson(String uid) {
        EventImporter.importEvents(this, uid, (added, error) -> {
            if (added > 0) {
                Toast.makeText(this, added + " community events loaded", Toast.LENGTH_SHORT).show();
                // reload whatever tab is open so the new events show straight away
                showScreen(bottomNav.getMenu().findItem(bottomNav.getSelectedItemId()));
            } else if (added < 0) {
                Toast.makeText(this, "Couldn't load the community events: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    // Android 13+ asks the user before an app can show notifications
    private void askForNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }
}
