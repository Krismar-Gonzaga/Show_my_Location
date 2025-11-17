package com.example.gps_app;

public class LocationObject {
    String Location_Name;
    double longitude, latitude;

    public  LocationObject (String Location_Name, double longitude, double latitude){
        this.Location_Name = Location_Name;
        this.longitude = longitude;
        this.latitude = latitude;
    }


    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getLocation_Name() {
        return Location_Name;
    }
}
