package com.example.eiretogether;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EventAdapter
        extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    // send the selected event back to the fragment
    public interface OnEventClickListener {
        void onEventClicked(Event event);
    }

    private final List<Event> events = new ArrayList<>();
    private final OnEventClickListener listener;

    public EventAdapter(OnEventClickListener listener) {
        this.listener = listener;
    }

    // update the events displayed in the list
    public void updateEvents(List<Event> newEvents) {

        events.clear();
        events.addAll(newEvents);

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        // create the layout for each event
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);

        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull EventViewHolder holder, int position) {

        Event event = events.get(position);

        // display the event information
        holder.title.setText(event.title);
// display the listing type and category
        holder.category.setText(
                event.getListingType() + " • " + event.category
        );
        if (event.location != null) {
            holder.location.setText(event.location.venue_name);
        } else {
            holder.location.setText("Location unavailable");
        }

        if (event.datetime != null) {
            holder.date.setText(formatDate(event.datetime.start));
        } else {
            holder.date.setText("Date unavailable");
        }

        if (event.is_free) {
            holder.price.setText("Free");
        } else {
            holder.price.setText("Paid event");
        }

        // detect when an event is selected
        holder.itemView.setOnClickListener(v -> {

            int index = holder.getBindingAdapterPosition();

            if (index != RecyclerView.NO_POSITION) {
                listener.onEventClicked(events.get(index));
            }
        });
    }

    // format the firebase date for display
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
    public int getItemCount() {
        return events.size();
    }

    // store the views used by each event card
    public static class EventViewHolder
            extends RecyclerView.ViewHolder {

        TextView title;
        TextView category;
        TextView location;
        TextView date;
        TextView price;

        public EventViewHolder(@NonNull View itemView) {
            super(itemView);

            title = itemView.findViewById(R.id.txtEventTitle);
            category = itemView.findViewById(R.id.txtEventCategory);
            location = itemView.findViewById(R.id.txtEventLocation);
            date = itemView.findViewById(R.id.txtEventDate);
            price = itemView.findViewById(R.id.txtEventPrice);
        }
    }
}
