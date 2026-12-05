package com.example.libertieseventsandservices;

import android.location.Location;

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
        Date end = event.endTime != null ? event.endTime : event.startTime;
        return end != null && end.after(new Date());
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
