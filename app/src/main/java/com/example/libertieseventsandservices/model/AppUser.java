package com.example.libertieseventsandservices.model;

import java.util.Date;

/** A person using the app. Stored in Firestore at users/{uid}. */
public class AppUser {
    public String uid;
    public String name;
    public String email;
    public String role;     // "user" or "admin"
    public Date createdAt;

    public AppUser() {
        // Needed by Firestore
    }

    public AppUser(String uid, String name, String email, String role) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.role = role;
        this.createdAt = new Date();
    }
}
