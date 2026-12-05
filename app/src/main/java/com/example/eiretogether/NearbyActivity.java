package com.example.eiretogether;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class NearbyActivity extends AppCompatActivity
        implements LocationListener {

    private static final int LOCATION_PERMISSION = 100;

    private LocationManager locationManager;
    private Location currentLocation;

    private DatabaseReference eventsReference;
    private ValueEventListener eventsListener;

    private TextView txtNearbyStatus;
    private Spinner spinnerRadius;

    private boolean activityStarted = false;
    private boolean eventsLoaded = false;
    private boolean databaseError = false;
    private boolean permissionRequested = false;

    private int selectedRadius = 10;

    private final int[] radiusValues = {
            5, 10, 20, 50
    };

    private final ArrayList<NearbyEvent> allEvents =
            new ArrayList<>();

    private final ArrayList<NearbyEvent> nearbyEvents =
            new ArrayList<>();

    private ArrayAdapter<NearbyEvent> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_nearby);

        txtNearbyStatus =
                findViewById(R.id.txtNearbyStatus);

        spinnerRadius =
                findViewById(R.id.spinnerRadius);

        ListView listNearbyEvents =
                findViewById(R.id.listNearbyEvents);

        Button btnRefreshLocation =
                findViewById(R.id.btnRefreshLocation);

        Button btnBack =
                findViewById(R.id.btnBack);

        // retrieve the android location service
        locationManager = (LocationManager)
                getSystemService(LOCATION_SERVICE);

        // connect to firebase
        eventsReference = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference("events");

        // create the nearby events adapter
        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                nearbyEvents
        );

        listNearbyEvents.setAdapter(adapter);

        // configure the radius options
        setupRadiusSpinner();

        // open the selected event
        listNearbyEvents.setOnItemClickListener(
                (parent, view, position, id) -> {

                    NearbyEvent event =
                            nearbyEvents.get(position);

                    Intent intent = new Intent(
                            NearbyActivity.this,
                            EventDetailActivity.class
                    );

                    intent.putExtra(
                            MainActivity.EXTRA_EVENT_ID,
                            event.eventId
                    );

                    intent.putExtra("from_nearby", true);

                    startActivity(intent);
                }
        );

        // refresh the user's location
        btnRefreshLocation.setOnClickListener(v -> {

            currentLocation = null;

            nearbyEvents.clear();

            adapter.notifyDataSetChanged();

            requestLocation();
        });

        // return to the homepage
        btnBack.setOnClickListener(v -> finish());
    }

    private void setupRadiusSpinner() {

        String[] radiusOptions = {
                "Within 5 km",
                "Within 10 km",
                "Within 20 km",
                "Within 50 km"
        };

        ArrayAdapter<String> radiusAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        radiusOptions
                );

        radiusAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerRadius.setAdapter(radiusAdapter);

        // use 10 km as the default radius
        spinnerRadius.setSelection(1);

        spinnerRadius.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        selectedRadius =
                                radiusValues[position];

                        filterNearbyEvents();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );
    }

    @Override
    protected void onStart() {

        super.onStart();

        // check that the user is logged in
        if (FirebaseAuth.getInstance()
                .getCurrentUser() == null) {

            Intent intent = new Intent(
                    this,
                    LoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);

            finish();

            return;
        }

        activityStarted = true;

        // retrieve the events
        loadEvents();

        // request location permission if needed
        if (hasLocationPermission()
                || !permissionRequested) {

            requestLocation();

        } else {

            txtNearbyStatus.setText(
                    "Location permission is required"
            );
        }
    }

    private boolean hasLocationPermission() {

        return ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

                || ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocation() {

        // request runtime location permissions
        if (!hasLocationPermission()) {

            permissionRequested = true;

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION
            );

            return;
        }

        startLocationUpdates();
    }

    private void startLocationUpdates() {

        if (!activityStarted
                || !hasLocationPermission()) {

            return;
        }

        // remove any previous location requests
        locationManager.removeUpdates(this);

        txtNearbyStatus.setText(
                "Getting your location..."
        );

        boolean precisePermission =
                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean providerAvailable = false;

        try {

            // request gps location updates
            if (precisePermission
                    && locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER)) {

                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        5000,
                        10,
                        this
                );

                providerAvailable = true;
            }

            // request network location updates
            if (locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER)) {

                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        5000,
                        10,
                        this
                );

                providerAvailable = true;
            }

            // check that a location provider is available
            if (!providerAvailable) {

                txtNearbyStatus.setText(
                        "Turn on device location and press Refresh Location"
                );
            }

        } catch (SecurityException e) {

            txtNearbyStatus.setText(
                    "Location permission is required"
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == LOCATION_PERMISSION) {

            if (hasLocationPermission()) {

                startLocationUpdates();

            } else {

                txtNearbyStatus.setText(
                        "Location denied. Allow location in app settings"
                );
            }
        }
    }

    @Override
    public void onLocationChanged(
            @NonNull Location location) {

        if (!activityStarted) {

            return;
        }

        // store the user's current location
        currentLocation = location;

        // update the nearby events
        filterNearbyEvents();
    }

    @Override
    public void onProviderEnabled(
            @NonNull String provider) {

        if (activityStarted) {

            startLocationUpdates();
        }
    }

    @Override
    public void onProviderDisabled(
            @NonNull String provider) {

        currentLocation = null;

        nearbyEvents.clear();

        adapter.notifyDataSetChanged();

        txtNearbyStatus.setText(
                "Location changed. Waiting for a location update..."
        );
    }

    @Override
    public void onStatusChanged(
            String provider,
            int status,
            Bundle extras) {
    }

    private void loadEvents() {

        if (eventsListener != null) {

            return;
        }

        eventsLoaded = false;
        databaseError = false;

        // listen for changes in firebase
        eventsListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (!activityStarted) {

                    return;
                }

                allEvents.clear();

                // retrieve each event
                for (DataSnapshot eventSnapshot :
                        snapshot.getChildren()) {

                    String eventId =
                            eventSnapshot.getKey();

                    String title = eventSnapshot
                            .child("title")
                            .getValue(String.class);

                    // retrieve the listing type
                    String type = eventSnapshot
                            .child("type")
                            .getValue(String.class);

                    String listingType = "service".equals(type)
                            ? "Service" : "Event";

                    String venue = eventSnapshot
                            .child("location")
                            .child("venue_name")
                            .getValue(String.class);

                    DataSnapshot coordinates =
                            eventSnapshot
                                    .child("location")
                                    .child("coordinates");

                    Object latValue =
                            coordinates.child("lat").getValue();

                    Object lngValue =
                            coordinates.child("lng").getValue();

                    // skip events with missing coordinates
                    if (!(latValue instanceof Number)
                            || !(lngValue instanceof Number)
                            || eventId == null
                            || title == null) {

                        continue;
                    }

                    double latitude =
                            ((Number) latValue).doubleValue();

                    double longitude =
                            ((Number) lngValue).doubleValue();

                    // validate the coordinates
                    if (Double.isNaN(latitude)
                            || Double.isNaN(longitude)
                            || latitude < -90
                            || latitude > 90
                            || longitude < -180
                            || longitude > 180) {

                        continue;
                    }

                    NearbyEvent event = new NearbyEvent(
                            eventId,
                            listingType + ": " + title,
                            venue,
                            latitude,
                            longitude
                    );

                    allEvents.add(event);
                }

                eventsLoaded = true;
                databaseError = false;

                filterNearbyEvents();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!activityStarted) {

                    return;
                }

                databaseError = true;

                nearbyEvents.clear();

                adapter.notifyDataSetChanged();

                txtNearbyStatus.setText(
                        "Unable to load events and services"
                );
            }
        };

        eventsReference.addValueEventListener(
                eventsListener
        );
    }

    private void filterNearbyEvents() {

        // wait until the location and events are available
        if (currentLocation == null
                || !eventsLoaded
                || databaseError) {

            return;
        }

        nearbyEvents.clear();

        // retrieve the user's coordinates
        double userLatitude =
                currentLocation.getLatitude();

        double userLongitude =
                currentLocation.getLongitude();

        for (NearbyEvent event : allEvents) {

            float[] results = new float[1];

            // calculate the distance in metres
            Location.distanceBetween(
                    userLatitude,
                    userLongitude,
                    event.latitude,
                    event.longitude,
                    results
            );

            // convert metres to kilometres
            event.distanceKm = results[0] / 1000.0;

            // include events within the selected radius
            if (event.distanceKm <= selectedRadius) {

                nearbyEvents.add(event);
            }
        }

        // sort events from nearest to furthest
        Collections.sort(
                nearbyEvents,
                (first, second) -> Double.compare(
                        first.distanceKm,
                        second.distanceKm
                )
        );

        adapter.notifyDataSetChanged();

        // display the number of nearby listings
        if (nearbyEvents.isEmpty()) {

            txtNearbyStatus.setText(
                    "No events or services within "
                            + selectedRadius + " km"
            );

        } else {

            txtNearbyStatus.setText(
                    nearbyEvents.size()
                            + " listing(s) within "
                            + selectedRadius + " km"
            );
        }
    }

    @Override
    protected void onStop() {

        super.onStop();

        activityStarted = false;

        // stop location updates
        if (locationManager != null) {

            locationManager.removeUpdates(this);
        }

        // remove the firebase listener
        if (eventsListener != null) {

            eventsReference.removeEventListener(
                    eventsListener
            );

            eventsListener = null;
        }

        currentLocation = null;

        nearbyEvents.clear();

        adapter.notifyDataSetChanged();
    }

    // store the information needed for nearby events
    private static class NearbyEvent {

        String eventId;
        String title;
        String venue;

        double latitude;
        double longitude;
        double distanceKm;

        NearbyEvent(
                String eventId,
                String title,
                String venue,
                double latitude,
                double longitude) {

            this.eventId = eventId;
            this.title = title;
            this.venue = venue;
            this.latitude = latitude;
            this.longitude = longitude;
        }

        // display the event information in the list
        @NonNull
        @Override
        public String toString() {

            return title
                    + "\n"
                    + (venue == null ? "" : venue + "\n")
                    + String.format(
                    Locale.UK,
                    "%.1f km away",
                    distanceKm
            );
        }
    }
}