package com.example.libertieseventsandservices;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import com.example.libertieseventsandservices.model.Event;
import com.example.libertieseventsandservices.model.Subscription;

// Shows everything about one event.
// Users can subscribe (and get a reminder), add it to their phone's calendar,
// get directions, share it and give feedback. Admins also get buttons to make a survey,
// see the survey results and delete the event.
public class EventDetailActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String uid;
    private String eventId;
    private Event event;
    private boolean isSubscribed = false;

    private TextView typeText, titleText, whenText, scheduleText, whereText,
            organiserText, priceText, spacesText, descriptionText,
            accessLabel, accessText;
    private Button subscribeButton, surveyButton, createSurveyButton, resultsButton;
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
        accessLabel = findViewById(R.id.accessLabel);
        accessText = findViewById(R.id.accessText);
        subscribeButton = findViewById(R.id.subscribeButton);
        surveyButton = findViewById(R.id.surveyButton);
        createSurveyButton = findViewById(R.id.createSurveyButton);
        resultsButton = findViewById(R.id.resultsButton);
        adminSection = findViewById(R.id.adminSection);

        // same button does both, depending on if they're already subscribed
        subscribeButton.setOnClickListener(v -> {
            if (isSubscribed) unsubscribe(); else subscribe();
        });

        findViewById(R.id.calendarButton).setOnClickListener(v -> addToPhoneCalendar());
        findViewById(R.id.directionsButton).setOnClickListener(v -> openDirections());
        findViewById(R.id.shareButton).setOnClickListener(v -> shareEvent());
        surveyButton.setOnClickListener(v -> openScreen(SurveyActivity.class));
        createSurveyButton.setOnClickListener(v -> openScreen(CreateSurveyActivity.class));
        resultsButton.setOnClickListener(v -> openScreen(SurveyResultsActivity.class));
        findViewById(R.id.deleteButton).setOnClickListener(v -> confirmDelete());
    }

    // loading in onResume instead of onCreate, so when the admin comes back
    // from making a survey the page picks up that the event has one now
    @Override
    protected void onResume() {
        super.onResume();
        if (eventId != null && uid != null) {
            loadEvent();
        }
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
                    checkSubscription();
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

        // accessibility info from the json, e.g. "Wheelchair Accessible · Hearing Loop".
        // events added through the app don't have any so the section gets hidden for them
        if (event.accessibility != null && !event.accessibility.isEmpty()) {
            accessText.setText(TextUtils.join("  ·  ", event.accessibility));
            accessLabel.setVisibility(View.VISIBLE);
            accessText.setVisibility(View.VISIBLE);
        } else {
            accessLabel.setVisibility(View.GONE);
            accessText.setVisibility(View.GONE);
        }

        // Give feedback only shows if the event has a survey.
        // only one survey per event, so hide the create button once it has one
        surveyButton.setVisibility(event.hasSurvey ? View.VISIBLE : View.GONE);
        createSurveyButton.setVisibility(event.hasSurvey ? View.GONE : View.VISIBLE);
        resultsButton.setVisibility(event.hasSurvey ? View.VISIBLE : View.GONE);
    }

    private void checkIfAdmin() {
        db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
            boolean admin = "admin".equals(doc.getString("role"));
            adminSection.setVisibility(admin ? View.VISIBLE : View.GONE);
        });
    }

    // ---------- subscribing ----------

    // the subscription doc id is userId_eventId, so each person can only subscribe once
    private String subscriptionId() {
        return uid + "_" + eventId;
    }

    // if the doc exists they're already subscribed
    private void checkSubscription() {
        db.collection("subscriptions").document(subscriptionId()).get()
                .addOnSuccessListener(doc -> {
                    isSubscribed = doc.exists();
                    updateSubscribeButton();
                });
    }

    private void updateSubscribeButton() {
        boolean full = event.capacity > 0 && event.subscriberCount >= event.capacity;
        if (isSubscribed) {
            subscribeButton.setText("Unsubscribe");
            subscribeButton.setEnabled(true);
        } else if (full) {
            subscribeButton.setText("Fully booked");
            subscribeButton.setEnabled(false);
        } else {
            subscribeButton.setText("Subscribe & remind me");
            subscribeButton.setEnabled(true);
        }
    }

    private void subscribe() {
        subscribeButton.setEnabled(false);
        Subscription subscription = new Subscription(uid, eventId, event.title, event.startTime);

        // using a batch so both changes save together - either both work or neither does.
        // that way the "people going" count can't get out of sync with the subscriptions
        WriteBatch batch = db.batch();
        batch.set(db.collection("subscriptions").document(subscriptionId()), subscription);
        batch.update(db.collection("events").document(eventId),
                "subscriberCount", FieldValue.increment(1));

        batch.commit()
                .addOnSuccessListener(unused -> {
                    isSubscribed = true;
                    event.subscriberCount++;
                    showEvent();
                    updateSubscribeButton();
                    ReminderHelper.scheduleReminder(this, event);
                    // snackbar with a shortcut to add it to the calendar too
                    Snackbar.make(subscribeButton, "Subscribed! We'll remind you 1 hour before.",
                                    Snackbar.LENGTH_LONG)
                            .setAction("Add to calendar", v -> addToPhoneCalendar())
                            .show();
                })
                .addOnFailureListener(e -> {
                    updateSubscribeButton();
                    Toast.makeText(this, "Could not subscribe: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void unsubscribe() {
        subscribeButton.setEnabled(false);
        WriteBatch batch = db.batch();
        batch.delete(db.collection("subscriptions").document(subscriptionId()));
        batch.update(db.collection("events").document(eventId),
                "subscriberCount", FieldValue.increment(-1));

        batch.commit()
                .addOnSuccessListener(unused -> {
                    isSubscribed = false;
                    event.subscriberCount = Math.max(0, event.subscriberCount - 1);
                    showEvent();
                    updateSubscribeButton();
                    ReminderHelper.cancelReminder(this, eventId);   // no reminder anymore
                    Toast.makeText(this, "Unsubscribed", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    updateSubscribeButton();
                    Toast.makeText(this, "Could not unsubscribe", Toast.LENGTH_SHORT).show();
                });
    }

    // ---------- implicit intents: calendar, maps, share (like in Lab 2) ----------

    // opens the phone's calendar app with the event already filled in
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

    // opens google maps (or whatever maps app they have) at the event location
    private void openDirections() {
        if (event == null) return;
        Uri uri = Uri.parse("geo:" + event.latitude + "," + event.longitude
                + "?q=" + event.latitude + "," + event.longitude + "(" + Uri.encode(event.title) + ")");
        tryToStart(new Intent(Intent.ACTION_VIEW, uri), "No maps app found");
    }

    // lets the user send the event to a friend (whatsapp, sms, email...)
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

    // ---------- survey screens ----------

    // opens one of the survey screens and tells it which event we're on
    private void openScreen(Class<?> screen) {
        Intent intent = new Intent(this, screen);
        intent.putExtra("eventId", eventId);
        intent.putExtra("eventTitle", event != null ? event.title : "");
        startActivity(intent);
    }

    // ---------- admin only ----------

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
