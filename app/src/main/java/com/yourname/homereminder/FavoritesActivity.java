package com.yourname.homereminder;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.nativead.MediaView;
import com.google.android.gms.ads.nativead.NativeAdView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class FavoritesActivity extends AppCompatActivity {

    private Button btnAddFavorite;
    private RecyclerView recyclerFavorites;
    private FavoritesAdapter adapter;
    private List<FavoriteItem> favoritesList;

    private SharedPreferences prefs;
    private Gson gson;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorites);

        // --- Ads setup ---
//        FrameLayout adContainer = findViewById(R.id.bannerAdContainer2);
//        if (adContainer != null) {
//            AdView adView = new AdView(this);
//            adView.setAdSize(AdSize.BANNER);
//            adView.setAdUnitId("ca-app-pub-7423938214080069/6008506505"); // replace with your own
//            adContainer.addView(adView);
//            AdRequest adRequest = new AdRequest.Builder().build();
//            adView.loadAd(adRequest);
//        }
        /* ----------  ADS  ---------- */
        MobileAds.initialize(this, status -> { });

        // 1.  Banner – size & unit-id are already in XML
        //AdView bannerAd = findViewById(R.id.bannerAd);
        //bannerAd.loadAd(new AdRequest.Builder().build());

        // 2.  Native video – add null-safe accessors
        AdLoader videoLoader = new AdLoader.Builder(this, "ca-app-pub-7423938214080069/6008506505")
                .forNativeAd(nativeAd -> {
                    NativeAdView adView = (NativeAdView) getLayoutInflater()
                            .inflate(R.layout.ad_native_video, null, false);

                    MediaView mediaView = adView.findViewById(R.id.ad_media);
                    TextView headline  = adView.findViewById(R.id.ad_headline);

                    if (mediaView != null) adView.setMediaView(mediaView);
                    if (headline  != null) {
                        headline.setText(nativeAd.getHeadline());
                        adView.setHeadlineView(headline);
                    }
                    adView.setNativeAd(nativeAd);

                    FrameLayout container = findViewById(R.id.bannerAdContainer2);
                    container.removeAllViews();
                    container.addView(adView);
                })
                .build();
        videoLoader.loadAd(new AdRequest.Builder().build());

        // --- SharedPreferences setup ---
        prefs = getSharedPreferences("home_reminder_prefs", MODE_PRIVATE);
        gson = new Gson();

        // --- UI setup ---
        recyclerFavorites = findViewById(R.id.recyclerFavorites);
        btnAddFavorite = findViewById(R.id.btnAddFavorite);

        favoritesList = loadFavorites();

        adapter = new FavoritesAdapter(favoritesList, this, new FavoritesAdapter.OnFavActionListener() {
            @Override
            public void onSelect(FavoriteItem item) {
                selectFavorite(item);
            }

            @Override
            public void onDelete(FavoriteItem item) {
                deleteFavorite(item);
            }
        });

        recyclerFavorites.setLayoutManager(new LinearLayoutManager(this));
        recyclerFavorites.setAdapter(adapter);
        recyclerFavorites.setLayoutManager(new LinearLayoutManager(this));

        DividerItemDecoration divider =
                new DividerItemDecoration(this, DividerItemDecoration.VERTICAL);

        recyclerFavorites.addItemDecoration(divider);


        btnAddFavorite.setOnClickListener(v -> {
            if (favoritesList.size() < 3) {
                openMapForFavorite();
            } else {
                Toast.makeText(this, "Max 3 favorites reached", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 200 && resultCode == RESULT_OK && data != null) {
            double lat = data.getDoubleExtra("lat", 0);
            double lng = data.getDoubleExtra("lng", 0);
            addFavorite(lat, lng);
        }
    }

    private void addFavorite(double lat, double lng) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Favorite name");

        final EditText input = new EditText(this);
        input.setHint("e.g. Home, School");
        builder.setView(input);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            FavoriteItem favorite = new FavoriteItem(name, lat, lng);
            favoritesList.add(favorite);
            adapter.notifyItemInserted(favoritesList.size() - 1);
            saveFavorites();
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void deleteFavorite(FavoriteItem item) {
        int index = favoritesList.indexOf(item);
        if (index != -1) {
            favoritesList.remove(index);
            adapter.notifyItemRemoved(index);
            saveFavorites();
        }
    }

    private void selectFavorite(FavoriteItem item) {
        Intent intent = new Intent();
        intent.putExtra("lat", item.getLat());
        intent.putExtra("lng", item.getLng());
        setResult(RESULT_OK, intent);
        finish();
    }

    private void openMapForFavorite() {
        Intent i = new Intent(FavoritesActivity.this, MapPickActivity.class);
        i.putExtra("mode", "add_favorite");
        startActivityForResult(i, 200);
    }

    // --- SharedPreferences helper methods ---
    private void saveFavorites() {
        String json = gson.toJson(favoritesList);
        prefs.edit().putString("favorites_list", json).apply();
    }

    private List<FavoriteItem> loadFavorites() {
        String json = prefs.getString("favorites_list", "");
        if (json.isEmpty()) return new ArrayList<>();
        Type type = new TypeToken<List<FavoriteItem>>() {}.getType();
        return gson.fromJson(json, type);
    }
}
