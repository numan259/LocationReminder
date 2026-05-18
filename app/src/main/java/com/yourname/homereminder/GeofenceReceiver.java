package com.yourname.homereminder;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofenceStatusCodes;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingEvent;
import com.google.android.gms.location.LocationServices;

public class GeofenceReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "home_ch";
    private static final int NOTIF_ID = 123;
    private static final String TAG = "GeofenceReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "GeofenceReceiver triggered");

        // Handle boot completed
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.d(TAG, "Boot completed - app restored");
            return;
        }

        // Parse geofencing event
        GeofencingEvent geofencingEvent = GeofencingEvent.fromIntent(intent);
        if (geofencingEvent == null) {
            Log.e(TAG, "GeofencingEvent is null");
            return;
        }

        if (geofencingEvent.hasError()) {
            String errorMessage = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.getErrorCode());
            Log.e(TAG, "Geofencing error: " + errorMessage);
            return;
        }

        // Check if it's an ENTER or DWELL transition
        int geofenceTransition = geofencingEvent.getGeofenceTransition();
        if (geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER && 
            geofenceTransition != Geofence.GEOFENCE_TRANSITION_DWELL) {
            Log.d(TAG, "Not an ENTER or DWELL transition, ignoring");
            return;
        }

        // Get the reminder text
        SharedPreferences prefs = context.getSharedPreferences("home", Context.MODE_PRIVATE);
        String reminder = prefs.getString("reminder", "You've arrived home!");

        // Create notification channel
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "Location Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            nm.createNotificationChannel(ch);
        }

        // Build and show notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Location Reminder")
                .setContentText(reminder)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        // Check if POST_NOTIFICATIONS permission is granted (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                Log.w(TAG, "POST_NOTIFICATIONS permission not granted, notification blocked");
                return;
            }
        }

        NotificationManagerCompat.from(context).notify(NOTIF_ID, builder.build());
        Log.d(TAG, "Notification shown: " + reminder);

        // Do NOT remove geofence - let it trigger repeatedly
    }
}
