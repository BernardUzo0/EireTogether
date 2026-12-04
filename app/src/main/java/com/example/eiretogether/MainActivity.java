package com.example.eiretogether;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private FirebaseAuth mAuth;
    private Button btnLogout;

    private DatabaseReference eventsReference;
    private ValueEventListener eventsListener;

    private ArrayList<Event> eventList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // initialise firebase authentication
        mAuth = FirebaseAuth.getInstance();

        // connect to the events node
        eventsReference = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference("events");

        btnLogout = findViewById(R.id.btnLogout);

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

        // check that the user is logged in
        if (mAuth.getCurrentUser() == null) {
            openLoginActivity();
        } else {
            loadEvents();
        }
    }

    private void loadEvents() {

        // listen for changes in the events node
        eventsListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                // clear the previous events
                eventList.clear();

                // retrieve each event
                for (DataSnapshot eventSnapshot :
                        snapshot.getChildren()) {

                    Event event =
                            eventSnapshot.getValue(Event.class);

                    if (event != null) {

                        event.event_id = eventSnapshot.getKey();

                        eventList.add(event);

                        Log.d(TAG, "Event: " + event.title);
                    }
                }

                // display the number of loaded events
                Log.d(TAG,
                        "Total events loaded: " + eventList.size());
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                Log.e(TAG,
                        "Database error: " + error.getMessage());

                Toast.makeText(
                        MainActivity.this,
                        "Unable to load events",
                        Toast.LENGTH_SHORT
                ).show();
            }
        };

        eventsReference.addValueEventListener(eventsListener);
    }

    @Override
    protected void onStop() {
        super.onStop();

        // remove the database listener
        if (eventsListener != null) {

            eventsReference.removeEventListener(eventsListener);

            eventsListener = null;
        }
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
