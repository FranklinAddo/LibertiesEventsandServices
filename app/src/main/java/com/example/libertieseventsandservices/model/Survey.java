package com.example.libertieseventsandservices.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** A feedback survey written by an admin. One per event, stored at surveys/{eventId}. */
public class Survey {
    public String eventId;
    public String eventTitle;
    public List<SurveyQuestion> questions = new ArrayList<>();
    public Date createdAt;

    public Survey() {
        // Needed by Firestore
    }

    public Survey(String eventId, String eventTitle, List<SurveyQuestion> questions) {
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.questions = questions;
        this.createdAt = new Date();
    }
}
