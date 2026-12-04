package com.example.eiretogether;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashSet;

public class MySubscriptionsActivity extends AppCompatActivity {

    private TextView txtSubscriptionStatus;
    private EventAdapter adapter;

    private DatabaseReference subscriptionsReference;
    private DatabaseReference eventsReference;

    private ValueEventListener subscriptionsListener;
    private ValueEventListener eventsListener;

    private final HashSet<String> subscribedIds = new HashSet<>();

    private final ArrayList<Event> allEvents = new ArrayList<>();

    private boolean subscriptionsLoaded = false;
    private boolean eventsLoaded = false;
    private boolean loadingFailed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_subscriptions);

        txtSubscriptionStatus =
                findViewById(R.id.txtSubscriptionStatus);

        RecyclerView recyclerView =
                findViewById(R.id.subscriptionsRecyclerView);

        Button btnBack = findViewById(R.id.btnBack);

        // display subscriptions vertically
        recyclerView.setLayoutManager(
                new LinearLayoutManager(this)
        );

        // reuse the existing event adapter
        adapter = new EventAdapter(event -> {

            Intent intent = new Intent(
                    this,
                    EventDetailActivity.class
            );

            intent.putExtra(
                    MainActivity.EXTRA_EVENT_ID,
                    event.event_id
            );

            intent.putExtra(
                    "from_subscriptions",
                    true
            );

            startActivity(intent);
        });

        recyclerView.setAdapter(adapter);

        // return to the homepage
        btnBack.setOnClickListener(v -> finish());
    }

    @Override
    protected void onStart() {
        super.onStart();

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        // check that the user is logged in
        if (user == null) {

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

        // connect to firebase
        DatabaseReference databaseReference =
                FirebaseDatabase.getInstance(
                        getString(R.string.database_url)
                ).getReference();

        subscriptionsReference = databaseReference
                .child("subscriptions")
                .child(user.getUid());

        eventsReference =
                databaseReference.child("events");

        subscriptionsLoaded = false;
        eventsLoaded = false;
        loadingFailed = false;

        subscribedIds.clear();
        allEvents.clear();

        adapter.updateEvents(new ArrayList<>());

        txtSubscriptionStatus.setText(
                "Loading subscriptions..."
        );

        txtSubscriptionStatus.setVisibility(View.VISIBLE);

        loadSubscriptions();

        loadEvents();
    }

    private void loadSubscriptions() {

        // retrieve the user's subscribed event ids
        subscriptionsListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                subscribedIds.clear();

                for (DataSnapshot subscription :
                        snapshot.getChildren()) {

                    if (Boolean.TRUE.equals(
                            subscription.getValue(Boolean.class))) {

                        subscribedIds.add(subscription.getKey());
                    }
                }

                subscriptionsLoaded = true;

                displaySubscriptions();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                showLoadingError();
            }
        };

        subscriptionsReference.addValueEventListener(
                subscriptionsListener
        );
    }

    private void loadEvents() {

        // retrieve the event information
        eventsListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                allEvents.clear();

                for (DataSnapshot eventSnapshot :
                        snapshot.getChildren()) {

                    Event event =
                            eventSnapshot.getValue(Event.class);

                    if (event != null) {

                        event.event_id = eventSnapshot.getKey();

                        allEvents.add(event);
                    }
                }

                eventsLoaded = true;

                displaySubscriptions();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                showLoadingError();
            }
        };

        eventsReference.addValueEventListener(eventsListener);
    }

    private void displaySubscriptions() {

        // wait until both firebase listeners have loaded
        if (!subscriptionsLoaded
                || !eventsLoaded
                || loadingFailed) {

            return;
        }

        ArrayList<Event> subscribedEvents = new ArrayList<>();

        // match event ids with the user's subscriptions
        for (Event event : allEvents) {

            if (subscribedIds.contains(event.event_id)) {

                subscribedEvents.add(event);
            }
        }

        // update the recycler view
        adapter.updateEvents(subscribedEvents);

        if (subscribedEvents.isEmpty()) {

            txtSubscriptionStatus.setText(
                    "You have no subscribed events"
            );

            txtSubscriptionStatus.setVisibility(View.VISIBLE);

        } else {

            txtSubscriptionStatus.setVisibility(View.GONE);
        }
    }

    private void showLoadingError() {

        loadingFailed = true;

        adapter.updateEvents(new ArrayList<>());

        txtSubscriptionStatus.setText(
                "Unable to load subscriptions"
        );

        txtSubscriptionStatus.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onStop() {
        super.onStop();

        // remove the firebase listeners
        if (subscriptionsReference != null
                && subscriptionsListener != null) {

            subscriptionsReference.removeEventListener(
                    subscriptionsListener
            );

            subscriptionsListener = null;
        }

        if (eventsReference != null
                && eventsListener != null) {

            eventsReference.removeEventListener(
                    eventsListener
            );

            eventsListener = null;
        }
    }
}
