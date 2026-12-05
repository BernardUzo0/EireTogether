package com.example.eiretogether;

import com.google.firebase.database.IgnoreExtraProperties;

import java.util.List;

@IgnoreExtraProperties
public class Event {

    public String event_id;
    public String title;
    public String description;
    public String category;
    public String type;
    public PartnerOrganization partner_organization;
    public EventDateTime datetime;
    public EventLocation location;

    public int capacity;
    public boolean is_free;
    public List<String> accessibility;

    // empty constructor required by firebase
    public Event() {
    }

    // display the listing type
    @com.google.firebase.database.Exclude
    public String getListingType() {
        return "service".equals(type) ? "Service" : "Event";
    }

    // store the organisation details
    @IgnoreExtraProperties
    public static class PartnerOrganization {

        public String partner_id;
        public String name;
        public String contact_email;

        public PartnerOrganization() {
        }
    }

    // store the event dates and recurrence
    @IgnoreExtraProperties
    public static class EventDateTime {

        public String start;
        public String end;
        public String recurrence;

        public EventDateTime() {
        }
    }

    // store the event location
    @IgnoreExtraProperties
    public static class EventLocation {

        public String venue_name;
        public String address;
        public String eircode;
        public String area;

        public Coordinates coordinates;

        public EventLocation() {
        }
    }

    // store latitude and longitude
    @IgnoreExtraProperties
    public static class Coordinates {

        public double lat;
        public double lng;

        public Coordinates() {
        }
    }
}
