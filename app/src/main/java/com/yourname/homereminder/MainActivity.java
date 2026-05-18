package com.yourname.homereminder;   // <- your real package

import android.Manifest;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.util.Log;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;

import com.google.android.gms.ads.nativead.MediaView;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdView;
import com.google.android.gms.location.*;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.OnFailureListener;


public class MainActivity extends AppCompatActivity {

    private static final int LOC_REQ_CODE = 101;
    private static final int BG_LOC_REQ_CODE = 102;
    private FusedLocationProviderClient fusedLocationClient;
    private GeofencingClient geofencingClient;
    private PendingIntent geofencePendingIntent;
    private static final int NOTIF_REQ = 301;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


        setContentView(R.layout.fragment_notify_me);   // instead of fragment_notify_me

        /* ----------  ADS  ---------- */
        MobileAds.initialize(this, status -> { });

        // 1.  Banner – size & unit-id are already in XML
        //AdView bannerAd = findViewById(R.id.bannerAd);
        //bannerAd.loadAd(new AdRequest.Builder().build());

        // 2.  Native video – add null-safe accessors
        AdLoader videoLoader = new AdLoader.Builder(this, "ca-app-pub-7423938214080069/6000884874")
                .forNativeAd(nativeAd -> {
                    NativeAdView adView = (NativeAdView) getLayoutInflater()
                            .inflate(R.layout.ad_native_video, null, false);

                    MediaView mediaView = adView.findViewById(R.id.ad_media);
                    TextView  headline  = adView.findViewById(R.id.ad_headline);

                    if (mediaView != null) adView.setMediaView(mediaView);
                    if (headline  != null) {
                        headline.setText(nativeAd.getHeadline());
                        adView.setHeadlineView(headline);
                    }
                    adView.setNativeAd(nativeAd);

                    FrameLayout container = findViewById(R.id.videoAdContainer);
                    container.removeAllViews();
                    container.addView(adView);
                })
                .build();
        videoLoader.loadAd(new AdRequest.Builder().build());

        /* ----------  REST OF YOUR CODE (UNCHANGED)  ---------- */
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        geofencingClient   = LocationServices.getGeofencingClient(this);

        // Create notification channel (required for Android 8.0+)
        createNotificationChannel();
        
        // Request battery optimization exemption
        requestBatteryOptimization();

        Button btnSave     = findViewById(R.id.btnSave);
        Button btnPickMap  = findViewById(R.id.btnPickMap);
        Button btnClear    = findViewById(R.id.btnClear);


        btnSave.setOnClickListener(v -> saveReminderClicked());
        btnPickMap.setOnClickListener(v -> openMapPicker());
        btnClear.setOnClickListener(v -> clearEverything());



        Button btnFavorites = findViewById(R.id.btnFavorites);
        btnFavorites.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, FavoritesActivity.class);
            startActivityForResult(i, 300);  // 300 = request code for favorites
        });
        checkNotificationPermission();




    }

    /* ----------  MAP PICKER  ---------- */
    private void openMapPicker() {
        Intent i = new Intent(this, MapPickActivity.class);
        startActivityForResult(i, 104);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if ((requestCode == 104 || requestCode == 300) && resultCode == RESULT_OK) {
            // Get lat/lng from either MapPickActivity or FavoritesActivity
            double lat = data.getDoubleExtra("lat", 0);
            double lng = data.getDoubleExtra("lng", 0);
            saveHome(lat, lng);  // Save location to SharedPreferences

            if (requestCode == 300) {
                Toast.makeText(this, "Favorite selected ✔", Toast.LENGTH_SHORT).show();
            }

        } else if (requestCode == 104 && resultCode == RESULT_CANCELED) {
            Toast.makeText(this, "No place selected", Toast.LENGTH_SHORT).show();
        } else if (requestCode == 300 && resultCode == RESULT_CANCELED) {
            Toast.makeText(this, "No favorite selected", Toast.LENGTH_SHORT).show();
        }
    }


    /* ----------  REMINDER  ---------- */
    private void saveReminderClicked() {
        String text = ((EditText) findViewById(R.id.etReminder)).getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "Enter a reminder", Toast.LENGTH_SHORT).show();
            return;
        }

        saveReminderText(text);
        addGeofence();
        Toast.makeText(this, "Reminder started", Toast.LENGTH_SHORT).show();
    }



    private void saveReminderText(String text) {
        getSharedPreferences("home", MODE_PRIVATE)
                .edit()
                .putString("reminder", text)
                .apply();
        Toast.makeText(this, "Reminder saved", Toast.LENGTH_SHORT).show();
    }

    private void clearEverything() {
        GeofencingClient client = LocationServices.getGeofencingClient(this);
        client.removeGeofences(java.util.Collections.singletonList("home"));
        getSharedPreferences("home", MODE_PRIVATE).edit().clear().apply();
        Toast.makeText(this, "Reminder cleared", Toast.LENGTH_SHORT).show();
    }

    /* ----------  LOCATION / GEOFENCE  ---------- */
    private void checkThenRequestLocation() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                    },
                    LOC_REQ_CODE);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(this,
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},
                    BG_LOC_REQ_CODE);
        } else {
            getHomeLocation();
        }
    }

    private void getHomeLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location == null) {
                        Toast.makeText(this, "Location not available, try again", Toast.LENGTH_SHORT).show();
                    } else {
                        double lat = location.getLatitude();
                        double lng = location.getLongitude();
                        Toast.makeText(this, "Home set: " + lat + ", " + lng, Toast.LENGTH_LONG).show();
                        saveHome(lat, lng);
                    }
                });
    }

    private void saveHome(double lat, double lng) {
        getSharedPreferences("home", MODE_PRIVATE)
                .edit()
                .putFloat("lat", (float) lat)
                .putFloat("lng", (float) lng)
                .apply();
        Toast.makeText(this, "Home saved ✔", Toast.LENGTH_SHORT).show();
    }

    private void addGeofence() {
        SharedPreferences prefs = getSharedPreferences("home", MODE_PRIVATE);
        float lat = prefs.getFloat("lat", Float.MAX_VALUE);
        float lng = prefs.getFloat("lng", Float.MAX_VALUE);
        if (lat == Float.MAX_VALUE) {
            Toast.makeText(this, "Set home location first", Toast.LENGTH_SHORT).show();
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

        if (geofencePendingIntent == null) {
            Intent intent = new Intent(this, GeofenceReceiver.class);
            intent.setAction("com.yourname.homereminder.ACTION_GEOFENCE");

            geofencePendingIntent = PendingIntent.getBroadcast(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE
            );

        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            geofencingClient.addGeofences(request, geofencePendingIntent)
                    .addOnSuccessListener(unused ->
                            Toast.makeText(this, "Geofence active - will notify on entry", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Geofence failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }


    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        // --- Location permission ---
        if (requestCode == LOC_REQ_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    showBgLocationRationale(); // show background location dialog
                } else {
                    getHomeLocation();
                }
            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_LONG).show();
            }

        } else if (requestCode == BG_LOC_REQ_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getHomeLocation();
            } else {
                Toast.makeText(this, "Background location denied", Toast.LENGTH_LONG).show();
            }

            // --- Notification permission ---
        } else if (requestCode == 301) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted - just confirm, don't send a test notification
                Toast.makeText(this, "Notification permission granted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Notification permission denied", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void populateNativeVideoAd(NativeAd nativeAd, NativeAdView adView) {
        adView.setMediaView(adView.findViewById(R.id.ad_media));
        adView.setHeadlineView(adView.findViewById(R.id.ad_headline));
        ((TextView) adView.getHeadlineView()).setText(nativeAd.getHeadline());
        adView.setNativeAd(nativeAd);
    }
    // ----------  NEW METHOD  ----------
    private void showBgLocationRationale() {
        new AlertDialog.Builder(this)
                .setTitle("Background location needed")
                .setMessage("This app needs background location to trigger reminders when you arrive home, even if the app is closed.")
                .setPositiveButton("OK", (dialog, which) ->
                        ActivityCompat.requestPermissions(this,
                                new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},
                                BG_LOC_REQ_CODE))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ----------  REMINDER DELAY COUNTDOWN  ----------
    // Delay is now handled by Geofence loitering delay - no longer need CountDownTimer

    private void showReminderNotification() {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "reminder_channel")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Reminder Activated")
                .setContentText("Your reminder is now activated")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        androidx.core.app.NotificationManagerCompat notificationManager =
                androidx.core.app.NotificationManagerCompat.from(this);
        
        // Check permission before showing notification
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                // Request permission from app if user is still in it
                if (ContextCompat.checkSelfPermission(this,
                        Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.POST_NOTIFICATIONS},
                            NOTIF_REQ);
                }
                return;
            }
        }
        
        // Send notification
        notificationManager.notify(1, builder.build());
    }
    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIF_REQ);
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Reminder Notifications";
            String description = "Notifications for reminder countdowns";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel("reminder_channel", name, importance);
            channel.setDescription(description);
            
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    private void requestBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (!powerManager.isIgnoringBatteryOptimizations(getPackageName())) {
                new AlertDialog.Builder(this)
                        .setTitle("Unrestricted Battery Usage")
                        .setMessage("Unrestricted battery usage will allow the app to reliably trigger reminders even when your phone is idle or sleeping.")
                        .setPositiveButton("Allow", (dialog, which) -> {
                            Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                            intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        })
                        .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                        .show();
            }
        }
    }

}