package com.example.libertieseventsandservices;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Date;

import com.example.libertieseventsandservices.model.Event;

// Sets up the reminder notification for 1 hour before an event.
// AlarmManager wakes up ReminderReceiver at the right time, even if the app is closed.
public class ReminderHelper {

    public static final String CHANNEL_ID = "event_reminders";
    private static final long ONE_HOUR = 60 * 60 * 1000L;

    // Android 8+ needs a notification channel before you can show any notifications
    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    "Event reminders", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Reminders for events you have subscribed to");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    public static void scheduleReminder(Context context, Event event) {
        if (event.startTime == null) return;

        long now = System.currentTimeMillis();
        long start = event.startTime.getTime();
        if (start <= now) return;   // already started so no point reminding

        long remindAt = start - ONE_HOUR;
        if (remindAt < now) {
            // less than an hour to go, so just remind them in 10 seconds
            remindAt = now + 10 * 1000;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarmManager.set(AlarmManager.RTC_WAKEUP, remindAt,
                makePendingIntent(context, event.id, event.title, event.startTime));
    }

    // used when someone unsubscribes
    public static void cancelReminder(Context context, String eventId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarmManager.cancel(makePendingIntent(context, eventId, "", null));
    }

    // the same eventId always gives the same PendingIntent (same request code),
    // that's how cancelReminder can find the alarm again later
    private static PendingIntent makePendingIntent(Context context, String eventId,
                                                   String title, Date start) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra("eventId", eventId);
        intent.putExtra("title", title);
        intent.putExtra("time", Utils.formatTime(start));
        return PendingIntent.getBroadcast(context, eventId.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
