package com.example.eiretogether;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.Button;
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

    private String selectedEventId;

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
