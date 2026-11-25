package com.example.libertieseventsandservices;

import android.content.Intent;
import android.location.Location;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.example.libertieseventsandservices.model.Event;

/** Shows a list of events as cards. Used by the List, Calendar and Me screens. */
public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    private List<Event> events = new ArrayList<>();
    private Location userLocation;   // if set, we show "1.2 km away" on each card

    public void setEvents(List<Event> newEvents) {
        events = newEvents;
        notifyDataSetChanged();
    }

    public void setUserLocation(Location location) {
        userLocation = location;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        Event event = events.get(position);

        holder.categoryText.setText(event.type + " · " + event.category);
        holder.titleText.setText(event.title);

        // Services usually repeat, so show their schedule if they have one
        if ("Service".equals(event.type) && event.schedule != null && !event.schedule.isEmpty()) {
            holder.dateText.setText(event.schedule);
        } else {
            holder.dateText.setText(Utils.formatDate(event.startTime));
        }

        String place = event.address;
        if (userLocation != null) {
            float km = Utils.distanceKm(userLocation, event);
            place = place + "  ·  " + String.format(Locale.getDefault(), "%.1f km away", km);
        }
        holder.placeText.setText(place);
        holder.priceText.setText(Utils.formatPrice(event.price));

        // Tap a card to open its details
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), EventDetailActivity.class);
            intent.putExtra("eventId", event.id);
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        TextView categoryText, titleText, dateText, placeText, priceText;

        EventViewHolder(View itemView) {
            super(itemView);
            categoryText = itemView.findViewById(R.id.categoryText);
            titleText = itemView.findViewById(R.id.titleText);
            dateText = itemView.findViewById(R.id.dateText);
            placeText = itemView.findViewById(R.id.placeText);
            priceText = itemView.findViewById(R.id.priceText);
        }
    }
}
