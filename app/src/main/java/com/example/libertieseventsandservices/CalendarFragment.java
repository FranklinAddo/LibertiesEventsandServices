package com.example.libertieseventsandservices;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.example.libertieseventsandservices.model.Event;

// The "Calendar" tab. Pick a day on the calendar and it shows what's on that day underneath.
public class CalendarFragment extends Fragment {

    private final List<Event> allEvents = new ArrayList<>();
    private final Calendar selectedDay = Calendar.getInstance();   // starts on today

    private EventAdapter adapter;
    private TextView dayTitleText, emptyText, comingUpText;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        dayTitleText = view.findViewById(R.id.dayTitleText);
        emptyText = view.findViewById(R.id.emptyText);
        comingUpText = view.findViewById(R.id.comingUpText);

        // same card adapter as the What's on list
        RecyclerView recyclerView = view.findViewById(R.id.dayEventsRecycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new EventAdapter();
        recyclerView.setAdapter(adapter);

        CalendarView calendarView = view.findViewById(R.id.calendarView);
        calendarView.setOnDateChangeListener((calView, year, month, dayOfMonth) -> {
            selectedDay.set(year, month, dayOfMonth);
            showEventsForSelectedDay();
        });
    }

    // reload in onResume so new events show up after coming back
    @Override
    public void onResume() {
        super.onResume();
        loadEvents();
    }

    private void loadEvents() {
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
                    showEventsForSelectedDay();
                    showComingUpDays();
                });
    }

    // goes through all the events and keeps the ones that start on the picked day
    private void showEventsForSelectedDay() {
        dayTitleText.setText("What's on " + Utils.formatDay(selectedDay.getTime()));

        List<Event> dayEvents = new ArrayList<>();
        for (Event event : allEvents) {
            if (Utils.isSameDay(event.startTime, selectedDay)) {
                dayEvents.add(event);
            }
        }
        adapter.setEvents(dayEvents);
        emptyText.setVisibility(dayEvents.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // the normal CalendarView can't put dots on days, so instead I list
    // the next few days that have something on, so people know where to tap
    private void showComingUpDays() {
        Set<String> days = new LinkedHashSet<>();   // keeps the order and no duplicates
        for (Event event : allEvents) {
            if (event.startTime != null) {
                days.add(Utils.formatShortDay(event.startTime));
            }
            if (days.size() == 6) break;
        }
        if (days.isEmpty()) {
            comingUpText.setText("No upcoming events yet");
        } else {
            comingUpText.setText("Days with events: " + TextUtils.join(",  ", days));
        }
    }
}
