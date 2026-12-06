package com.example.libertieseventsandservices.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Event {
    public String id;
    public String title;
    public String description;
    public String type;
    public String category;
    public String organiser;
    public String contactEmail;
    public String address;
    public double latitude;
    public double longitude;
    public Date startTime;
    public Date endTime;
    public String schedule;
    public double price;
    public int capacity;
    public int subscriberCount;
    public boolean hasSurvey;
    public String createdBy;
    public Date createdAt;
    public List<String> accessibility = new ArrayList<>();

    public Event() {

    }
}
