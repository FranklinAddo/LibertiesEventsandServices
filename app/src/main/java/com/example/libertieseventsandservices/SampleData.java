package com.example.libertieseventsandservices;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.Calendar;
import java.util.Date;

import com.example.libertieseventsandservices.model.Event;

/**
 * Adds some example events around The Liberties so the app has something to show
 * during testing and the demo. Only admins can run this (see firestore.rules).
 * Organiser names are made up; the venues are real places in Dublin 8.
 */
public class SampleData {

    public interface DoneListener {
        void onDone(boolean success);
    }

    public static void addSampleEvents(String adminUid, DoneListener listener) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        WriteBatch batch = db.batch();

        // Starts in 30 minutes - handy for showing the reminder notification in a demo
        add(db, batch, adminUid, "Pop-up Coffee Morning",
                "Free tea, coffee and a chat. Everyone welcome, especially new neighbours.",
                "Event", "Health & Wellbeing", "Liberties Neighbours Group",
                "St Catherine's Park, Thomas Court", 53.3422, -6.2810,
                minutesFromNow(30), 90, "", 0, 0);

        add(db, batch, adminUid, "Liberties Heritage Walk",
                "A 90-minute guided walk through the history of The Liberties: weavers, brewers and markets.",
                "Event", "Arts & Culture", "Dublin 8 History Society",
                "St Patrick's Cathedral, St Patrick's Close", 53.3395, -6.2715,
                daysFromNow(2, 11), 90, "", 5, 25);

        add(db, batch, adminUid, "Beginners' Computer Class",
                "Learn email, video calls and online safety at your own pace. Laptops provided.",
                "Service", "Community Class", "Liberties Learning Centre",
                "Thomas Street, Dublin 8", 53.3430, -6.2785,
                daysFromNow(1, 10), 120, "Every Tuesday 10:00-12:00", 0, 12);

        add(db, batch, adminUid, "Saturday Food Market",
                "Local producers, street food and crafts. Bring your own bag!",
                "Event", "Food & Market", "Liberties Market Traders",
                "Meath Street, Dublin 8", 53.3405, -6.2780,
                nextSaturday(10), 300, "", 0, 0);

        add(db, batch, adminUid, "Trad Music Session",
                "An open trad session. Bring an instrument or just come and listen.",
                "Event", "Music", "Dublin 8 Trad Club",
                "Thomas Street, Dublin 8", 53.3428, -6.2770,
                daysFromNow(3, 20), 180, "", 0, 40);

        add(db, batch, adminUid, "Kids' Art Club",
                "Painting and crafts for children aged 6-12. All materials included.",
                "Service", "Family & Kids", "Liberties Youth Project",
                "Weaver Park, Cork Street", 53.3383, -6.2788,
                daysFromNow(4, 15), 90, "Every Thursday 15:00-16:30", 3, 15);

        add(db, batch, adminUid, "Park Run & Stretch",
                "A gentle 5 km run or walk followed by stretching. All fitness levels.",
                "Service", "Sport & Fitness", "Liberties Active",
                "St Audoen's Park, Cook Street", 53.3434, -6.2742,
                daysFromNow(5, 9), 60, "Every Saturday 09:00", 0, 0);

        add(db, batch, adminUid, "Meet the Makers: Local Business Night",
                "Meet local shops and makers from Francis Street. Discounts for app users!",
                "Event", "Local Business", "Francis Street Traders",
                "Francis Street, Dublin 8", 53.3410, -6.2745,
                daysFromNow(6, 18), 120, "", 0, 60);

        add(db, batch, adminUid, "Citizens Information Drop-in",
                "Free, confidential advice on welfare, housing and employment rights.",
                "Service", "Support Service", "Dublin 8 Advice Centre",
                "Cork Street, Dublin 8", 53.3386, -6.2810,
                daysFromNow(1, 14), 180, "Every weekday 14:00-17:00", 0, 0);

        batch.commit()
                .addOnSuccessListener(unused -> listener.onDone(true))
                .addOnFailureListener(e -> listener.onDone(false));
    }

    private static void add(FirebaseFirestore db, WriteBatch batch, String adminUid,
                            String title, String description, String type, String category,
                            String organiser, String address, double lat, double lng,
                            Date start, int durationMinutes, String schedule,
                            double price, int capacity) {
        DocumentReference ref = db.collection("events").document();
        Event event = new Event();
        event.id = ref.getId();
        event.title = title;
        event.description = description;
        event.type = type;
        event.category = category;
        event.organiser = organiser;
        event.contactEmail = "";
        event.address = address;
        event.latitude = lat;
        event.longitude = lng;
        event.startTime = start;
        event.endTime = new Date(start.getTime() + durationMinutes * 60 * 1000L);
        event.schedule = schedule;
        event.price = price;
        event.capacity = capacity;
        event.subscriberCount = 0;
        event.hasSurvey = false;
        event.createdBy = adminUid;
        event.createdAt = new Date();
        batch.set(ref, event);
    }

    private static Date minutesFromNow(int minutes) {
        return new Date(System.currentTimeMillis() + minutes * 60 * 1000L);
    }

    private static Date daysFromNow(int days, int hour) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, days);
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        return cal.getTime();
    }

    private static Date nextSaturday(int hour) {
        Calendar cal = Calendar.getInstance();
        do {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        } while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SATURDAY);
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        return cal.getTime();
    }
}
