package com.yourname.homereminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;

public class DelayedReminderReceiver extends BroadcastReceiver {

    private static final String TAG = "DelayedReminderReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "Delayed reminder alarm fired - activating geofence");
        
        // When the alarm fires, add the geofence directly
        addGeofenceFromReceiver(context);
    }

    private void addGeofenceFromReceiver(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("home", Context.MODE_PRIVATE);
        float lat = prefs.getFloat("lat", Float.MAX_VALUE);
        float lng = prefs.getFloat("lng", Float.MAX_VALUE);
        
        if (lat == Float.MAX_VALUE) {
            Log.e(TAG, "Home location not set");
            return;
        }

        Geofence geofence = new Geofence.Builder()
                .setRequestId("home")
                .setCircularRegion(lat, lng, 200)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .build();

        GeofencingRequest request = new GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofence(geofence)
                .build();

        Intent geofenceIntent = new Intent(context, GeofenceReceiver.class);
        geofenceIntent.setAction("com.yourname.homereminder.ACTION_GEOFENCE");
        
        android.app.PendingIntent geofencePendingIntent = android.app.PendingIntent.getBroadcast(
                context,
                0,
                geofenceIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE
        );

        GeofencingClient geofencingClient = LocationServices.getGeofencingClient(context);
        
        try {
            geofencingClient.addGeofences(request, geofencePendingIntent)
                    .addOnSuccessListener(unused -> Log.d(TAG, "Geofence activated from delayed receiver"))
                    .addOnFailureListener(e -> Log.e(TAG, "Geofence failed: " + e.getMessage()));
        } catch (SecurityException e) {
            Log.e(TAG, "Security exception adding geofence: " + e.getMessage());
        }
    }
}

