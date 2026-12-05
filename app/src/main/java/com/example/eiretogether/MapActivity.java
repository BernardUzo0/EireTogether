package com.example.eiretogether;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import org.maplibre.android.MapLibre;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.OnMapReadyCallback;
import org.maplibre.android.maps.SupportMapFragment;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;

public class MapActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private MapLibreMap map;

    private DatabaseReference eventsReference;
    private ValueEventListener eventsListener;

    private TextView txtMapStatus;

    private boolean activityStarted = false;
    private boolean styleLoaded = false;

    // store the firebase id for each marker
    private final HashMap<Long, String> markerEventIds =
            new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // initialise maplibre
        MapLibre.getInstance(this);

        setContentView(R.layout.activity_map);

        txtMapStatus = findViewById(R.id.txtMapStatus);

        Button btnBack = findViewById(R.id.btnBack);

        // connect to firebase
        eventsReference = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference("events");

        // retrieve the map fragment
        SupportMapFragment mapFragment =
                (SupportMapFragment)
                        getSupportFragmentManager()
                                .findFragmentById(R.id.mapFragment);

        // wait for the map to load
        if (mapFragment != null) {

            mapFragment.getMapAsync(this);
        }

        // return to the homepage
        btnBack.setOnClickListener(v -> finish());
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

        // reload events when returning to the map
        if (map != null && styleLoaded) {

            loadEvents();
        }
    }

    @Override
    public void onMapReady(@NonNull MapLibreMap mapLibreMap) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        map = mapLibreMap;

        // load the openstreetmap style
        map.setStyle(
                "https://tiles.openfreemap.org/styles/liberty",
                style -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    styleLoaded = true;

                    // centre the map on dublin
                    LatLng dublin = new LatLng(
                            53.3498,
                            -6.2603
                    );

                    map.moveCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                    dublin,
                                    11
                            )
                    );

                    // enable map controls
                    map.getUiSettings()
                            .setCompassEnabled(true);

                    map.getUiSettings()
                            .setZoomGesturesEnabled(true);

                    map.getUiSettings()
                            .setAttributionEnabled(true);

                    // retrieve events from firebase
                    if (activityStarted) {

                        loadEvents();
                    }
                }
        );

        // open event details when the information window is selected
        map.setOnInfoWindowClickListener(marker -> {

            String eventId =
                    markerEventIds.get(marker.getId());

            if (eventId != null) {

                Intent intent = new Intent(
                        MapActivity.this,
                        EventDetailActivity.class
                );

                intent.putExtra(
                        MainActivity.EXTRA_EVENT_ID,
                        eventId
                );

                intent.putExtra("from_map", true);

                startActivity(intent);

                return true;
            }

            return false;
        });
    }

    private void loadEvents() {

        if (eventsListener != null
                || map == null
                || !styleLoaded) {

            return;
        }

        txtMapStatus.setText("Loading events...");

        // listen for changes in firebase
        eventsListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (map == null || !activityStarted) {

                    return;
                }

                // remove previous markers
                map.clear();

                markerEventIds.clear();

                int eventCount = 0;

                // retrieve each event
                for (DataSnapshot eventSnapshot :
                        snapshot.getChildren()) {

                    String eventId = eventSnapshot.getKey();

                    String title = eventSnapshot
                            .child("title")
                            .getValue(String.class);

                    // retrieve the listing type
                    String type = eventSnapshot
                            .child("type")
                            .getValue(String.class);

                    String listingType = "service".equals(type)
                            ? "Service" : "Event";

                    String category = eventSnapshot
                            .child("category")
                            .getValue(String.class);

                    String venue = eventSnapshot
                            .child("location")
                            .child("venue_name")
                            .getValue(String.class);

                    // retrieve the event coordinates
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

                    // create the event location
                    LatLng eventLocation =
                            new LatLng(latitude, longitude);

                    String information = "";

                    if (category != null) {

                        information = category;
                    }

                    if (venue != null) {

                        information += " - " + venue;
                    }

                    // add a marker for the event or service
                    Marker marker = map.addMarker(
                            new MarkerOptions()
                                    .position(eventLocation)
                                    .title(listingType + ": " + title)
                                    .snippet(information)
                    );

                    // associate the marker with its firebase id
                    markerEventIds.put(
                            marker.getId(),
                            eventId
                    );

                    eventCount++;
                }

                // display the number of listings
                if (eventCount == 0) {

                    txtMapStatus.setText(
                            "No events or services with locations found"
                    );

                } else if (eventCount == 1) {

                    txtMapStatus.setText(
                            "1 listing on the map"
                    );

                } else {

                    txtMapStatus.setText(
                            eventCount + " listings on the map"
                    );
                }
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (!activityStarted) {
                    return;
                }

                if (map != null) {

                    map.clear();
                }

                markerEventIds.clear();

                txtMapStatus.setText(
                        "Unable to load events"
                );
            }
        };

        eventsReference.addValueEventListener(eventsListener);
    }

    @Override
    protected void onStop() {
        super.onStop();

        activityStarted = false;

        // remove the firebase listener
        if (eventsReference != null
                && eventsListener != null) {

            eventsReference.removeEventListener(eventsListener);

            eventsListener = null;
        }
    }
}
