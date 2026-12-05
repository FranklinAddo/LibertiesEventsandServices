package com.example.libertieseventsandservices;

// Remembers the logged-in user's name and role while the app is open
public class CurrentUser {
    public static String name = "";
    public static boolean isAdmin = false;

    public static void clear() {
        name = "";
        isAdmin = false;
    }
}
