package com.example.libertieseventsandservices.model;

/** One question in a survey. Saved inside the survey document (not on its own). */
public class SurveyQuestion {
    public static final String TYPE_RATING = "rating";   // answered with 1-5 stars
    public static final String TYPE_TEXT = "text";       // answered by typing

    public String text;
    public String type;

    public SurveyQuestion() {
        // Needed by Firestore
    }

    public SurveyQuestion(String text, String type) {
        this.text = text;
        this.type = type;
    }
}
