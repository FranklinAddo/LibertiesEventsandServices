package com.example.libertieseventsandservices.model;

import java.util.Date;
import java.util.List;

/**
 * One user's answers to a survey. Stored at responses/{eventId}_{userId}
 * so each person can only answer once.
 * answers.get(0) is the answer to question 1, and so on ("1"-"5" for rating questions).
 */
public class SurveyResponse {
    public String eventId;
    public String userId;
    public String userName;
    public List<String> answers;
    public Date submittedAt;

    public SurveyResponse() {
        // Needed by Firestore
    }

    public SurveyResponse(String eventId, String userId, String userName, List<String> answers) {
        this.eventId = eventId;
        this.userId = userId;
        this.userName = userName;
        this.answers = answers;
        this.submittedAt = new Date();
    }
}
