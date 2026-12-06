package com.example.libertieseventsandservices.model;

public class SurveyQuestion {
    public static final String TYPE_RATING = "rating";
    public static final String TYPE_TEXT = "text";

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
