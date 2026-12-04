package com.example.eiretogether;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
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

    private DatabaseReference eventReference;
    private ValueEventListener eventListener;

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

        return view;
    }

    @Override
    public void onStart() {
        super.onStart();

        // retrieve the selected event id
        String eventId = requireArguments()
                .getString(ARG_EVENT_ID);

        if (eventId == null || eventId.isEmpty()) {

            txtInformation.setText(
                    "Select an event to view its details"
            );

            return;
        }

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }

        loadEvent(eventId);
    }

    private void loadEvent(String eventId) {

        txtInformation.setText("Loading event details...");

        // connect to the selected event in firebase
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

                if (event != null) {

                    displayEvent(event);

                } else {

                    txtTitle.setText("Event unavailable");

                    txtInformation.setText(
                            "This event could not be found"
                    );
                }
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (txtInformation != null) {

                    txtInformation.setText(
                            "Unable to load event details"
                    );
                }
            }
        };

        eventReference.addValueEventListener(eventListener);
    }

    private void displayEvent(Event event) {

        // display the event title
        txtTitle.setText(event.title);

        StringBuilder details = new StringBuilder();

        // display the general information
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
                event.is_free ? "Free" : "Paid event");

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

    @Override
    public void onStop() {
        super.onStop();

        // remove the firebase listener
        if (eventReference != null && eventListener != null) {

            eventReference.removeEventListener(eventListener);

            eventListener = null;
        }
    }

    @Override
    public void onDestroyView() {

        txtTitle = null;
        txtInformation = null;

        super.onDestroyView();
    }
}
