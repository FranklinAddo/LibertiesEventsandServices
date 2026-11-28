package com.example.libertieseventsandservices;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.example.libertieseventsandservices.model.Event;

// The "What's on" tab (category view).
// Users can search, pick a category, and turn on "Near me" to only see events close to them.
public class EventListFragment extends Fragment {

    private static final String ALL = "All";
    private static final String[] RADIUS_LABELS = {"Within 1 km", "Within 2 km", "Within 5 km", "Within 10 km"};
    private static final double[] RADIUS_VALUES = {1, 2, 5, 10};

    private final List<Event> allEvents = new ArrayList<>();
    private EventAdapter adapter;

    private TextInputEditText searchInput;
    private MaterialSwitch nearMeSwitch;
    private Spinner radiusSpinner;
    private TextView resultCountText, emptyText;
    private ProgressBar progressBar;

    private String selectedCategory = ALL;
    private boolean nearMeOn = false;
    private double radiusKm = 2;
    private Location userLocation = null;

    // asks for location permission and gives back the answer
    // (the app can't get the location without this from Android 6 up)
    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fine = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean coarse = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fine || coarse) {
                    findMyLocation();
                } else {
                    Toast.makeText(getContext(), "Location permission is needed for 'Near me'",
                            Toast.LENGTH_LONG).show();
                    nearMeSwitch.setChecked(false);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_event_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        searchInput = view.findViewById(R.id.searchInput);
        nearMeSwitch = view.findViewById(R.id.nearMeSwitch);
        radiusSpinner = view.findViewById(R.id.radiusSpinner);
        resultCountText = view.findViewById(R.id.resultCountText);
        emptyText = view.findViewById(R.id.emptyText);
        progressBar = view.findViewById(R.id.progressBar);

        RecyclerView recyclerView = view.findViewById(R.id.eventsRecycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new EventAdapter();
        recyclerView.setAdapter(adapter);

        setupCategoryChips(view.findViewById(R.id.categoryChips));
        setupSearch();
        setupNearMe();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadEvents();   // reload every time so new events show up
    }

    // gets all the events from firestore, soonest first, and keeps the ones that aren't over yet
    private void loadEvents() {
        progressBar.setVisibility(View.VISIBLE);
        FirebaseFirestore.getInstance().collection("events")
                .orderBy("startTime")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!isAdded()) return;
                    allEvents.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Event event = doc.toObject(Event.class);
                        if (event != null && Utils.isUpcoming(event)) {
                            allEvents.add(event);
                        }
                    }
                    progressBar.setVisibility(View.GONE);
                    applyFilters();
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Could not load events: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // makes one chip for "All" plus one for each category in arrays.xml
    private void setupCategoryChips(ChipGroup chipGroup) {
        List<String> names = new ArrayList<>();
        names.add(ALL);
        names.addAll(Arrays.asList(getResources().getStringArray(R.array.categories)));

        for (String name : names) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_category_chip, chipGroup, false);
            chip.setText(name);
            chip.setChecked(name.equals(ALL));
            chip.setOnCheckedChangeListener((button, isChecked) -> {
                if (isChecked) {
                    selectedCategory = name;
                    applyFilters();
                }
            });
            chipGroup.addView(chip);
        }
    }

    private void setupSearch() {
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                applyFilters();
            }
        });
    }

    private void setupNearMe() {
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, RADIUS_LABELS);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        radiusSpinner.setAdapter(spinnerAdapter);
        radiusSpinner.setSelection(1);   // 2 km by default, the Liberties is pretty small
        radiusSpinner.setEnabled(false);

        radiusSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                radiusKm = RADIUS_VALUES[position];
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        nearMeSwitch.setOnCheckedChangeListener((button, isChecked) -> {
            nearMeOn = isChecked;
            radiusSpinner.setEnabled(isChecked);
            if (isChecked) {
                if (hasLocationPermission()) {
                    findMyLocation();
                } else {
                    locationPermissionLauncher.launch(new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION});
                }
            } else {
                userLocation = null;
                adapter.setUserLocation(null);
                applyFilters();
            }
        });
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    // asks the phone where it is right now. If that doesn't work (e.g. emulator with no
    // location set) it just uses the middle of the Liberties instead so the filter still works
    @SuppressLint("MissingPermission")   // permission is checked before this gets called
    private void findMyLocation() {
        resultCountText.setText("Finding your location…");
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(requireActivity());
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        new CancellationTokenSource().getToken())
                .addOnCompleteListener(task -> {
                    if (!isAdded()) return;
                    Location found = task.isSuccessful() ? task.getResult() : null;
                    if (found == null) {
                        found = Utils.libertiesCentre();
                        Toast.makeText(getContext(),
                                "Couldn't get your location, so we're using the centre of The Liberties",
                                Toast.LENGTH_LONG).show();
                    }
                    userLocation = found;
                    adapter.setUserLocation(found);
                    applyFilters();
                });
    }

    // runs all 3 filters (category, search, distance) and then updates the list
    private void applyFilters() {
        if (adapter == null) return;
        String search = String.valueOf(searchInput.getText()).toLowerCase(Locale.ROOT).trim();
        List<Event> results = new ArrayList<>();

        for (Event event : allEvents) {
            if (!selectedCategory.equals(ALL) && !selectedCategory.equals(event.category)) {
                continue;
            }
            if (!search.isEmpty() && !matchesSearch(event, search)) {
                continue;
            }
            if (nearMeOn && userLocation != null && Utils.distanceKm(userLocation, event) > radiusKm) {
                continue;
            }
            results.add(event);
        }

        // when Near me is on, sort so the closest event is at the top
        if (nearMeOn && userLocation != null) {
            Collections.sort(results, (a, b) -> Float.compare(
                    Utils.distanceKm(userLocation, a), Utils.distanceKm(userLocation, b)));
        }

        adapter.setEvents(results);
        emptyText.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
        resultCountText.setText(results.size() == 1 ? "1 result" : results.size() + " results");
    }

    private boolean matchesSearch(Event event, String search) {
        return contains(event.title, search)
                || contains(event.description, search)
                || contains(event.organiser, search)
                || contains(event.address, search);
    }

    private boolean contains(String text, String search) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(search);
    }
}
