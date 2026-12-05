package com.example.eiretogether;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity
        implements EventListFragment.OnEventSelectedListener {

    public static final String EXTRA_EVENT_ID = "event_id";

    private static final String STATE_SELECTED = "selected_event";

    private FirebaseAuth mAuth;

    private Button btnLogout;
    private Button btnSubscriptions;

    private EditText editSearch;
    private Spinner categorySpinner;

    private String selectedEventId;

    // categories used in the firebase dataset
    private static final String[] CATEGORIES = {
            "All Categories",
            "Education & Skills",
            "Environment & Volunteering",
            "Health & Wellbeing",
            "Sustainability & Makers",
            "Arts & Culture",
            "Family & Youth",
            "Advice & Support",
            "Social & Integration"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // initialise firebase authentication
        mAuth = FirebaseAuth.getInstance();

        if (mAuth.getCurrentUser() == null) {

            openLoginActivity();

            return;
        }

        btnLogout = findViewById(R.id.btnLogout);

        btnSubscriptions = findViewById(R.id.btnSubscriptions);
        Button btnCalendar = findViewById(R.id.btnCalendar);
        Button btnMap = findViewById(R.id.btnMap);
        Button btnNearby = findViewById(R.id.btnNearby);
        // restore the selected event after rotation
        if (savedInstanceState != null) {

            selectedEventId = savedInstanceState
                    .getString(STATE_SELECTED);
        }

        // retrieve an event sent from the details activity
        String requestedEvent = getIntent()
                .getStringExtra(EXTRA_EVENT_ID);

        if (requestedEvent != null) {

            selectedEventId = requestedEvent;

            getIntent().removeExtra(EXTRA_EVENT_ID);
        }

        FragmentManager manager = getSupportFragmentManager();

        // display the event list fragment
        if (manager.findFragmentById(R.id.listContainer) == null) {

            manager.beginTransaction()
                    .replace(
                            R.id.listContainer,
                            new EventListFragment()
                    )
                    .commitNow();
        }

        // set up search and category filtering
        setupFilters();

        // check the current screen orientation
        if (isLandscape()) {

            if (manager.findFragmentById(R.id.detailContainer)
                    == null || requestedEvent != null) {

                showLandscapeDetails(selectedEventId);
            }

        } else {

            // remove the previous landscape details fragment
            Fragment oldDetails = manager.findFragmentById(
                    R.id.detailContainer
            );

            if (oldDetails != null) {

                manager.beginTransaction()
                        .remove(oldDetails)
                        .commitNow();
            }

            // open the selected event after rotating to portrait
            if (selectedEventId != null) {

                String eventId = selectedEventId;

                selectedEventId = null;

                openPortraitDetails(eventId);
            }
        }

        // open the user's subscriptions
        btnSubscriptions.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    MySubscriptionsActivity.class
            );

            startActivity(intent);
        });

        // open the event calendar
        btnCalendar.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    CalendarActivity.class
            );

            startActivity(intent);
        });

        // open the community event map
        btnMap.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    MapActivity.class
            );

            startActivity(intent);
        });

        // open the nearby events screen
        btnNearby.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    NearbyActivity.class
            );

            startActivity(intent);
        });

        // log the user out
        btnLogout.setOnClickListener(v -> {

            mAuth.signOut();

            Toast.makeText(
                    this,
                    "Logged out successfully",
                    Toast.LENGTH_SHORT
            ).show();

            openLoginActivity();
        });
    }

    // set up the search bar and category spinner
    private void setupFilters() {

        editSearch = findViewById(R.id.editSearch);

        categorySpinner = findViewById(R.id.categorySpinner);

        // populate the category spinner
        ArrayAdapter<String> categoryAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        CATEGORIES
                );

        categoryAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        categorySpinner.setAdapter(categoryAdapter);

        // detect changes in the search bar
        editSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {

                updateEventFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // detect changes in the selected category
        categorySpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        updateEventFilters();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                });

        updateEventFilters();
    }

    // send the selected filters to the event list fragment
    private void updateEventFilters() {

        if (editSearch == null || categorySpinner == null) {
            return;
        }

        String query = editSearch.getText().toString();

        Object selectedItem = categorySpinner.getSelectedItem();

        String category = selectedItem == null
                ? "All Categories" : selectedItem.toString();

        Fragment fragment = getSupportFragmentManager()
                .findFragmentById(R.id.listContainer);

        if (fragment instanceof EventListFragment) {

            EventListFragment eventListFragment =
                    (EventListFragment) fragment;

            eventListFragment.filterEvents(query, category);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();

        // check that the user is still logged in
        if (!isFinishing() && mAuth.getCurrentUser() == null) {

            openLoginActivity();
        }
    }

    @Override
    public void onEventSelected(Event event) {

        // check that the event has a valid id
        if (event.event_id == null || event.event_id.isEmpty()) {
            return;
        }

        // choose how to display the selected event
        if (isLandscape()) {

            showLandscapeDetails(event.event_id);

        } else {

            openPortraitDetails(event.event_id);
        }
    }

    private void openPortraitDetails(String eventId) {

        // open a separate activity in portrait
        Intent intent = new Intent(
                MainActivity.this,
                EventDetailActivity.class
        );

        intent.putExtra(EXTRA_EVENT_ID, eventId);

        startActivity(intent);
    }

    private void showLandscapeDetails(String eventId) {

        selectedEventId = eventId;

        // replace the right-hand fragment in landscape
        getSupportFragmentManager()
                .beginTransaction()
                .replace(
                        R.id.detailContainer,
                        EventDetailFragment.newInstance(eventId)
                )
                .commit();
    }

    private boolean isLandscape() {

        // compare the current orientation with landscape
        return getResources()
                .getConfiguration()
                .orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        setIntent(intent);

        // retrieve the event after rotating the details activity
        String eventId = intent.getStringExtra(EXTRA_EVENT_ID);

        if (eventId != null) {

            intent.removeExtra(EXTRA_EVENT_ID);

            if (isLandscape()) {

                showLandscapeDetails(eventId);

            } else {

                selectedEventId = null;

                openPortraitDetails(eventId);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState) {

        // save the selected event before rotation
        outState.putString(
                STATE_SELECTED,
                selectedEventId
        );

        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onRestoreInstanceState(
            @NonNull Bundle savedInstanceState) {

        super.onRestoreInstanceState(savedInstanceState);

        // apply the restored search and category filters
        updateEventFilters();
    }

    private void openLoginActivity() {

        // return to the login screen
        Intent intent = new Intent(
                MainActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }
}
