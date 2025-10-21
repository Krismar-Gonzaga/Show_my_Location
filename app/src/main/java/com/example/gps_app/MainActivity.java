package com.example.gps_app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    private TextView tvLatitude, tvLongitude, tvStatus;
    private Button btnGetLocation;
    private FusedLocationProviderClient fusedLocationClient;
    private GoogleMap googleMap;
    private static final String TAG = "GPS_Debug";
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Log.d(TAG, "onCreate: Activity created");

        // Initialize views
        tvLatitude = findViewById(R.id.tvLatitude);
        tvLongitude = findViewById(R.id.tvLongitude);
        tvStatus = findViewById(R.id.tvStatus);
        btnGetLocation = findViewById(R.id.btnGetLocation);

        tvStatus.setText("App started - Checking permissions...");

        // Initialize location client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Setup map
        setupMap();

        btnGetLocation.setOnClickListener(v -> {
            Log.d(TAG, "Get Location button clicked");
            getCurrentLocation();
        });

        // Check permissions immediately
        checkPermissions();
    }

    private void setupMap() {
        Log.d(TAG, "Setting up map");
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
            tvStatus.setText("Map loading...");
        } else {
            Log.e(TAG, "Map fragment is null!");
            tvStatus.setText("Error: Map not available");
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        Log.d(TAG, "onMapReady: Map is ready");
        this.googleMap = googleMap;

        // Basic map configuration
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setCompassEnabled(true);

        tvStatus.setText("Map ready - Checking location...");

        // Try to get location when map is ready
        getCurrentLocation();
    }

    private void checkPermissions() {
        Log.d(TAG, "Checking permissions");
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "Permissions already granted");
            tvStatus.setText("Permissions granted - Ready to get location");
            checkLocationEnabled(); // ADDED THIS CALL
        } else {
            Log.d(TAG, "Requesting permissions");
            tvStatus.setText("Requesting location permissions...");
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    // ADD THIS MISSING METHOD
    private void checkLocationEnabled() {
        if (!isLocationEnabled()) {
            Log.d(TAG, "Location services are disabled");
            tvStatus.setText("Location services disabled");
            showLocationDisabledDialog();
        } else {
            Log.d(TAG, "Location services are enabled");
            tvStatus.setText("Location enabled - Ready to get location");
        }
    }

    @SuppressLint("MissingPermission")
    private void getCurrentLocation() {
        Log.d(TAG, "getCurrentLocation: Attempting to get location");

        if (!checkLocationPermission()) {
            Log.d(TAG, "No permission, requesting...");
            checkPermissions();
            return;
        }

        if (!isLocationEnabled()) {
            Log.d(TAG, "Location not enabled");
            showLocationDisabledDialog();
            return;
        }

        tvStatus.setText("Getting location...");
        Log.d(TAG, "Requesting last location");

        fusedLocationClient.getLastLocation()
                .addOnCompleteListener(this, new OnCompleteListener<Location>() {
                    @Override
                    public void onComplete(@NonNull Task<Location> task) {
                        if (task.isSuccessful() && task.getResult() != null) {
                            Location location = task.getResult();
                            Log.d(TAG, "Location obtained: " + location.getLatitude() + ", " + location.getLongitude());
                            updateLocationUI(location);
                        } else {
                            String error = task.getException() != null ? task.getException().getMessage() : "Unknown error";
                            Log.e(TAG, "Failed to get location: " + error);
                            tvStatus.setText("Location failed: " + error);
                            Toast.makeText(MainActivity.this, "Location error: " + error, Toast.LENGTH_LONG).show();

                            // Try alternative method
                            startLocationUpdates();
                        }
                    }
                });
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        Log.d(TAG, "Starting location updates");
        tvStatus.setText("Starting location updates...");

        LocationRequest locationRequest = LocationRequest.create();
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
        locationRequest.setInterval(10000);
        locationRequest.setFastestInterval(5000);

        LocationCallback locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) {
                    Log.d(TAG, "Location result is null in updates");
                    return;
                }
                for (Location location : locationResult.getLocations()) {
                    Log.d(TAG, "Update received: " + location.getLatitude() + ", " + location.getLongitude());
                    updateLocationUI(location);
                    // Stop after first update for testing
                    fusedLocationClient.removeLocationUpdates(this);
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    private void updateLocationUI(Location location) {
        if (location == null) {
            Log.e(TAG, "Location is null in UI update");
            tvStatus.setText("Location is null");
            return;
        }

        double lat = location.getLatitude();
        double lng = location.getLongitude();

        Log.d(TAG, "Updating UI with location: " + lat + ", " + lng);

        tvLatitude.setText(String.format("Latitude: %.6f", lat));
        tvLongitude.setText(String.format("Longitude: %.6f", lng));
        tvStatus.setText("Location found!");

        // Update map
        if (googleMap != null) {
            LatLng latLng = new LatLng(lat, lng);
            googleMap.clear();
            googleMap.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title("You are here"));
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f));
            Log.d(TAG, "Map updated with marker");
        }

        Toast.makeText(this, "Location found!", Toast.LENGTH_SHORT).show();
    }

    private boolean checkLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean isLocationEnabled() {
        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }

    private void showLocationDisabledDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Location Disabled")
                .setMessage("Please enable location services to use this app")
                .setPositiveButton("Enable", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Permission granted by user");
                tvStatus.setText("Permission granted - Getting location...");
                checkLocationEnabled(); // ADDED THIS CALL
                getCurrentLocation();
            } else {
                Log.d(TAG, "Permission denied by user");
                tvStatus.setText("Location permission denied");
                Toast.makeText(this, "Location permission is required", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Check if location was enabled while app was in background
        checkLocationEnabled();
    }
}