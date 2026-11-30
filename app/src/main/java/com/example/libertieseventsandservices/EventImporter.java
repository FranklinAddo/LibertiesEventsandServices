package com.example.libertieseventsandservices;

import android.content.Context;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

import com.example.libertieseventsandservices.model.Event;

// Reads community_events.json from the assets folder and saves the events into firestore.
// The json has a different shape to my Event class so each one gets converted first.
// It skips events that were already imported, so pressing the button twice doesn't make duplicates.
public class EventImporter {

    public interface DoneListener {
        // added = how many new events got saved, -1 if something went wrong
        void onDone(int added, String error);
    }

    public static void importEvents(Context context, String adminUid, DoneListener listener) {
        List<Event> events;
        try {
            events = readJson(context);
        } catch (IOException | JSONException | ParseException e) {
            listener.onDone(-1, "Could not read the JSON file: " + e.getMessage());
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        // get the ids that are already in firestore first so we can skip them
        db.collection("events").get()
                .addOnSuccessListener(snapshot -> {
                    Set<String> existingIds = new HashSet<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        existingIds.add(doc.getId());
                    }

                    WriteBatch batch = db.batch();
                    int added = 0;
                    for (Event event : events) {
                        if (existingIds.contains(event.id)) continue;   // already imported
                        event.createdBy = adminUid;
                        // using the json's event_id as the document id
                        batch.set(db.collection("events").document(event.id), event);
                        added++;
                    }

                    if (added == 0) {
                        listener.onDone(0, null);
                        return;
                    }
                    final int count = added;
                    batch.commit()
                            .addOnSuccessListener(unused -> listener.onDone(count, null))
                            .addOnFailureListener(e -> listener.onDone(-1, e.getMessage()));
                })
                .addOnFailureListener(e -> listener.onDone(-1, e.getMessage()));
    }

    // opens the file from app/src/main/assets and turns each json object into an Event
    private static List<Event> readJson(Context context) throws IOException, JSONException, ParseException {
        InputStream input = context.getAssets().open("community_events.json");
        byte[] bytes = new byte[input.available()];
        int read = input.read(bytes);
        input.close();
        String text = new String(bytes, 0, read, StandardCharsets.UTF_8);

        JSONArray array = new JSONArray(text);
        List<Event> events = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            events.add(toEvent(array.getJSONObject(i)));
        }
        return events;
    }

    // converts one event from the json format into my Event class
    private static Event toEvent(JSONObject json) throws JSONException, ParseException {
        JSONObject org = json.getJSONObject("partner_organization");
        JSONObject time = json.getJSONObject("datetime");
        JSONObject place = json.getJSONObject("location");
        JSONObject coords = place.getJSONObject("coordinates");

        Event event = new Event();
        event.id = json.getString("event_id");
        event.title = json.getString("title");
        event.description = json.getString("description");
        event.category = json.getString("category");
        event.organiser = org.getString("name");
        event.contactEmail = org.optString("contact_email", "");

        // venue name + street + eircode all in the one address line
        event.address = place.getString("venue_name") + ", " + place.getString("address")
                + " (" + place.optString("eircode", "") + ")";
        event.latitude = coords.getDouble("lat");
        event.longitude = coords.getDouble("lng");

        // anything that repeats counts as a "Service", one-offs are "Event"
        String recurrence = time.optString("recurrence", "none");
        event.type = recurrence.equals("none") ? "Event" : "Service";
        event.schedule = recurrenceText(recurrence);

        Date start = parseDate(time.getString("start"));
        Date end = parseDate(time.getString("end"));
        // some of the dates in the file are already over. for repeating ones I move them
        // forward to the next session, otherwise they'd be hidden as "past" events
        long length = end.getTime() - start.getTime();
        event.startTime = nextSession(start, recurrence);
        event.endTime = new Date(event.startTime.getTime() + length);

        event.capacity = json.optInt("capacity", 0);
        event.price = json.optBoolean("is_free", true) ? 0 : 5;   // the file only says free or not

        JSONArray access = json.optJSONArray("accessibility");
        if (access != null) {
            for (int i = 0; i < access.length(); i++) {
                event.accessibility.add(access.getString(i));
            }
        }

        event.subscriberCount = 0;
        event.hasSurvey = false;
        event.createdAt = new Date();
        return event;
    }

    // the json dates look like "2026-11-24T10:30:00Z" - the Z means UTC time.
    // using SimpleDateFormat because java.time needs Android 8 and my minSdk is 24 (Android 7)
    private static Date parseDate(String text) throws ParseException {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.parse(text);
    }

    // keeps adding a week / 2 weeks / a month until the start date is in the future
    private static Date nextSession(Date start, String recurrence) {
        if (recurrence.equals("none")) return start;
        Calendar cal = Calendar.getInstance();
        cal.setTime(start);
        Date now = new Date();
        while (cal.getTime().before(now)) {
            if (recurrence.equals("weekly")) cal.add(Calendar.DAY_OF_YEAR, 7);
            else if (recurrence.equals("biweekly")) cal.add(Calendar.DAY_OF_YEAR, 14);
            else if (recurrence.equals("monthly")) cal.add(Calendar.MONTH, 1);
            else break;   // some other value I don't know, just leave it
        }
        return cal.getTime();
    }

    private static String recurrenceText(String recurrence) {
        switch (recurrence) {
            case "weekly": return "Every week";
            case "biweekly": return "Every 2 weeks";
            case "monthly": return "Every month";
            default: return "";
        }
    }
}
