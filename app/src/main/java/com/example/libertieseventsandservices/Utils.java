package com.example.libertieseventsandservices;

import android.app.Activity;
import android.location.Location;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.example.libertieseventsandservices.model.Event;

// Small helper methods used by several screens.
public class Utils {

    public static final double LIBERTIES_LAT = 53.3420;
    public static final double LIBERTIES_LNG = -6.2790;

    public static String formatDate(Date date) {
        if (date == null) return "";
        SimpleDateFormat format = new SimpleDateFormat("EEE d MMM yyyy, HH:mm", Locale.getDefault());
        return format.format(date);
    }

    public static String formatTime(Date date) {
        if (date == null) return "";
        SimpleDateFormat format = new SimpleDateFormat("HH:mm", Locale.getDefault());
        return format.format(date);
    }

    public static String formatDay(Date date) {
        SimpleDateFormat format = new SimpleDateFormat("EEEE d MMMM", Locale.getDefault());
        return format.format(date);
    }

    public static String formatShortDay(Date date) {
        SimpleDateFormat format = new SimpleDateFormat("EEE d MMM", Locale.getDefault());
        return format.format(date);
    }

    public static String formatPrice(double price) {
        if (price <= 0) return "Free";
        return String.format(Locale.getDefault(), "€%.2f", price);
    }

    public static boolean isUpcoming(Event event) {
        moveToNextSession(event);   // repeating events get their next date first
        Date end = event.endTime != null ? event.endTime : event.startTime;
        return end != null && end.after(new Date());
    }

    // The dates in firebase only get set once, when the json is loaded. So a weekly
    // event saved for 24 Nov looks "over" by December and was getting hidden.
    // For repeating events I keep adding a week / 2 weeks / a month until it's in the future.
    // (this only changes the copy on the phone, not the one in firebase)
    public static void moveToNextSession(Event event) {
        if (event.startTime == null || event.schedule == null) return;

        int days;
        if (event.schedule.equals("Every week")) days = 7;
        else if (event.schedule.equals("Every 2 weeks")) days = 14;
        else if (event.schedule.equals("Every month")) days = 0;   // months are done below
        else return;   // one-off event, leave it alone

        long length = 0;
        if (event.endTime != null) {
            length = event.endTime.getTime() - event.startTime.getTime();
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(event.startTime);
        Date now = new Date();
        // keep moving it on until that session hasn't finished yet
        while (new Date(cal.getTimeInMillis() + length).before(now)) {
            if (days == 0) cal.add(Calendar.MONTH, 1);
            else cal.add(Calendar.DAY_OF_YEAR, days);
        }
        event.startTime = cal.getTime();
        if (event.endTime != null) {
            event.endTime = new Date(event.startTime.getTime() + length);
        }
    }

    // Android 15 and newer draws the app behind the status bar (called edge-to-edge),
    // which was hiding the top of every screen. This pushes the screen down by the
    // height of the status bar. Call it straight after setContentView.
    // padBottom is false on MainActivity because the bottom nav bar sorts itself out.
    public static void fixEdgeToEdge(Activity activity, boolean padBottom) {
        View screen = activity.findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(screen, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets keyboard = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom = 0;
            if (padBottom) bottom = Math.max(bars.bottom, keyboard.bottom);
            v.setPadding(bars.left, bars.top, bars.right, bottom);
            return insets;
        });
    }

    public static boolean isSameDay(Date date, Calendar day) {
        if (date == null) return false;
        Calendar other = Calendar.getInstance();
        other.setTime(date);
        return other.get(Calendar.YEAR) == day.get(Calendar.YEAR)
                && other.get(Calendar.DAY_OF_YEAR) == day.get(Calendar.DAY_OF_YEAR);
    }

    public static float distanceKm(double lat1, double lng1, double lat2, double lng2) {
        float[] results = new float[1];
        Location.distanceBetween(lat1, lng1, lat2, lng2, results);
        return results[0] / 1000f;
    }

    public static float distanceKm(Location from, Event event) {
        return distanceKm(from.getLatitude(), from.getLongitude(), event.latitude, event.longitude);
    }

    public static Location libertiesCentre() {
        Location location = new Location("default");
        location.setLatitude(LIBERTIES_LAT);
        location.setLongitude(LIBERTIES_LNG);
        return location;
    }

    public static void sortByStartTime(List<Event> events) {
        Collections.sort(events, (a, b) -> {
            if (a.startTime == null) return 1;
            if (b.startTime == null) return -1;
            return a.startTime.compareTo(b.startTime);
        });
    }
}
