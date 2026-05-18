package com.yourname.homereminder;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

/*  Places SDK for the search button  */
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.widget.Autocomplete;
import com.google.android.libraries.places.widget.model.AutocompleteActivityMode;

import java.util.Arrays;

public class MapPickActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap map;
    private FloatingActionButton fabMyLoc;
    private Button btnConfirm;
    private MaterialButton btnSearch;
    private FusedLocationProviderClient fusedLocationClient;
    private static final int SEARCH_REQ = 105;
    private static final int MAP_LOC_REQ = 201;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        checkMapLocationPermission();
        setContentView(R.layout.activity_map_pick);

        // Initialize Places SDK with API key from BuildConfig
        if (!Places.isInitialized()) {
            Places.initialize(getApplicationContext(), BuildConfig.GOOGLE_PLACES_API_KEY);
        }

        /* ---- Search button (looks like a bar) ---- */
        btnSearch = findViewById(R.id.btnSearch);
        btnSearch.setOnClickListener(v -> performSearch());

        /* ---- Map & buttons ---- */
        fabMyLoc   = findViewById(R.id.fabMyLoc);
        btnConfirm = findViewById(R.id.btnConfirm);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        mapFragment.getMapAsync(this);

        fabMyLoc.setOnClickListener(v -> moveToMyLocation());
        btnConfirm.setOnClickListener(v -> returnCameraTarget());
    }

    /* ---------- Search ---------- */
    private void performSearch() {
        Intent intent = new Autocomplete.IntentBuilder(
                AutocompleteActivityMode.OVERLAY,
                Arrays.asList(Place.Field.LAT_LNG, Place.Field.NAME))
                .build(this);
        startActivityForResult(intent, SEARCH_REQ);
    }

    /* ---------- Map ---------- */
    @Override
    public void onMapReady(GoogleMap googleMap) {
        map = googleMap;
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            map.setMyLocationEnabled(true);
        }
        map.getUiSettings().setMyLocationButtonEnabled(false);
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(41.0, 29.0), 15f));
    }

    private void moveToMyLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        LatLng me = new LatLng(location.getLatitude(), location.getLongitude());
                        map.animateCamera(CameraUpdateFactory.newLatLngZoom(me, 17f));
                    }
                });
    }

    /* ---------- Result ---------- */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);   // <- remove the extra "int"
        if (requestCode == SEARCH_REQ && resultCode == RESULT_OK) {
            Place place = Autocomplete.getPlaceFromIntent(data);
            LatLng latLng = place.getLatLng();
            if (latLng != null) {
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 17f));
            }
        } else if (requestCode == SEARCH_REQ && resultCode == RESULT_CANCELED) {
            // user cancelled search
        }
    }

    /* ---------- Finish ---------- */
    private void returnCameraTarget() {
        LatLng target = map.getCameraPosition().target;
        Intent i = new Intent();
        i.putExtra("lat", target.latitude);
        i.putExtra("lng", target.longitude);
        setResult(RESULT_OK, i);
        finish();
    }
    private void checkMapLocationPermission() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    MAP_LOC_REQ);
        }
    }
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == MAP_LOC_REQ) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED &&
                    map != null) {

                if (ActivityCompat.checkSelfPermission(this,
                        Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED) {

                    map.setMyLocationEnabled(true);
                }
            }
        }

    }


}