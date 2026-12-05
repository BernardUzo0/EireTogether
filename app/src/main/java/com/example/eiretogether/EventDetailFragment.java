package com.example.eiretogether;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class EventDetailFragment extends Fragment {

    private static final String ARG_EVENT_ID = "event_id";

    private TextView txtTitle;
    private TextView txtInformation;

    private Button btnSubscribe;

    private DatabaseReference eventReference;
    private ValueEventListener eventListener;

    private DatabaseReference subscriptionReference;
    private ValueEventListener subscriptionListener;

    private boolean subscribed = false;
    private boolean subscriptionLoaded = false;
    private boolean eventAvailable = false;
    private boolean saving = false;

    public EventDetailFragment() {
        // required empty constructor
    }

    // pass the selected event id to the fragment
    public static EventDetailFragment newInstance(String eventId) {

        EventDetailFragment fragment = new EventDetailFragment();

        Bundle arguments = new Bundle();

        arguments.putString(ARG_EVENT_ID, eventId);

        fragment.setArguments(arguments);

        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        // load the event details layout
        View view = inflater.inflate(
                R.layout.fragment_event_detail,
                container,
                false
        );

        txtTitle = view.findViewById(R.id.txtDetailTitle);

        txtInformation =
                view.findViewById(R.id.txtDetailInformation);

        btnSubscribe = view.findViewById(R.id.btnSubscribe);
        Button btnReminder = view.findViewById(R.id.btnReminder);
        Button btnFeedbackSurvey =
                view.findViewById(R.id.btnFeedbackSurvey);

        // subscribe or unsubscribe when clicked
        btnSubscribe.setOnClickListener(v -> toggleSubscription());

        // display the event reminder options
        btnReminder.setOnClickListener(v -> {

            String eventId = requireArguments()
                    .getString(ARG_EVENT_ID);

            EventReminder.showOptions(
                    requireActivity(),
                    eventId
            );
        });

        // open the event feedback survey
        btnFeedbackSurvey.setOnClickListener(v -> {

            String eventId = requireArguments()
                    .getString(ARG_EVENT_ID);

            Intent intent = new Intent(
                    requireActivity(),
                    SurveyActivity.class
            );

            intent.putExtra(
                    MainActivity.EXTRA_EVENT_ID,
                    eventId
            );

            startActivity(intent);
        });

        return view;
    }

    @Override
    public void onStart() {
        super.onStart();

        // retrieve the selected event id
        String eventId = requireArguments()
                .getString(ARG_EVENT_ID);

        eventAvailable = false;
        subscriptionLoaded = false;

        updateSubscriptionButton();

        if (eventId == null || eventId.isEmpty()) {

            txtInformation.setText(
                    "Select an event to view its details"
            );

            return;
        }

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            return;
        }

        // retrieve the event and subscription status
        loadEvent(eventId);

        loadSubscription(user.getUid(), eventId);
    }

    private void loadEvent(String eventId) {

        txtInformation.setText("Loading event details...");

        // connect to the selected event
        eventReference = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference("events").child(eventId);

        eventListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (txtInformation == null) {
                    return;
                }

                Event event = snapshot.getValue(Event.class);

                eventAvailable = event != null;

                if (event != null) {

                    displayEvent(event);

                } else {

                    txtTitle.setText("Event unavailable");

                    txtInformation.setText(
                            "This event could not be found"
                    );
                }

                updateSubscriptionButton();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                eventAvailable = false;

                if (txtInformation != null) {

                    txtInformation.setText(
                            "Unable to load event details"
                    );
                }

                updateSubscriptionButton();
            }
        };

        eventReference.addValueEventListener(eventListener);
    }

    private void loadSubscription(String userId, String eventId) {

        // connect to the user's subscription
        subscriptionReference = FirebaseDatabase.getInstance(
                        getString(R.string.database_url)
                ).getReference("subscriptions")
                .child(userId)
                .child(eventId);

        subscriptionListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                // check whether the subscription exists
                subscribed = Boolean.TRUE.equals(
                        snapshot.getValue(Boolean.class)
                );

                subscriptionLoaded = true;

                updateSubscriptionButton();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                subscriptionLoaded = false;

                updateSubscriptionButton();

                showMessage("Unable to load subscription");
            }
        };

        subscriptionReference.addValueEventListener(
                subscriptionListener
        );
    }

    private void toggleSubscription() {

        if (subscriptionReference == null
                || !subscriptionLoaded
                || !eventAvailable
                || saving) {

            return;
        }

        saving = true;

        updateSubscriptionButton();

        boolean removingSubscription = subscribed;

        Task<Void> task;

        String reminderUserId = subscriptionReference
                .getParent().getKey();

        String reminderEventId = subscriptionReference.getKey();

        android.content.Context reminderContext =
                requireContext().getApplicationContext();

        if (removingSubscription) {
            // remove the subscription from firebase
            task = subscriptionReference.removeValue();

        } else {

            // save the subscription to firebase
            task = subscriptionReference.setValue(true);
        }

        task.addOnSuccessListener(unused -> {

            saving = false;

            updateSubscriptionButton();

            if (removingSubscription) {

                // cancel the reminder when the user unsubscribes
                EventReminder.cancel(
                        reminderContext,
                        reminderUserId,
                        reminderEventId
                );

                showMessage("Unsubscribed successfully");
            } else {

                showMessage("Subscribed successfully");
            }

        }).addOnFailureListener(error -> {

            saving = false;

            updateSubscriptionButton();

            showMessage("Unable to update subscription");
        });
    }

    private void updateSubscriptionButton() {

        if (btnSubscribe == null) {
            return;
        }

        // hide the button if no event is selected
        btnSubscribe.setVisibility(
                eventAvailable ? View.VISIBLE : View.GONE
        );

        // prevent clicks while loading or saving
        btnSubscribe.setEnabled(
                eventAvailable
                        && subscriptionLoaded
                        && !saving
        );

        if (saving) {

            btnSubscribe.setText("Saving...");

        } else if (!subscriptionLoaded) {

            btnSubscribe.setText("Subscription unavailable");

        } else if (subscribed) {

            btnSubscribe.setText("Unsubscribe");

        } else {

            btnSubscribe.setText("Subscribe");
        }
    }

    private void displayEvent(Event event) {

        // display the event title
        txtTitle.setText(event.title);

        StringBuilder details = new StringBuilder();

// display the listing type and general information
        addDetail(details, "Type", event.getListingType());

        addDetail(details, "Category", event.category);

        addDetail(details, "Description", event.description);

        // display the dates
        if (event.datetime != null) {

            addDetail(details, "Start",
                    formatDate(event.datetime.start));

            addDetail(details, "End",
                    formatDate(event.datetime.end));

            addDetail(details, "Recurrence",
                    event.datetime.recurrence);
        }

        // display the location
        if (event.location != null) {

            addDetail(details, "Venue",
                    event.location.venue_name);

            addDetail(details, "Address",
                    event.location.address);

            addDetail(details, "Area",
                    event.location.area);

            addDetail(details, "Eircode",
                    event.location.eircode);
        }

        // display the organisation
        if (event.partner_organization != null) {

            addDetail(details, "Organisation",
                    event.partner_organization.name);

            addDetail(details, "Contact email",
                    event.partner_organization.contact_email);
        }

        // display the capacity and cost
        addDetail(details, "Capacity",
                String.valueOf(event.capacity));

        addDetail(details, "Cost",
                event.is_free ? "Free" : "Paid");

        // display accessibility information
        if (event.accessibility != null
                && !event.accessibility.isEmpty()) {

            details.append("Accessibility\n");

            for (String item : event.accessibility) {

                details.append("• ")
                        .append(item)
                        .append("\n");
            }
        }

        txtInformation.setText(details.toString());
    }

    // format each section of the event details
    private void addDetail(
            StringBuilder details,
            String heading,
            String value) {

        if (value == null || value.isEmpty()) {
            return;
        }

        details.append(heading)
                .append("\n")
                .append(value)
                .append("\n\n");
    }

    // convert the date into a readable format
    private String formatDate(String date) {

        if (date == null) {
            return "Date unavailable";
        }

        try {

            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern(
                            "dd MMM yyyy, HH:mm",
                            Locale.UK
                    );

            return Instant.parse(date)
                    .atZone(ZoneId.of("Europe/Dublin"))
                    .format(formatter);

        } catch (Exception e) {

            return date;
        }
    }

    // display a message to the user
    private void showMessage(String message) {

        if (isAdded() && getView() != null) {

            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    public void onStop() {
        super.onStop();

        // remove the event listener
        if (eventReference != null && eventListener != null) {

            eventReference.removeEventListener(eventListener);

            eventListener = null;
        }

        // remove the subscription listener
        if (subscriptionReference != null
                && subscriptionListener != null) {

            subscriptionReference.removeEventListener(
                    subscriptionListener
            );

            subscriptionListener = null;
        }
    }

    @Override
    public void onDestroyView() {

        txtTitle = null;
        txtInformation = null;
        btnSubscribe = null;

        super.onDestroyView();
    }
}
