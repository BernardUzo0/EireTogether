package com.example.eiretogether;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Locale;

public class EventListFragment extends Fragment {

    private static final String TAG = "EventListFragment";

    // communicate with the hosting activity
    public interface OnEventSelectedListener {
        void onEventSelected(Event event);
    }

    private OnEventSelectedListener listener;

    private RecyclerView recyclerView;
    private TextView txtEventStatus;
    private EventAdapter adapter;

    private DatabaseReference eventsReference;
    private ValueEventListener eventsListener;

    private final ArrayList<Event> eventList = new ArrayList<>();

    private String searchQuery = "";
    private String selectedCategory = "All Categories";

    private boolean eventsLoaded = false;

    public EventListFragment() {
        // required empty constructor
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);

        // check that the activity can receive event selections
        if (context instanceof OnEventSelectedListener) {

            listener = (OnEventSelectedListener) context;

        } else {

            throw new IllegalStateException(
                    "Activity must implement OnEventSelectedListener"
            );
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        // load the fragment layout
        View view = inflater.inflate(
                R.layout.fragment_event_list,
                container,
                false
        );

        recyclerView = view.findViewById(R.id.eventsRecyclerView);

        txtEventStatus = view.findViewById(R.id.txtEventStatus);

        // display events vertically
        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // connect the adapter
        adapter = new EventAdapter(event -> {

            if (listener != null) {
                listener.onEventSelected(event);
            }
        });

        recyclerView.setAdapter(adapter);

        // connect to the firebase events node
        eventsReference = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference("events");

        return view;
    }

    @Override
    public void onStart() {
        super.onStart();

        // only load events for authenticated users
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {

            loadEvents();
        }
    }

    private void loadEvents() {

        eventsLoaded = false;

        txtEventStatus.setText("Loading events...");
        txtEventStatus.setVisibility(View.VISIBLE);

        // listen for changes to the events
        eventsListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                if (adapter == null) {
                    return;
                }

                eventList.clear();

                // convert each snapshot into an event object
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

                eventsLoaded = true;

                // apply the current search and category filters
                applyFilters();

                Log.d(TAG,
                        "Total events loaded: " + eventList.size());
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                Log.e(TAG, error.getMessage());

                eventsLoaded = false;

                eventList.clear();

                if (adapter != null) {
                    adapter.updateEvents(eventList);
                }

                if (txtEventStatus != null) {

                    txtEventStatus.setText("Unable to load events");

                    txtEventStatus.setVisibility(View.VISIBLE);
                }
            }
        };

        eventsReference.addValueEventListener(eventsListener);
    }

    // receive the search and category from main activity
    public void filterEvents(String query, String category) {

        searchQuery = query.trim().toLowerCase(Locale.ROOT);

        selectedCategory = category;

        applyFilters();
    }

    // filter the events displayed in the recycler view
    private void applyFilters() {

        ArrayList<Event> filteredEvents = new ArrayList<>();

        for (Event event : eventList) {

            String title = event.title == null
                    ? "" : event.title.toLowerCase(Locale.ROOT);

            String description = event.description == null
                    ? "" : event.description.toLowerCase(Locale.ROOT);

            // check if the event matches the search
            boolean matchesSearch =
                    title.contains(searchQuery)
                            || description.contains(searchQuery);

            // check if the event matches the category
            boolean matchesCategory =
                    "All Categories".equals(selectedCategory)
                            || selectedCategory.equals(event.category);

            // only display events that match both filters
            if (matchesSearch && matchesCategory) {

                filteredEvents.add(event);
            }
        }

        // update the recycler view
        if (adapter != null) {

            adapter.updateEvents(filteredEvents);
        }

        // display the correct status message
        if (txtEventStatus != null && eventsLoaded) {

            if (eventList.isEmpty()) {

                txtEventStatus.setText("No events available");

                txtEventStatus.setVisibility(View.VISIBLE);

            } else if (filteredEvents.isEmpty()) {

                txtEventStatus.setText("No matching events");

                txtEventStatus.setVisibility(View.VISIBLE);

            } else {

                txtEventStatus.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public void onStop() {
        super.onStop();

        // remove the firebase listener
        if (eventsListener != null) {

            eventsReference.removeEventListener(eventsListener);

            eventsListener = null;
        }
    }

    @Override
    public void onDestroyView() {

        // release the fragment views
        recyclerView.setAdapter(null);

        recyclerView = null;
        txtEventStatus = null;
        adapter = null;

        super.onDestroyView();
    }

    @Override
    public void onDetach() {
        super.onDetach();

        listener = null;
    }
}
