package com.example.libertieseventsandservices;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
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

// The "Map" tab. Every upcoming event is a pin on a google map.
// blue pin = event, green pin = service. Tap a pin and then its label to open the event.
public class EventMapFragment extends Fragment
        implements OnMapReadyCallback, GoogleMap.OnMapLoadedCallback {

    private GoogleMap map;

    // asks for location permission so we can show the blue "you are here" dot
    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasLocationPermission()) showMyLocation();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_event_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SupportMapFragment mapFragment =
                (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);   // calls onMapReady when the map is loaded (lecture 6)
        }
    }

    // map is loaded here but not laid out yet
    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        map = googleMap;
        map.setOnMapLoadedCallback(this);   // calls onMapLoaded when the layout is done
        map.getUiSettings().setZoomControlsEnabled(true);

        // start the camera over the Liberties
        LatLng liberties = new LatLng(Utils.LIBERTIES_LAT, Utils.LIBERTIES_LNG);
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(liberties, 15f));

        // tapping the little label above a pin opens that event
        map.setOnInfoWindowClickListener(marker -> {
            Object eventId = marker.getTag();
            if (eventId != null) {
                Intent intent = new Intent(getContext(), EventDetailActivity.class);
                intent.putExtra("eventId", eventId.toString());
                startActivity(intent);
            }
        });

        if (hasLocationPermission()) {
            showMyLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    // map is fully drawn now, so this is where I add the markers
    @Override
    public void onMapLoaded() {
        loadEvents();
    }

    // gets the events from firestore and adds a pin for each upcoming one
    private void loadEvents() {
        FirebaseFirestore.getInstance().collection("events").get()
                .addOnSuccessListener(snapshot -> {
                    if (!isAdded() || map == null) return;
                    map.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Event event = doc.toObject(Event.class);
                        if (event == null || !Utils.isUpcoming(event)) continue;

                        float colour = "Service".equals(event.type)
                                ? BitmapDescriptorFactory.HUE_GREEN
                                : BitmapDescriptorFactory.HUE_AZURE;

                        Marker marker = map.addMarker(new MarkerOptions()
                                .position(new LatLng(event.latitude, event.longitude))
                                .title(event.title)
                                .snippet(Utils.formatDate(event.startTime) + " · tap for details")
                                .icon(BitmapDescriptorFactory.defaultMarker(colour)));
                        if (marker != null) {
                            marker.setTag(event.id);   // so I know which event the pin belongs to
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Could not load events", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private boolean hasLocationPermission() {
        return getContext() != null && (
                ContextCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED);
    }

    // turns on the blue dot and the my-location button
    @SuppressLint("MissingPermission")   // permission is checked before this is called
    private void showMyLocation() {
        if (map != null) {
            map.setMyLocationEnabled(true);
        }
    }
}
