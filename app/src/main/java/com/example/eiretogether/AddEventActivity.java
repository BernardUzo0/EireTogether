package com.example.eiretogether;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class AddEventActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private DatabaseReference database;

    private Spinner spinnerCategory;
    private Spinner spinnerRecurrence;

    private Button btnSaveEvent;

    private boolean isAdmin = false;
    private boolean saving = false;

    private static final String[] CATEGORIES = {
            "Education & Skills",
            "Environment & Volunteering",
            "Health & Wellbeing",
            "Sustainability & Makers",
            "Arts & Culture",
            "Family & Youth",
            "Advice & Support",
            "Social & Integration"
    };

    private static final String[] RECURRENCE = {
            "none",
            "daily",
            "weekly",
            "monthly"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_event);

        // initialise firebase
        mAuth = FirebaseAuth.getInstance();

        database = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference();

        spinnerCategory = findViewById(R.id.spinnerCategory);

        spinnerRecurrence = findViewById(R.id.spinnerRecurrence);

        btnSaveEvent = findViewById(R.id.btnSaveEvent);

        Button btnCancel = findViewById(R.id.btnCancel);

        // populate the dropdown menus
        setupSpinners();

        // publish the event
        btnSaveEvent.setOnClickListener(v -> saveEvent());

        // return to the administrator screen
        btnCancel.setOnClickListener(v -> finish());
    }

    @Override
    protected void onStart() {
        super.onStart();

        checkAdmin();
    }

    private void setupSpinners() {

        // populate event categories
        ArrayAdapter<String> categoryAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        CATEGORIES
                );

        categoryAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerCategory.setAdapter(categoryAdapter);

        // populate recurrence options
        ArrayAdapter<String> recurrenceAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        RECURRENCE
                );

        recurrenceAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerRecurrence.setAdapter(recurrenceAdapter);

        // set up the listing type spinner
        Spinner spinnerType = findViewById(R.id.spinnerType);

        String[] listingTypes = {"Event", "Service"};

        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                listingTypes
        );

        typeAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerType.setAdapter(typeAdapter);
    }

    private void checkAdmin() {

        FirebaseUser user = mAuth.getCurrentUser();

        isAdmin = false;

        btnSaveEvent.setEnabled(false);

        // check that the user is logged in
        if (user == null) {

            showMessage("Please log in");

            finish();

            return;
        }

        // retrieve the user's role
        database.child("users")
                .child(user.getUid())
                .child("role")
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                String role =
                                        snapshot.getValue(String.class);

                                isAdmin = "admin".equals(role);

                                if (isAdmin) {

                                    btnSaveEvent.setEnabled(!saving);

                                } else {

                                    showMessage("Access denied");

                                    finish();
                                }
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                showMessage(
                                        "Unable to verify administrator"
                                );

                                finish();
                            }
                        });
    }

    // retrieve text from an edittext
    private String getInputText(int id) {

        EditText editText = findViewById(id);

        return editText.getText().toString().trim();
    }

    // retrieve the value of a checkbox
    private boolean isChecked(int id) {

        CheckBox checkBox = findViewById(id);

        return checkBox.isChecked();
    }

    private void saveEvent() {

        // only allow administrators to publish
        if (!isAdmin || saving
                || mAuth.getCurrentUser() == null) {

            return;
        }

        String title = getInputText(R.id.editTitle);

        String description = getInputText(R.id.editDescription);

        String start = getInputText(R.id.editStart);

        String end = getInputText(R.id.editEnd);

        String venue = getInputText(R.id.editVenue);

        String address = getInputText(R.id.editAddress);

        String eircode = getInputText(R.id.editEircode);

        String area = getInputText(R.id.editArea);

        String partnerId = getInputText(R.id.editPartnerId);

        String organisation = getInputText(R.id.editOrganisation);

        String email = getInputText(R.id.editEmail);

        // validate required fields
        if (title.isEmpty()
                || description.isEmpty()
                || start.isEmpty()
                || end.isEmpty()
                || venue.isEmpty()
                || address.isEmpty()
                || area.isEmpty()
                || partnerId.isEmpty()
                || organisation.isEmpty()
                || email.isEmpty()) {

            showMessage("Please complete all required fields");

            return;
        }

        // validate the email address
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            showMessage("Enter a valid email address");

            return;
        }

        int capacity;

        double latitude;
        double longitude;

        // validate numeric values
        try {

            capacity = Integer.parseInt(
                    getInputText(R.id.editCapacity)
            );

            latitude = Double.parseDouble(
                    getInputText(R.id.editLatitude)
            );

            longitude = Double.parseDouble(
                    getInputText(R.id.editLongitude)
            );

        } catch (NumberFormatException e) {

            showMessage("Enter valid capacity and coordinates");

            return;
        }

        if (capacity <= 0) {

            showMessage("Capacity must be greater than zero");

            return;
        }

        if (Double.isNaN(latitude)
                || Double.isNaN(longitude)
                || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {

            showMessage("Invalid location coordinates");

            return;
        }

        Instant startDate;
        Instant endDate;

        // convert irish local time into firebase timestamps
        try {

            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern(
                            "uuuu-MM-dd HH:mm",
                            Locale.UK
                    ).withResolverStyle(ResolverStyle.STRICT);

            ZoneId zone = ZoneId.of("Europe/Dublin");

            LocalDateTime localStart =
                    LocalDateTime.parse(start, formatter);

            LocalDateTime localEnd =
                    LocalDateTime.parse(end, formatter);

            if (zone.getRules().getValidOffsets(localStart).size() != 1
                    || zone.getRules().getValidOffsets(localEnd).size() != 1) {

                showMessage("Choose an unambiguous local time");

                return;
            }

            startDate = localStart.atZone(zone).toInstant();

            endDate = localEnd.atZone(zone).toInstant();

        } catch (Exception e) {

            showMessage("Use date format YYYY-MM-DD HH:MM");

            return;
        }

        // check that the event ends after it starts
        if (!endDate.isAfter(startDate)) {

            showMessage("End time must be after start time");

            return;
        }

        // generate a unique firebase event id
        DatabaseReference eventReference =
                database.child("events").push();

        String eventId = eventReference.getKey();

        if (eventId == null) {

            showMessage("Unable to generate event ID");

            return;
        }

        // store the event coordinates
        HashMap<String, Object> coordinates = new HashMap<>();

        coordinates.put("lat", latitude);
        coordinates.put("lng", longitude);

        // store the event location
        HashMap<String, Object> location = new HashMap<>();

        location.put("venue_name", venue);
        location.put("address", address);
        location.put("eircode", eircode);
        location.put("area", area);
        location.put("coordinates", coordinates);

        // store the event date and time
        HashMap<String, Object> datetime = new HashMap<>();

        datetime.put("start", startDate.toString());

        datetime.put("end", endDate.toString());

        datetime.put(
                "recurrence",
                spinnerRecurrence.getSelectedItem().toString()
        );

        // store the organisation information
        HashMap<String, Object> partner = new HashMap<>();

        partner.put("partner_id", partnerId);

        partner.put("name", organisation);

        partner.put("contact_email", email);

        // store selected accessibility options
        ArrayList<String> accessibility = new ArrayList<>();

        if (isChecked(R.id.checkWheelchair)) {

            accessibility.add("Wheelchair Accessible");
        }

        if (isChecked(R.id.checkRestrooms)) {

            accessibility.add("Accessible Restrooms");
        }

        if (isChecked(R.id.checkParking)) {

            accessibility.add("Bike Parking");
        }

        // create the complete event
        HashMap<String, Object> event = new HashMap<>();

        event.put("event_id", eventId);

        event.put("title", title);

        event.put("description", description);

        event.put(
                "category",
                spinnerCategory.getSelectedItem().toString()
        );

        event.put("datetime", datetime);

        event.put("location", location);

        event.put("partner_organization", partner);

        event.put("capacity", capacity);

        event.put("is_free", isChecked(R.id.checkFree));

        event.put("accessibility", accessibility);

        // prevent duplicate submissions
        saving = true;

        btnSaveEvent.setEnabled(false);

        btnSaveEvent.setText("Publishing...");

        // store whether the listing is an event or service
        Spinner spinnerType = findViewById(R.id.spinnerType);

        String listingType = spinnerType.getSelectedItem()
                .toString();

        event.put("type",
                listingType.equals("Service") ? "service" : "event");

        // save the event to firebase
        eventReference.setValue(event)
                .addOnSuccessListener(unused -> {

                    saving = false;

                    showMessage("Event published successfully");

                    finish();

                })
                .addOnFailureListener(error -> {

                    saving = false;

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnSaveEvent.setEnabled(isAdmin);

                    btnSaveEvent.setText("Publish Event");

                    showMessage(
                            "Unable to publish: " + error.getMessage()
                    );
                });
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
