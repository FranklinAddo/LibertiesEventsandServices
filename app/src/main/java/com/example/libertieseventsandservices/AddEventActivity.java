package com.example.libertieseventsandservices;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.example.libertieseventsandservices.model.Event;

// Admin screen for adding a new event or service.
// The form is split into 5 parts: what, where, when, price/places and accessibility
public class AddEventActivity extends AppCompatActivity {

    private TextInputEditText titleInput, descriptionInput, organiserInput, emailInput,
            addressInput, scheduleInput, priceInput, capacityInput;
    private RadioGroup typeGroup;
    private Spinner categorySpinner;
    private LinearLayout accessibilityGroup;
    private TextView locationStatusText;
    private Button startButton, endButton, saveButton;

    // these stay null until the admin picks a date + time
    private Calendar startCal = null;
    private Calendar endCal = null;

    private double latitude, longitude;
    private boolean locationFound = false;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_event);
        Utils.fixEdgeToEdge(this, true);   // stops the top being hidden behind the status bar
        setTitle("Add event or service");
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        titleInput = findViewById(R.id.titleInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        organiserInput = findViewById(R.id.organiserInput);
        emailInput = findViewById(R.id.emailInput);
        addressInput = findViewById(R.id.addressInput);
        scheduleInput = findViewById(R.id.scheduleInput);
        priceInput = findViewById(R.id.priceInput);
        capacityInput = findViewById(R.id.capacityInput);
        typeGroup = findViewById(R.id.typeGroup);
        categorySpinner = findViewById(R.id.categorySpinner);
        accessibilityGroup = findViewById(R.id.accessibilityGroup);
        locationStatusText = findViewById(R.id.locationStatusText);
        startButton = findViewById(R.id.startButton);
        endButton = findViewById(R.id.endButton);
        saveButton = findViewById(R.id.saveButton);

        ArrayAdapter<CharSequence> categoryAdapter = ArrayAdapter.createFromResource(this,
                R.array.categories, android.R.layout.simple_spinner_item);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);

        findViewById(R.id.findLocationButton).setOnClickListener(v -> findLocation());
        startButton.setOnClickListener(v -> pickDateAndTime(true));
        endButton.setOnClickListener(v -> pickDateAndTime(false));
        saveButton.setOnClickListener(v -> saveEvent());
    }

    private void findLocation() {
        String address = String.valueOf(addressInput.getText()).trim();
        if (address.isEmpty()) {
            addressInput.setError("Enter an address first");
            return;
        }
        if (!Geocoder.isPresent()) {
            askToUseLibertiesCentre();
            return;
        }

        locationStatusText.setText("Searching…");
        executor.execute(() -> {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            try {
                List<Address> results = geocoder.getFromLocationName(address + ", Dublin 8, Ireland", 1);
                runOnUiThread(() -> {
                    if (results != null && !results.isEmpty()) {
                        setLocation(results.get(0).getLatitude(), results.get(0).getLongitude());
                    } else {
                        locationStatusText.setText("Address not found");
                        askToUseLibertiesCentre();
                    }
                });
            } catch (IOException e) {
                runOnUiThread(() -> {
                    locationStatusText.setText("Lookup failed – check your internet connection");
                    askToUseLibertiesCentre();
                });
            }
        });
    }

    private void setLocation(double lat, double lng) {
        latitude = lat;
        longitude = lng;
        locationFound = true;
        locationStatusText.setText(String.format(Locale.getDefault(),
                "✓ Location found (%.4f, %.4f)", lat, lng));
    }

    private void askToUseLibertiesCentre() {
        new AlertDialog.Builder(this)
                .setTitle("Couldn't find that address")
                .setMessage("Would you like to place the pin in the centre of The Liberties instead?")
                .setPositiveButton("Use Liberties centre",
                        (dialog, which) -> setLocation(Utils.LIBERTIES_LAT, Utils.LIBERTIES_LNG))
                .setNegativeButton("Try again", null)
                .show();
    }

    private void pickDateAndTime(boolean isStart) {
        Calendar initial = Calendar.getInstance();
        if (isStart && startCal != null) initial = startCal;
        if (!isStart && endCal != null) initial = endCal;
        if (!isStart && endCal == null && startCal != null) initial = startCal;
        final Calendar shown = initial;

        DatePickerDialog datePicker = new DatePickerDialog(this, (view, year, month, day) ->
                new TimePickerDialog(this, (timeView, hour, minute) -> {
                    Calendar chosen = Calendar.getInstance();
                    chosen.set(year, month, day, hour, minute, 0);
                    if (isStart) {
                        startCal = chosen;
                        startButton.setText("Starts: " + Utils.formatDate(chosen.getTime()));
                        // if no end time yet, guess 2 hours later to save the admin a step
                        if (endCal == null) {
                            endCal = (Calendar) chosen.clone();
                            endCal.add(Calendar.HOUR_OF_DAY, 2);
                            endButton.setText("Ends: " + Utils.formatDate(endCal.getTime()));
                        }
                    } else {
                        endCal = chosen;
                        endButton.setText("Ends: " + Utils.formatDate(chosen.getTime()));
                    }
                }, shown.get(Calendar.HOUR_OF_DAY), shown.get(Calendar.MINUTE), true).show(),
                shown.get(Calendar.YEAR), shown.get(Calendar.MONTH), shown.get(Calendar.DAY_OF_MONTH));

        // don't let them pick a date in the past
        datePicker.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePicker.show();
    }

    private void saveEvent() {
        String title = text(titleInput);
        String description = text(descriptionInput);
        String organiser = text(organiserInput);
        String email = text(emailInput);

        if (title.isEmpty()) { titleInput.setError("Title is required"); return; }
        if (description.isEmpty()) { descriptionInput.setError("Description is required"); return; }
        if (organiser.isEmpty()) { organiserInput.setError("Organiser is required"); return; }
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Not a valid email"); return;
        }
        if (!locationFound) {
            toast("Tap 'Find on map' to set the location");
            return;
        }
        if (startCal == null || endCal == null) {
            toast("Please choose a start and end time");
            return;
        }
        if (!endCal.after(startCal)) {
            toast("The end time must be after the start time");
            return;
        }

        double price;
        int capacity;
        try {
            price = text(priceInput).isEmpty() ? 0 : Double.parseDouble(text(priceInput));
            capacity = text(capacityInput).isEmpty() ? 0 : Integer.parseInt(text(capacityInput));
        } catch (NumberFormatException e) {
            toast("Price and capacity must be numbers");
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference ref = db.collection("events").document();

        Event event = new Event();
        event.id = ref.getId();
        event.title = title;
        event.description = description;
        event.type = typeGroup.getCheckedRadioButtonId() == R.id.typeService ? "Service" : "Event";
        event.category = categorySpinner.getSelectedItem().toString();
        event.organiser = organiser;
        event.contactEmail = email;
        event.address = text(addressInput);
        event.latitude = latitude;
        event.longitude = longitude;
        event.startTime = startCal.getTime();
        event.endTime = endCal.getTime();
        event.schedule = text(scheduleInput);
        event.price = price;
        event.capacity = capacity;
        event.accessibility = getTickedAccessibility();
        event.subscriberCount = 0;
        event.hasSurvey = false;
        event.createdBy = FirebaseAuth.getInstance().getUid();
        event.createdAt = new Date();

        saveButton.setEnabled(false);
        ref.set(event)
                .addOnSuccessListener(unused -> {
                    toast("Published! People can now see " + title);
                    finish();
                })
                .addOnFailureListener(e -> {
                    saveButton.setEnabled(true);
                    toast("Could not save: " + e.getMessage());
                });
    }

    private List<String> getTickedAccessibility() {
        List<String> ticked = new ArrayList<>();
        for (int i = 0; i < accessibilityGroup.getChildCount(); i++) {
            if (accessibilityGroup.getChildAt(i) instanceof CheckBox) {
                CheckBox box = (CheckBox) accessibilityGroup.getChildAt(i);
                if (box.isChecked()) {
                    ticked.add(box.getText().toString());
                }
            }
        }
        return ticked;
    }

    private String text(TextInputEditText input) {
        return String.valueOf(input.getText()).trim();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
