package com.example.libertieseventsandservices;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import com.example.libertieseventsandservices.model.Event;

// The "Map" tab. It shows every upcoming event as a pin (marker) on a google map.
// Done the same way as the "Waiting for Map to load" slide in lecture 6:
// getMapAsync -> onMapReady -> onMapLoaded
public class EventMapFragment extends Fragment
        implements OnMapReadyCallback, GoogleMap.OnMapLoadedCallback {

    private GoogleMap map = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_event_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // find the map fragment from the layout (like the slide, but it's a SupportMapFragment
        // and getChildFragmentManager because the map is inside this tab, which is a fragment)
        SupportMapFragment mf = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        mf.getMapAsync(this);   // calls onMapReady when loaded
    }

    // map is loaded but not laid out yet
    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        map = googleMap;
        map.setOnMapLoadedCallback(this);   // calls onMapLoaded when layout done
    }

    // map is fully drawn now, so this is where the camera and markers go
    @Override
    public void onMapLoaded() {
        // move the camera over the Liberties. zoom 13 so you can see most of Dublin
        LatLng liberties = new LatLng(Utils.LIBERTIES_LAT, Utils.LIBERTIES_LNG);
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(liberties, 13));

        // zoom + and - buttons (same as uiZoomControls on the slide)
        map.getUiSettings().setZoomControlsEnabled(true);

        // tapping a pin opens that event's details page
        map.setOnMarkerClickListener(marker -> {
            Intent intent = new Intent(getContext(), EventDetailActivity.class);
            intent.putExtra("eventId", (String) marker.getTag());
            startActivity(intent);
            return true;
        });

        loadEvents();
    }

    // gets all the events from firestore and puts a marker on the map for each one
    private void loadEvents() {
        FirebaseFirestore.getInstance().collection("events").get()
                .addOnSuccessListener(snapshot -> {
                    map.clear();   // removes all the old markers first

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Event event = doc.toObject(Event.class);
                        // skip events that are already over
                        if (event == null || !Utils.isUpcoming(event)) continue;

                        // blue pin for events, green pin for services
                        float colour;
                        if (event.type.equals("Service")) {
                            colour = BitmapDescriptorFactory.HUE_GREEN;
                        } else {
                            colour = BitmapDescriptorFactory.HUE_AZURE;
                        }

                        // same as the "Placing Markers" slide: position + title (+ a colour icon)
                        Marker mark = map.addMarker(new MarkerOptions()
                                .position(new LatLng(event.latitude, event.longitude))
                                .title(event.title)
                                .icon(BitmapDescriptorFactory.defaultMarker(colour)));

                        // remember which event this marker is for, so the click can open it
                        mark.setTag(event.id);
                    }
                });
    }
}
