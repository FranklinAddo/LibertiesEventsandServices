package com.example.libertieseventsandservices;

/**
 * Remembers the logged-in user's name and role while the app is open,
 * so every screen can check "is this person an admin?" without asking Firestore again.
 * MainActivity fills these in after login.
 */
public class CurrentUser {
    public static String name = "";
    public static boolean isAdmin = false;

    public static void clear() {
        name = "";
        isAdmin = false;
    }
}
