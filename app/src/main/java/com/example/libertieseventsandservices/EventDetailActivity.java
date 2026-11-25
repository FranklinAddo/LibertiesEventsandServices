package com.example.libertieseventsandservices;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import com.example.libertieseventsandservices.model.Event;

/**
 * Shows everything about one event. Users can add it to their phone's calendar,
 * get directions and share it. Admins can also delete the event.
 */
public class EventDetailActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String uid;
    private String eventId;
    private Event event;

    private TextView typeText, titleText, whenText, scheduleText, whereText,
            organiserText, priceText, spacesText, descriptionText;
    private View adminSection;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        eventId = getIntent().getStringExtra("eventId");
        if (user == null || eventId == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        uid = user.getUid();
        db = FirebaseFirestore.getInstance();

        setContentView(R.layout.activity_event_detail);
        setTitle("Event details");
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        typeText = findViewById(R.id.typeText);
        titleText = findViewById(R.id.titleText);
        whenText = findViewById(R.id.whenText);
        scheduleText = findViewById(R.id.scheduleText);
        whereText = findViewById(R.id.whereText);
        organiserText = findViewById(R.id.organiserText);
        priceText = findViewById(R.id.priceText);
        spacesText = findViewById(R.id.spacesText);
        descriptionText = findViewById(R.id.descriptionText);
        adminSection = findViewById(R.id.adminSection);

        findViewById(R.id.calendarButton).setOnClickListener(v -> addToPhoneCalendar());
        findViewById(R.id.directionsButton).setOnClickListener(v -> openDirections());
        findViewById(R.id.shareButton).setOnClickListener(v -> shareEvent());
        findViewById(R.id.deleteButton).setOnClickListener(v -> confirmDelete());

        loadEvent();
    }

    private void loadEvent() {
        db.collection("events").document(eventId).get()
                .addOnSuccessListener(doc -> {
                    event = doc.toObject(Event.class);
                    if (event == null) {
                        Toast.makeText(this, "This event no longer exists", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }
                    showEvent();
                    checkIfAdmin();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Could not load event", Toast.LENGTH_SHORT).show());
    }

    private void showEvent() {
        typeText.setText(event.type + " · " + event.category);
        titleText.setText(event.title);
        whenText.setText(Utils.formatDate(event.startTime) + " – " + Utils.formatTime(event.endTime));

        if (event.schedule != null && !event.schedule.isEmpty()) {
            scheduleText.setText("Runs: " + event.schedule);
            scheduleText.setVisibility(View.VISIBLE);
        } else {
            scheduleText.setVisibility(View.GONE);
        }

        whereText.setText(event.address);
        String organiser = event.organiser;
        if (event.contactEmail != null && !event.contactEmail.isEmpty()) {
            organiser = organiser + "\n" + event.contactEmail;
        }
        organiserText.setText(organiser);
        priceText.setText(Utils.formatPrice(event.price));

        if (event.capacity > 0) {
            int left = Math.max(0, event.capacity - event.subscriberCount);
            spacesText.setText(left + " of " + event.capacity + " places left");
        } else {
            spacesText.setText(event.subscriberCount + " people going");
        }
        descriptionText.setText(event.description);
    }

    private void checkIfAdmin() {
        db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
            boolean admin = "admin".equals(doc.getString("role"));
            adminSection.setVisibility(admin ? View.VISIBLE : View.GONE);
        });
    }

    // ---------- Implicit intents: calendar, maps, share ----------

    /** Opens the phone's calendar app with the event filled in. */
    private void addToPhoneCalendar() {
        if (event == null) return;
        Intent intent = new Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, event.title)
                .putExtra(CalendarContract.Events.DESCRIPTION, event.description)
                .putExtra(CalendarContract.Events.EVENT_LOCATION, event.address);
        if (event.startTime != null) {
            intent.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startTime.getTime());
        }
        if (event.endTime != null) {
            intent.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endTime.getTime());
        }
        tryToStart(intent, "No calendar app found");
    }

    /** Opens Google Maps (or another maps app) at the event's location. */
    private void openDirections() {
        if (event == null) return;
        Uri uri = Uri.parse("geo:" + event.latitude + "," + event.longitude
                + "?q=" + event.latitude + "," + event.longitude + "(" + Uri.encode(event.title) + ")");
        tryToStart(new Intent(Intent.ACTION_VIEW, uri), "No maps app found");
    }

    /** Lets the user send the event to a friend (WhatsApp, SMS, email...). */
    private void shareEvent() {
        if (event == null) return;
        String text = event.title + "\n" + Utils.formatDate(event.startTime) + "\n" + event.address
                + "\n\nFound on the Liberties Events app";
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(intent, "Share event with"));
    }

    private void tryToStart(Intent intent, String errorMessage) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- Admin ----------

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete event?")
                .setMessage("This removes \"" + event.title + "\" for everyone. This can't be undone.")
                .setPositiveButton("Delete", (dialog, which) ->
                        db.collection("events").document(eventId).delete()
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Event deleted", Toast.LENGTH_SHORT).show();
                                    finish();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, "Could not delete", Toast.LENGTH_SHORT).show()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
