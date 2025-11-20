package com.example.gps_app;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.Manifest;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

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
import com.example.gps_app.databinding.ActivityMapsBinding;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class MapsActivity extends FragmentActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private ActivityMapsBinding binding;
    private Button showAllLocationbtn;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;
    private static final String PREFS_NAME = "PinnedLocationsPrefs";
    private static final String KEY_LOCATIONS = "PinnedLocations";

    // Variables for edit mode
    private boolean isEditMode = false;
    private LocationObject locationToEdit;
    private String originalLocationName;
    private LocationObject originalLocationState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMapsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        mapFragment.getMapAsync(this);

        showAllLocationbtn = findViewById(R.id.alllocatioBtn);
        showAllLocationbtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showAllLocationDialog();
            }
        });

        createLocationCallback();
    }

    private void createLocationCallback() {
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult != null && locationResult.getLastLocation() != null) {
                    LatLng currentLocation = new LatLng(
                            locationResult.getLastLocation().getLatitude(),
                            locationResult.getLastLocation().getLongitude()
                    );
                    mMap.addMarker(new MarkerOptions().position(currentLocation).title("You are here"));
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 16));
                    Toast.makeText(MapsActivity.this, "Location found!", Toast.LENGTH_SHORT).show();

                    // Stop location updates after getting the location
                    fusedLocationClient.removeLocationUpdates(locationCallback);
                }
            }
        };
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        // Set map click listener first
        mMap.setOnMapClickListener(this::handleMapClick);

        // Load pinned locations
        loadPinnedLocations();

        // Check permissions and location services
        checkLocationAndPermissions();
    }

    private void handleMapClick(LatLng latLng) {
        if (isEditMode) {
            // In edit mode - update the location coordinates
            showEditLocationNameDialog(latLng);
        } else {
            // In normal mode - add new marker
            showAddMarkerDialog(latLng);
        }
    }

    private void checkLocationAndPermissions() {
        if (!areLocationServicesEnabled()) {
            showLocationServicesDialog();
            return;
        }

        if (hasLocationPermissions()) {
            enableMyLocationFeatures();
        } else {
            requestLocationPermissions();
        }
    }

    private boolean areLocationServicesEnabled() {
        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        boolean isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean isNetworkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        return isGpsEnabled || isNetworkEnabled;
    }

    private boolean hasFineLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasCoarseLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasLocationPermissions() {
        return hasFineLocationPermission() || hasCoarseLocationPermission();
    }

    private void requestLocationPermissions() {
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                LOCATION_PERMISSION_REQUEST_CODE);
    }

    private void enableMyLocationFeatures() {
        if (!hasLocationPermissions()) {
            return;
        }

        try {
            // Enable My Location layer
            mMap.setMyLocationEnabled(true);

            // Enable the My Location button
            mMap.getUiSettings().setMyLocationButtonEnabled(true);

            // Configure other UI settings
            mMap.getUiSettings().setZoomControlsEnabled(true);
            mMap.getUiSettings().setCompassEnabled(true);

            // Get and show current location
            getCurrentLocation();

        } catch (SecurityException e) {
            Log.e("MapsActivity", "SecurityException: " + e.getMessage());
            Toast.makeText(this, "Location permission error", Toast.LENGTH_SHORT).show();
        }
    }

    private void getCurrentLocation() {
        if (!hasLocationPermissions()) {
            Log.d("MapsActivity", "Permission not granted for location");
            return;
        }

        Log.d("MapsActivity", "Attempting to get current location...");

        // Try to get last known location first (fast but might be null)
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        Log.d("MapsActivity", "Location found: " + location.getLatitude() + ", " + location.getLongitude());
                        LatLng currentLocation = new LatLng(location.getLatitude(), location.getLongitude());
                        mMap.addMarker(new MarkerOptions().position(currentLocation).title("You are here"));
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 16));
                        Toast.makeText(this, "Location found!", Toast.LENGTH_SHORT).show();
                    } else {
                        Log.d("MapsActivity", "Last location is null, requesting new location");
                        Toast.makeText(this, "Getting your location...", Toast.LENGTH_SHORT).show();
                        requestNewLocation();
                    }
                })
                .addOnFailureListener(this, e -> {
                    Log.e("MapsActivity", "Failed to get location: " + e.getMessage());
                    Toast.makeText(this, "Failed to get location: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    requestNewLocation();
                });
    }

    private void requestNewLocation() {
        if (!hasFineLocationPermission()) {
            return;
        }

        LocationRequest locationRequest = LocationRequest.create();
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
        locationRequest.setInterval(10000);
        locationRequest.setFastestInterval(5000);
        locationRequest.setNumUpdates(1);

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    private void showLocationServicesDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Location Services Disabled");
        builder.setMessage("Please enable location services to see your current location. Go to settings and turn on location?");
        builder.setPositiveButton("Enable Location", (dialog, which) -> {
            Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
            startActivity(intent);
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> {
            Toast.makeText(this, "Location services are required to show your current location", Toast.LENGTH_LONG).show();
        });
        builder.setCancelable(false);
        builder.show();
    }

    // CRITICAL: Add onResume to re-check when user returns from settings
    @Override
    protected void onResume() {
        super.onResume();
        // Re-check location services when app resumes (after user enables them)
        if (mMap != null && hasLocationPermissions()) {
            checkLocationAndPermissions();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, now enable location features
                if (mMap != null) {
                    enableMyLocationFeatures();
                }
            } else {
                Toast.makeText(this, "Location permission denied - cannot show your location", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void showAddMarkerDialog(LatLng latLng) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Marker");
        builder.setMessage("Enter a name for this location");

        final EditText input = new EditText(this);
        input.setHint("Location name");
        input.setTextColor(ContextCompat.getColor(this, R.color.text_secondary_dark));
        input.setHintTextColor(ContextCompat.getColor(this, R.color.text_hint_dark));

        int padding = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16, getResources().getDisplayMetrics());
        input.setPadding(padding, padding, padding, padding);

        builder.setView(input);

        builder.setPositiveButton("ADD", (dialog, which) -> {
            String name = input.getText().toString().trim();
            if (!name.isEmpty()) {
                mMap.addMarker(new MarkerOptions().position(latLng).title(name));
                savePinnedLocation(name, latLng.latitude, latLng.longitude);
                Toast.makeText(this, "Marker added successfully", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Please enter a name", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("CANCEL", (dialog, which) -> dialog.cancel());

        AlertDialog dialog = builder.create();
        dialog.show();

        Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        Button negativeButton = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);

        if (positiveButton != null) {
            positiveButton.setTextColor(ContextCompat.getColor(this, R.color.button_success_light));
            positiveButton.setAllCaps(true);
        }

        if (negativeButton != null) {
            negativeButton.setTextColor(ContextCompat.getColor(this, R.color.red_500));
            negativeButton.setAllCaps(true);
        }

        input.requestFocus();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    }

    private void savePinnedLocation(String name, double latitude, double longitude) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String existingData = prefs.getString(KEY_LOCATIONS, "[]");

        try {
            JSONArray jsonArray = new JSONArray(existingData);
            JSONObject locationObj = new JSONObject();
            locationObj.put("name", name);
            locationObj.put("latitude", latitude);
            locationObj.put("longitude", longitude);
            jsonArray.put(locationObj);

            prefs.edit().putString(KEY_LOCATIONS, jsonArray.toString()).apply();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void loadPinnedLocations() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedData = prefs.getString(KEY_LOCATIONS, "[]");

        try {
            JSONArray jsonArray = new JSONArray(savedData);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                String name = obj.getString("name");
                double latitude = obj.getDouble("latitude");
                double longitude = obj.getDouble("longitude");
                LatLng latLng = new LatLng(latitude, longitude);
                mMap.addMarker(new MarkerOptions().position(latLng).title(name));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    public boolean deleteLocation(LocationObject deleteLocation) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String saveData = prefs.getString(KEY_LOCATIONS, "[]");

        try {
            JSONArray jsonArray = new JSONArray(saveData);
            JSONArray newJsonArray = new JSONArray();
            boolean found = false;

            for (int index = 0; index < jsonArray.length(); index++) {
                JSONObject location = jsonArray.getJSONObject(index);
                String locationName = location.getString("name");
                double latitude = location.getDouble("latitude");
                double longitude = location.getDouble("longitude");

                // Check if this is NOT the location to delete
                if (!(locationName.equals(deleteLocation.getLocation_Name()) &&
                        Math.abs(latitude - deleteLocation.getLatitude()) < 0.000001 &&
                        Math.abs(longitude - deleteLocation.getLongitude()) < 0.000001)) {

                    // Keep this location
                    newJsonArray.put(location);
                } else {
                    found = true;
                }
            }

            if (found) {
                // Save the updated array (without the deleted location)
                prefs.edit().putString(KEY_LOCATIONS, newJsonArray.toString()).apply();

                // Refresh the map
                refreshMapMarkers();

                Toast.makeText(this, "Location '" + deleteLocation.getLocation_Name() + "' deleted successfully", Toast.LENGTH_SHORT).show();
                return true;
            } else {
                Toast.makeText(this, "Location '" + deleteLocation.getLocation_Name() + "' not found!", Toast.LENGTH_SHORT).show();
                return false;
            }

        } catch (JSONException e) {
            e.printStackTrace();
            Toast.makeText(this, "Error deleting location: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    private void refreshMapMarkers() {
        mMap.clear();
        loadPinnedLocations();

        // Re-enable location features if permissions are granted
        if (hasLocationPermissions()) {
            enableMyLocationFeatures();
        }
    }

    public boolean editLocation(LocationObject currentLocation, String newName, double newLatitude, double newLongitude) {
        SharedPreferences Prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedData = Prefs.getString(KEY_LOCATIONS, "[]");

        try {
            JSONArray jsonArray = new JSONArray(savedData);

            for (int index = 0; index < jsonArray.length(); index++) {
                JSONObject location = jsonArray.getJSONObject(index);

                String locationName = location.getString("name");
                double latitude = location.getDouble("latitude");
                double longitude = location.getDouble("longitude");

                if (locationName.equals(currentLocation.getLocation_Name()) &&
                        Math.abs(latitude - currentLocation.getLatitude()) < 0.000001 &&
                        Math.abs(longitude - currentLocation.getLongitude()) < 0.000001) {

                    // Update the location data
                    location.put("name", newName);
                    location.put("latitude", newLatitude);
                    location.put("longitude", newLongitude);

                    // Save the updated array
                    Prefs.edit().putString(KEY_LOCATIONS, jsonArray.toString()).apply();

                    // Refresh the map
                    refreshMapMarkers();

                    Toast.makeText(this, "Location updated successfully", Toast.LENGTH_SHORT).show();
                    return true;
                }
            }

        } catch (JSONException e) {
            e.printStackTrace();
            Toast.makeText(this, "Error updating location: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
        return false;
    }

    // Start edit mode - user will click on map to select new location
    public void startEditLocationMode(LocationObject location) {
        isEditMode = true;
        locationToEdit = location;
        originalLocationName = location.getLocation_Name();

        // Save original state for undo
        originalLocationState = new LocationObject(
                location.getLocation_Name(),
                location.getLongitude(),
                location.getLatitude()
        );

        // Visual feedback
        Toast.makeText(this, "✏️ Editing: " + originalLocationName + " - Tap new location", Toast.LENGTH_LONG).show();

        // Optional: Move camera to current location for reference
        LatLng currentPos = new LatLng(location.getLatitude(), location.getLongitude());
        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentPos, 15f));
    }

    // Show dialog to confirm or change name when new location is selected
    private void showEditLocationNameDialog(LatLng newLatLng) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Update Location");
        builder.setMessage("Confirm or change the location name for the new position:");

        final EditText input = new EditText(this);
        input.setText(originalLocationName);
        input.setTextColor(ContextCompat.getColor(this, R.color.text_secondary_dark));
        input.setHintTextColor(ContextCompat.getColor(this, R.color.text_hint_dark));

        int padding = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16, getResources().getDisplayMetrics());
        input.setPadding(padding, padding, padding, padding);

        builder.setView(input);

        builder.setPositiveButton("UPDATE", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                // Update the location with new coordinates and possibly new name
                if (editLocation(locationToEdit, newName, newLatLng.latitude, newLatLng.longitude)) {
                    // Exit edit mode
                    exitEditMode();
                }
            } else {
                Toast.makeText(this, "Please enter a name", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("CANCEL", (dialog, which) -> {
            exitEditMode();
            dialog.cancel();
        });

        AlertDialog dialog = builder.create();
        dialog.show();

        Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        Button negativeButton = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);

        if (positiveButton != null) {
            positiveButton.setTextColor(ContextCompat.getColor(this, R.color.button_success_light));
            positiveButton.setAllCaps(true);
        }

        if (negativeButton != null) {
            negativeButton.setTextColor(ContextCompat.getColor(this, R.color.red_500));
            negativeButton.setAllCaps(true);
        }

        input.requestFocus();
        input.selectAll();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    }

    // Exit edit mode
    private void exitEditMode() {
        isEditMode = false;
        locationToEdit = null;
        originalLocationName = null;
        originalLocationState = null;
        Toast.makeText(this, "Edit mode completed", Toast.LENGTH_SHORT).show();
    }

    public ArrayList<LocationObject> getAllLocation() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedData = prefs.getString(KEY_LOCATIONS, "[]");
        ArrayList<LocationObject> LocationList = new ArrayList<>();
        try {
            JSONArray arrayData = new JSONArray(savedData);

            for (int i = 0; i < arrayData.length(); i++) {
                JSONObject dataObject = arrayData.getJSONObject(i);
                String Location_Name = dataObject.getString("name");
                double latitude = dataObject.getDouble("latitude");
                double longitude = dataObject.getDouble("longitude");

                LocationObject Locationdata = new LocationObject(Location_Name, longitude, latitude);
                LocationList.add(Locationdata);
            }
            return LocationList;
        } catch (JSONException e) {
            Toast.makeText(this, "Error on: " + e, Toast.LENGTH_LONG).show();
        }
        return LocationList;
    }

    public void showAllLocationDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_locations);
        dialog.setCancelable(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        }
        RecyclerView recyclerView = dialog.findViewById(R.id.recyclerView_locations);
        Button btnClose = dialog.findViewById(R.id.btn_close);

        ArrayList<LocationObject> locationList = getAllLocation();

        LocationAdapter adapter = new LocationAdapter(locationList, new LocationAdapter.OnLocationClickListener() {
            @Override
            public void onLocationClick(LocationObject location) {
                LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f));
                dialog.dismiss();
            }

            @Override
            public void onLocationDelete(LocationObject location) {
                // Show confirmation dialog before deleting
                new AlertDialog.Builder(MapsActivity.this)
                        .setTitle("Delete Location")
                        .setMessage("Are you sure you want to delete '" + location.getLocation_Name() + "'?")
                        .setPositiveButton("DELETE", (d, which) -> {
                            if (deleteLocation(location)) {
                                // Refresh the dialog to show updated list
                                dialog.dismiss();
                                showAllLocationDialog();
                            }
                        })
                        .setNegativeButton("CANCEL", null)
                        .show();
            }

            @Override
            public void onLocationEdit(LocationObject location) {
                // Start edit mode and close the dialog
                startEditLocationMode(location);
                dialog.dismiss();
            }
        }, this);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Clean up location updates
        if (locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }

        // Exit edit mode if active
        if (isEditMode) {
            exitEditMode();
        }
    }
}