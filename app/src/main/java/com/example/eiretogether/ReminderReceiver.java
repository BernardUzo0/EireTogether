package com.example.eiretogether;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import androidx.core.app.ActivityCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID =
            "event_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {

        // retrieve the event information
        String eventId = intent.getStringExtra("event_id");

        String title = intent.getStringExtra("event_title");

        String userId = intent.getStringExtra("user_id");

        long eventStart = intent.getLongExtra(
                "event_start",
                0
        );

        if (eventId == null
                || title == null
                || userId == null) {

            return;
        }

        // do not display reminders for another account
        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null
                || !userId.equals(user.getUid())) {

            return;
        }

        // ignore reminders delivered after the event starts
        if (eventStart <= System.currentTimeMillis()) {

            return;
        }

        // check notification permission
        if (Build.VERSION.SDK_INT >= 33
                && ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        // retrieve the notification manager
        NotificationManager manager =
                (NotificationManager) context.getSystemService(
                        Context.NOTIFICATION_SERVICE
                );

        if (!manager.areNotificationsEnabled()) {

            return;
        }

        // create the notification channel
        NotificationChannel channel =
                new NotificationChannel(
                        CHANNEL_ID,
                        "Event Reminders",
                        NotificationManager.IMPORTANCE_HIGH
                );

        channel.setDescription(
                "Reminders for subscribed community events"
        );

        manager.createNotificationChannel(channel);

        // open the event details when the notification is selected
        Intent detailIntent = new Intent(
                context,
                EventDetailActivity.class
        );

        detailIntent.putExtra(
                MainActivity.EXTRA_EVENT_ID,
                eventId
        );

        detailIntent.putExtra(
                "from_subscriptions",
                true
        );

        detailIntent.setData(
                new Uri.Builder()
                        .scheme("eiretogether")
                        .authority("event")
                        .appendPath(userId)
                        .appendPath(eventId)
                        .build()
        );

        detailIntent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        PendingIntent pendingIntent =
                PendingIntent.getActivity(
                        context,
                        0,
                        detailIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE
                );

        // create the event notification
        Notification notification =
                new Notification.Builder(
                        context,
                        CHANNEL_ID
                )
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle("Upcoming Community Event")
                        .setContentText(title + " is starting soon")
                        .setStyle(
                                new Notification.BigTextStyle()
                                        .bigText(
                                                title
                                                        + " is starting soon. "
                                                        + "Tap to view event details."
                                        )
                        )
                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true)
                        .build();

        // display the notification
        manager.notify(
                userId + "/" + eventId,
                1,
                notification
        );
    }
}
