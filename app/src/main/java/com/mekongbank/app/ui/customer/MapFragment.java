package com.mekongbank.app.ui.customer;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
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
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.mekongbank.app.BuildConfig;
import com.mekongbank.app.R;
import com.mekongbank.app.data.Repo;
import com.mekongbank.app.databinding.FragmentMapBinding;
import com.mekongbank.app.databinding.SheetBranchesBinding;
import com.mekongbank.app.model.Branch;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Shows the user, all bank branches (with distance), and a walking route to the selected branch.
 *  - "Nearest branch": picks the closest branch and draws the walking route.
 *  - "All branches": zooms out to every branch and lists them nearest-first with distance; tap one to route to it.
 * Needs: Maps SDK for Android + Routes API enabled for MAPS_API_KEY.
 */
public class MapFragment extends Fragment implements OnMapReadyCallback {
    private FragmentMapBinding b;
    private GoogleMap map;
    private final List<Branch> branches = new ArrayList<>();
    private final Map<String, Marker> markers = new HashMap<>();
    private Polyline routeLine;
    private int routeSeq;
    private Location me;
    private final OkHttpClient http = new OkHttpClient();

    private final ActivityResultLauncher<String> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) enableLocation();
                else {
                    Toast.makeText(requireContext(), "Location permission is needed to measure distances", Toast.LENGTH_LONG).show();
                    fitAll();
                }
            });

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentMapBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        b.btnNearest.setOnClickListener(x -> showNearest());
        b.btnAll.setOnClickListener(x -> showAllList());
        SupportMapFragment f = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (f != null) f.getMapAsync(this);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap gm) {
        map = gm;
        map.getUiSettings().setZoomControlsEnabled(true);
        Repo.loadBranches(new Repo.Callback<List<Branch>>() {
            @Override public void onSuccess(List<Branch> list) {
                if (b == null || map == null) return;
                branches.clear();
                branches.addAll(list);
                markers.clear();
                for (Branch br : list) {
                    Marker m = map.addMarker(new MarkerOptions().position(new LatLng(br.lat, br.lng)).title(br.name).snippet(br.address)
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));
                    if (m != null) markers.put(br.id, m);
                }
                if (list.isEmpty()) b.tvNearest.setText("No branches yet. An officer can seed sample branches.");
                else b.tvNearest.setText(list.size() + " branches · finding your location…");
                requestLocation();
            }
            @Override public void onError(String m) { if (b != null) b.tvNearest.setText("Could not load branches: " + m); }
        });
    }

    private void requestLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) enableLocation();
        else locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    @SuppressLint("MissingPermission")
    private void enableLocation() {
        if (map == null) return;
        map.setMyLocationEnabled(true);
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(requireActivity());
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener(loc -> {
            if (b == null) return;
            if (loc == null) {
                b.tvNearest.setText("Turn on location to see distances");
                fitAll();
                return;
            }
            me = loc;
            updateMarkerDistances();
            showNearest();
        }).addOnFailureListener(e -> fitAll());
    }

    // ---------------------------------------------------------------- distance helpers

    /** Straight-line distance in metres, or -1 when the user's location is unknown. */
    private float distance(Branch br) {
        if (me == null) return -1;
        float[] r = new float[1];
        Location.distanceBetween(me.getLatitude(), me.getLongitude(), br.lat, br.lng, r);
        return r[0];
    }

    private static String km(float meters) { return String.format(Locale.US, "%.1f km", meters / 1000f); }

    /** Tapping a marker now shows "address · 2.3 km". */
    private void updateMarkerDistances() {
        for (Branch br : branches) {
            Marker m = markers.get(br.id);
            if (m != null) m.setSnippet(br.address + " · " + km(distance(br)));
        }
    }

    // ---------------------------------------------------------------- actions

    private void fitAll() {
        if (map == null || branches.isEmpty()) return;
        LatLngBounds.Builder lb = new LatLngBounds.Builder();
        for (Branch br : branches) lb.include(new LatLng(br.lat, br.lng));
        if (me != null) lb.include(new LatLng(me.getLatitude(), me.getLongitude()));
        try { map.animateCamera(CameraUpdateFactory.newLatLngBounds(lb.build(), 120)); }
        catch (IllegalStateException ignored) { /* map not laid out yet */ }
    }

    private void showNearest() {
        if (branches.isEmpty()) { Toast.makeText(requireContext(), "No branches yet", Toast.LENGTH_SHORT).show(); return; }
        if (me == null) { Toast.makeText(requireContext(), "Turn on location to find the nearest branch", Toast.LENGTH_SHORT).show(); fitAll(); return; }
        Branch best = branches.get(0);
        for (Branch br : branches) if (distance(br) < distance(best)) best = br;
        select(best, true);
    }

    /** Bottom sheet listing every branch, nearest first, with its distance. Tap one to see it with a route. */
    private void showAllList() {
        if (branches.isEmpty()) { Toast.makeText(requireContext(), "No branches yet", Toast.LENGTH_SHORT).show(); return; }
        fitAll();
        List<Branch> sorted = new ArrayList<>(branches);
        if (me != null) Collections.sort(sorted, (x, y) -> Float.compare(distance(x), distance(y)));
        float[] meters = null;
        if (me != null) {
            meters = new float[sorted.size()];
            for (int i = 0; i < meters.length; i++) meters[i] = distance(sorted.get(i));
        }

        SheetBranchesBinding sb = SheetBranchesBinding.inflate(getLayoutInflater());
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        sheet.setContentView(sb.getRoot());
        sb.tvSub.setText(me == null ? "Turn on location to see distances" : "Nearest first · straight-line distance");
        sb.rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        sb.rv.setAdapter(new BranchAdapter(sorted, meters, br -> { sheet.dismiss(); select(br, false); }));
        sheet.show();
    }

    /** Focuses one branch: updates the card, and draws the walking route when the location is known. */
    private void select(Branch target, boolean isNearest) {
        if (b == null || map == null) return;
        routeSeq++;
        if (routeLine != null) { routeLine.remove(); routeLine = null; }
        Marker m = markers.get(target.id);
        if (m != null) m.showInfoWindow();

        b.tvNearest.setText((isNearest ? "Nearest: " : "") + target.name);
        LatLng to = new LatLng(target.lat, target.lng);
        if (me == null) {
            b.tvDetail.setText(target.address + " · turn on location for distance");
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(to, 15f));
            return;
        }
        LatLng from = new LatLng(me.getLatitude(), me.getLongitude());

        float distMeters = distance(target);
        int estMinutes = distMeters > 0 ? Math.max(1, Math.round((distMeters / 1000f) / 4.8f * 60f)) : 0;
        String instantInfo = estMinutes > 0 ? String.format(Locale.US, "Walk %s · ~%d min", km(distMeters), estMinutes) : km(distMeters) + " away";
        b.tvDetail.setText(instantInfo + " · " + target.address);

        try { map.animateCamera(CameraUpdateFactory.newLatLngBounds(new LatLngBounds.Builder().include(from).include(to).build(), 160)); }
        catch (IllegalStateException ignored) { }
        fetchWalkingRoute(from, to, target, routeSeq);
    }

    // ---------------------------------------------------------------- walking route (Routes API)

    private static JSONObject waypoint(LatLng p) throws org.json.JSONException {
        return new JSONObject().put("location", new JSONObject().put("latLng",
                new JSONObject().put("latitude", p.latitude).put("longitude", p.longitude)));
    }

    private void fetchWalkingRoute(LatLng from, LatLng to, Branch target, int seq) {
        Request req;
        try {
            JSONObject body = new JSONObject()
                    .put("origin", waypoint(from))
                    .put("destination", waypoint(to))
                    .put("travelMode", "WALK");
            req = new Request.Builder()
                    .url("https://routes.googleapis.com/directions/v2:computeRoutes")
                    .header("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY)
                    .header("X-Goog-FieldMask", "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline")
                    .post(RequestBody.create(body.toString(), MediaType.parse("application/json")))
                    .build();
        } catch (Exception e) { drawFallback(from, to, seq); return; }

        http.newCall(req).enqueue(new okhttp3.Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) { drawFallback(from, to, seq); }

            @Override public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                String body = response.body() == null ? "" : response.body().string();
                try {
                    JSONArray routes = new JSONObject(body).getJSONArray("routes");
                    if (routes.length() == 0) { drawFallback(from, to, seq); return; }
                    JSONObject route = routes.getJSONObject(0);
                    List<LatLng> pts = decode(route.getJSONObject("polyline").getString("encodedPolyline"));
                    double km = route.optInt("distanceMeters", 0) / 1000.0;
                    String d = route.optString("duration", "0s").replace("s", "");
                    long minutes = Math.max(1, Math.round(Double.parseDouble(d) / 60.0));
                    String info = String.format(Locale.US, "Walk %.1f km · %d min", km, minutes);
                    runOnUi(seq, () -> {
                        routeLine = map.addPolyline(new PolylineOptions().addAll(pts).width(12f).color(Color.parseColor("#265B42")));
                        b.tvDetail.setText(info + " · " + target.address);
                    });
                } catch (Exception e) { drawFallback(from, to, seq); }
            }
        });
    }

    /** Straight line when the Routes API is not available (e.g. API not enabled). */
    private void drawFallback(LatLng from, LatLng to, int seq) {
        runOnUi(seq, () -> {
            routeLine = map.addPolyline(new PolylineOptions().add(from, to).width(8f).color(Color.GRAY));
        });
    }

    /** Runs on the UI thread only if the view still exists and the user has not selected another branch meanwhile. */
    private void runOnUi(int seq, Runnable r) {
        if (getActivity() == null || b == null || map == null) return;
        requireActivity().runOnUiThread(() -> { if (b != null && map != null && seq == routeSeq) r.run(); });
    }

    private static List<LatLng> decode(String enc) {
        List<LatLng> out = new ArrayList<>();
        int index = 0, lat = 0, lng = 0;
        while (index < enc.length()) {
            int shift = 0, result = 0, c;
            do { c = enc.charAt(index++) - 63; result |= (c & 0x1f) << shift; shift += 5; } while (c >= 0x20);
            lat += (result & 1) != 0 ? ~(result >> 1) : (result >> 1);
            shift = 0; result = 0;
            do { c = enc.charAt(index++) - 63; result |= (c & 0x1f) << shift; shift += 5; } while (c >= 0x20);
            lng += (result & 1) != 0 ? ~(result >> 1) : (result >> 1);
            out.add(new LatLng(lat / 1e5, lng / 1e5));
        }
        return out;
    }

    @Override
    public void onDestroyView() { b = null; map = null; routeLine = null; markers.clear(); super.onDestroyView(); }
}
