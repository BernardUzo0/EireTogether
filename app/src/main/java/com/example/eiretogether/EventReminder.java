package com.example.eiretogether;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.time.Instant;

public class EventReminder {

    private static final long REMINDER_TIME =
            30 * 60 * 1000L;

    private static final int NOTIFICATION_PERMISSION = 160;

    // display the reminder options
    public static void showOptions(
            Activity activity,
            String eventId) {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null || eventId == null) {
            return;
        }

        String userId = user.getUid();

        String[] options = {
                "Remind me 30 minutes before",
                "Cancel reminder"
        };

        new AlertDialog.Builder(activity)
                .setTitle("Event Reminder")
                .setItems(options, (dialog, position) -> {

                    if (position == 0) {

                        checkSubscription(
                                activity,
                                userId,
                                eventId
                        );

                    } else {

                        cancel(activity, userId, eventId);

                        Toast.makeText(
                                activity,
                                "Reminder cancelled",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private static void checkSubscription(
            Activity activity,
            String userId,
            String eventId) {

        // connect to firebase
        DatabaseReference database =
                FirebaseDatabase.getInstance(
                        activity.getString(R.string.database_url)
                ).getReference();

        // check that the user is subscribed
        database.child("subscriptions")
                .child(userId)
                .child(eventId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (!isActiveUser(activity, userId)) {
                        return;
                    }

                    Boolean subscribed =
                            snapshot.getValue(Boolean.class);

                    if (!Boolean.TRUE.equals(subscribed)) {

                        Toast.makeText(
                                activity,
                                "Subscribe to this event first",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    // retrieve the event information
                    database.child("events")
                            .child(eventId)
                            .get()
                            .addOnSuccessListener(event -> {

                                if (!isActiveUser(activity, userId)) {
                                    return;
                                }

                                String title = event
                                        .child("title")
                                        .getValue(String.class);

                                String start = event
                                        .child("datetime")
                                        .child("start")
                                        .getValue(String.class);

                                if (title == null || start == null) {

                                    Toast.makeText(
                                            activity,
                                            "Event information unavailable",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    return;
                                }

                                schedule(
                                        activity,
                                        userId,
                                        eventId,
                                        title,
                                        start
                                );
                            })
                            .addOnFailureListener(error ->

                                    Toast.makeText(
                                            activity,
                                            "Unable to retrieve event",
                                            Toast.LENGTH_SHORT
                                    ).show()
                            );
                })
                .addOnFailureListener(error ->

                        Toast.makeText(
                                activity,
                                "Unable to check subscription",
                                Toast.LENGTH_SHORT
                        ).show()
                );
    }

    private static boolean isActiveUser(
            Activity activity,
            String userId) {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        return !activity.isFinishing()
                && !activity.isDestroyed()
                && user != null
                && userId.equals(user.getUid());
    }

    private static void schedule(
            Activity activity,
            String userId,
            String eventId,
            String title,
            String start) {

        long eventStart;

        try {

            // convert the firebase date into milliseconds
            eventStart = Instant.parse(start)
                    .toEpochMilli();

        } catch (Exception e) {

            Toast.makeText(
                    activity,
                    "Invalid event date",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        long currentTime = System.currentTimeMillis();

        // prevent reminders for past events
        if (eventStart <= currentTime) {

            Toast.makeText(
                    activity,
                    "This event has already started",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // request notification permission on android 13+
        if (Build.VERSION.SDK_INT >= 33
                && ActivityCompat.checkSelfPermission(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    activity,
                    new String[]{
                            Manifest.permission.POST_NOTIFICATIONS
                    },
                    NOTIFICATION_PERMISSION
            );

            Toast.makeText(
                    activity,
                    "Allow notifications, then set the reminder again",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        NotificationManager notificationManager =
                (NotificationManager) activity.getSystemService(
                        Context.NOTIFICATION_SERVICE
                );

        if (!notificationManager.areNotificationsEnabled()) {

            Toast.makeText(
                    activity,
                    "Enable notifications in app settings",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // calculate the reminder time
        long reminderTime = eventStart - REMINDER_TIME;

        // request an immediate reminder if the event is starting soon
        if (reminderTime <= currentTime) {

            reminderTime = currentTime;
        }

        // create the intent for the broadcast receiver
        Intent intent = createIntent(
                activity,
                userId,
                eventId
        );

        intent.putExtra("event_title", title);
        intent.putExtra("event_start", eventStart);

        // create the pending intent
        PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                        activity,
                        0,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE
                );

        // retrieve the android alarm service
        AlarmManager alarmManager =
                (AlarmManager) activity.getSystemService(
                        Context.ALARM_SERVICE
                );

        // schedule an approximate alarm
        alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                reminderTime,
                pendingIntent
        );

        Toast.makeText(
                activity,
                "Event reminder scheduled",
                Toast.LENGTH_SHORT
        ).show();
    }

    // create a unique intent for each user and event
    private static Intent createIntent(
            Context context,
            String userId,
            String eventId) {

        Intent intent = new Intent(
                context,
                ReminderReceiver.class
        );

        Uri reminderId = new Uri.Builder()
                .scheme("eiretogether")
                .authority("reminder")
                .appendPath(userId)
                .appendPath(eventId)
                .build();

        intent.setData(reminderId);

        intent.putExtra("user_id", userId);
        intent.putExtra("event_id", eventId);

        return intent;
    }

    // cancel an existing event reminder
    public static void cancel(
            Context context,
            String userId,
            String eventId) {

        Intent intent = createIntent(
                context,
                userId,
                eventId
        );

        PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                        context,
                        0,
                        intent,
                        PendingIntent.FLAG_NO_CREATE
                                | PendingIntent.FLAG_IMMUTABLE
                );

        if (pendingIntent != null) {

            AlarmManager alarmManager =
                    (AlarmManager) context.getSystemService(
                            Context.ALARM_SERVICE
                    );

            alarmManager.cancel(pendingIntent);

            pendingIntent.cancel();
        }

        // remove any existing notification for this event
        NotificationManager manager =
                (NotificationManager) context.getSystemService(
                        Context.NOTIFICATION_SERVICE
                );

        manager.cancel(userId + "/" + eventId, 1);
    }
}
