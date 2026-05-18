package com.yourname.homereminder;

public class FavoriteItem {
    private String name;
    private double lat;
    private double lng;

    // Default constructor required for Firestore
    public FavoriteItem() {}

    public FavoriteItem(String name, double lat, double lng) {
        this.name = name;
        this.lat = lat;
        this.lng = lng;
    }

    public String getName() { return name; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }

    public void setName(String name) { this.name = name; }
    public void setLat(double lat) { this.lat = lat; }
    public void setLng(double lng) { this.lng = lng; }
}

