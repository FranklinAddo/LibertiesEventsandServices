package com.example.libertieseventsandservices.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * One event or service. Stored in Firestore in the "events" collection.
 * Firestore turns each document into an Event object (and back) using these public fields,
 * so the class needs an empty constructor.
 */
public class Event {
    public String id;              // same as the Firestore document id
    public String title;
    public String description;
    public String type;            // "Event" (one-off) or "Service" (ongoing, e.g. a weekly class)
    public String category;        // e.g. "Arts & Culture"
    public String organiser;
    public String contactEmail;
    public String address;
    public double latitude;
    public double longitude;
    public Date startTime;
    public Date endTime;
    public String schedule;        // optional, for services e.g. "Every Tuesday 10:00-12:00"
    public double price;           // 0 means free
    public int capacity;           // 0 means no limit
    public int subscriberCount;
    public boolean hasSurvey;
    public String createdBy;       // uid of the admin who added it
    public Date createdAt;
    // e.g. "Wheelchair Accessible", "Hearing Loop" - added for the imported community events
    public List<String> accessibility = new ArrayList<>();

    public Event() {
        // Needed by Firestore
    }
}
