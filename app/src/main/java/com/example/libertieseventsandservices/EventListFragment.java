package com.example.libertieseventsandservices;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.example.libertieseventsandservices.model.Event;

/**
 * The "What's on" tab (category view).
 * Shows every upcoming event, soonest first. Users can search and pick a category.
 */
public class EventListFragment extends Fragment {

    private static final String ALL = "All";

    private final List<Event> allEvents = new ArrayList<>();
    private EventAdapter adapter;

    private TextInputEditText searchInput;
    private TextView resultCountText, emptyText;
    private ProgressBar progressBar;

    private String selectedCategory = ALL;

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
        resultCountText = view.findViewById(R.id.resultCountText);
        emptyText = view.findViewById(R.id.emptyText);
        progressBar = view.findViewById(R.id.progressBar);

        RecyclerView recyclerView = view.findViewById(R.id.eventsRecycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new EventAdapter();
        recyclerView.setAdapter(adapter);

        setupCategoryChips(view.findViewById(R.id.categoryChips));
        setupSearch();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadEvents();   // reload every time so newly added events show up
    }

    /** Gets all events from Firestore (soonest first), keeps the ones that haven't finished. */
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

    /** One chip for "All" and one for each category in res/values/arrays.xml. */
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

    /** Applies the category and search filters, then updates the list. */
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
            results.add(event);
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
