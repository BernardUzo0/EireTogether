package com.example.eiretogether;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class CalendarActivity extends AppCompatActivity {

    private CalendarView eventCalendar;

    private TextView txtSelectedDate;
    private TextView txtCalendarStatus;

    private EventAdapter adapter;

    private DatabaseReference eventsReference;
    private ValueEventListener eventsListener;

    private final ArrayList<Event> eventList = new ArrayList<>();

    private LocalDate selectedDate;

    private boolean eventsLoaded = false;

    private static final ZoneId DUBLIN_ZONE =
            ZoneId.of("Europe/Dublin");

    private static final String STATE_DATE = "selected_date";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        eventCalendar = findViewById(R.id.eventCalendar);

        txtSelectedDate = findViewById(R.id.txtSelectedDate);

        txtCalendarStatus = findViewById(R.id.txtCalendarStatus);

        RecyclerView recyclerView =
                findViewById(R.id.calendarRecyclerView);

        Button btnBack = findViewById(R.id.btnBack);

        // select today's date in ireland
        selectedDate = LocalDate.now(DUBLIN_ZONE);

        // restore the selected date after rotation
        if (savedInstanceState != null) {

            String savedDate =
                    savedInstanceState.getString(STATE_DATE);

            if (savedDate != null) {

                selectedDate = LocalDate.parse(savedDate);
            }
        }

        // display the selected date on the calendar
        Calendar calendar = Calendar.getInstance();

        calendar.clear();

        calendar.set(
                selectedDate.getYear(),
                selectedDate.getMonthValue() - 1,
                selectedDate.getDayOfMonth(),
                12,
                0
        );

        eventCalendar.setDate(
                calendar.getTimeInMillis(),
                false,
                true
        );

        // display events vertically
        recyclerView.setLayoutManager(
                new LinearLayoutManager(this)
        );

        // reuse the existing event adapter
        adapter = new EventAdapter(event -> {

            Intent intent = new Intent(
                    CalendarActivity.this,
                    EventDetailActivity.class
            );

            intent.putExtra(
                    MainActivity.EXTRA_EVENT_ID,
                    event.event_id
            );

            intent.putExtra("from_calendar", true);

            startActivity(intent);
        });

        recyclerView.setAdapter(adapter);

        // detect when the user selects a date
        eventCalendar.setOnDateChangeListener(
                (view, year, month, dayOfMonth) -> {

                    selectedDate = LocalDate.of(
                            year,
                            month + 1,
                            dayOfMonth
                    );

                    displayEventsForDate();
                }
        );

        // return to the homepage
        btnBack.setOnClickListener(v -> finish());

        // connect to firebase
        eventsReference = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference("events");

        displayEventsForDate();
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

        loadEvents();
    }

    private void loadEvents() {

        eventsLoaded = false;

        eventList.clear();

        adapter.updateEvents(new ArrayList<>());

        txtCalendarStatus.setText("Loading events...");

        txtCalendarStatus.setVisibility(View.VISIBLE);

        // listen for changes in firebase
        eventsListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                eventList.clear();

                // convert firebase data into event objects
                for (DataSnapshot eventSnapshot :
                        snapshot.getChildren()) {

                    Event event =
                            eventSnapshot.getValue(Event.class);

                    if (event != null) {

                        event.event_id = eventSnapshot.getKey();

                        eventList.add(event);
                    }
                }

                eventsLoaded = true;

                displayEventsForDate();
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                eventsLoaded = false;

                eventList.clear();

                adapter.updateEvents(new ArrayList<>());

                txtCalendarStatus.setText(
                        "Unable to load events"
                );

                txtCalendarStatus.setVisibility(View.VISIBLE);
            }
        };

        eventsReference.addValueEventListener(eventsListener);
    }

    private void displayEventsForDate() {

        // format the selected date
        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(
                        "EEEE, d MMMM yyyy",
                        Locale.UK
                );

        txtSelectedDate.setText(
                selectedDate.format(formatter)
        );

        if (!eventsLoaded) {
            return;
        }

        ArrayList<Event> filteredEvents = new ArrayList<>();

        // check the date of each event
        for (Event event : eventList) {

            if (event.datetime == null
                    || event.datetime.start == null) {

                continue;
            }

            try {

                // convert the firebase date into irish local time
                LocalDate eventDate =
                        Instant.parse(event.datetime.start)
                                .atZone(DUBLIN_ZONE)
                                .toLocalDate();

                // only display events on the selected date
                if (eventDate.equals(selectedDate)) {

                    filteredEvents.add(event);
                }

            } catch (Exception e) {

                // skip events with invalid dates
            }
        }

        // sort the events by starting time
        filteredEvents.sort((first, second) ->
                Instant.parse(first.datetime.start)
                        .compareTo(
                                Instant.parse(second.datetime.start)
                        )
        );

        // update the recycler view
        adapter.updateEvents(filteredEvents);

        // display the number of matching events
        if (filteredEvents.isEmpty()) {

            txtCalendarStatus.setText(
                    "No events scheduled for this date"
            );

        } else if (filteredEvents.size() == 1) {

            txtCalendarStatus.setText("1 event scheduled");

        } else {

            txtCalendarStatus.setText(
                    filteredEvents.size() + " events scheduled"
            );
        }

        txtCalendarStatus.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState) {

        // save the selected date before rotation
        outState.putString(
                STATE_DATE,
                selectedDate.toString()
        );

        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onStop() {
        super.onStop();

        // remove the firebase listener
        if (eventsReference != null
                && eventsListener != null) {

            eventsReference.removeEventListener(eventsListener);

            eventsListener = null;
        }
    }
}
