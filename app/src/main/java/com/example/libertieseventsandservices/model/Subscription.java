package com.example.libertieseventsandservices.model;

import java.util.Date;
public class Subscription {
    public String userId;
    public String eventId;
    public String eventTitle;
    public Date eventStart;
    public Date subscribedAt;

    public Subscription() {

    }

    public Subscription(String userId, String eventId, String eventTitle, Date eventStart) {
        this.userId = userId;
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.eventStart = eventStart;
        this.subscribedAt = new Date();
    }
}
