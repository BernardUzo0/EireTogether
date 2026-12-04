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

                // refresh the recyclerview
                adapter.updateEvents(eventList);

                if (eventList.isEmpty()) {

                    txtEventStatus.setText("No events available");
                    txtEventStatus.setVisibility(View.VISIBLE);

                } else {

                    txtEventStatus.setVisibility(View.GONE);
                }

                Log.d(TAG,
                        "Total events loaded: " + eventList.size());
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                Log.e(TAG, error.getMessage());

                if (txtEventStatus != null) {

                    txtEventStatus.setText("Unable to load events");
                    txtEventStatus.setVisibility(View.VISIBLE);
                }
            }
        };

        eventsReference.addValueEventListener(eventsListener);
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
