package fm.mrc.campusride.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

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
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import fm.mrc.campusride.R;
import fm.mrc.campusride.databinding.FragmentPublishBinding;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.CampusUtils;
import fm.mrc.campusride.service.FirebaseRepository;
import fm.mrc.campusride.service.MapsRoutesHelper;

public class PublishFragment extends Fragment implements OnMapReadyCallback {

    private FragmentPublishBinding binding;
    private FirebaseRepository repo;

    private Double originLat, originLng, destLat, destLng;
    private String computedDistanceText = "";
    private String computedDurationText = "";
    private final Set<String> selectedDays = new LinkedHashSet<>();

    private GoogleMap googleMap;
    private Polyline routePolyline;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPublishBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = FirebaseRepository.getInstance(requireContext());

        SupportMapFragment mapFrag = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.pubMapFragment);
        if (mapFrag != null) {
            mapFrag.getMapAsync(this);
        }

        binding.etPubDate.setText(CampusUtils.todayIso());
        binding.etPubHeure.setText("08:00");

        binding.btnPubPickDepart.setOnClickListener(v ->
                PlacePickerBottomSheet.newInstance("Point de départ", (city, point, lat, lng) -> {
                    binding.etPubDepart.setText(city);
                    binding.etPubPickupPoint.setText(point);
                    originLat = lat;
                    originLng = lng;
                    refreshMapPreview();
                }).show(getParentFragmentManager(), "pub_depart"));

        binding.btnPubPickArrivee.setOnClickListener(v ->
                PlacePickerBottomSheet.newInstance("Point d'arrivée", (city, point, lat, lng) -> {
                    binding.etPubArrivee.setText(city);
                    binding.etPubDropoffPoint.setText(point);
                    destLat = lat;
                    destLng = lng;
                    refreshMapPreview();
                }).show(getParentFragmentManager(), "pub_arrivee"));

        binding.etPubDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(requireContext(), (dp, y, m, d) ->
                    binding.etPubDate.setText(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)),
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        binding.etPubHeure.setOnClickListener(v -> new TimePickerDialog(requireContext(), (tp, h, min) ->
                binding.etPubHeure.setText(String.format(Locale.US, "%02d:%02d", h, min)), 8, 0, true).show());

        setupRecurringDays();

        binding.switchPubRecurrent.setOnCheckedChangeListener((buttonView, isChecked) ->
                binding.pubDaysScroll.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        binding.btnPublishRide.setOnClickListener(v -> submitPublish());
    }

    private void setupRecurringDays() {
        binding.pubDaysContainer.removeAllViews();
        int padH = (int) (14 * getResources().getDisplayMetrics().density);
        int padV = (int) (8 * getResources().getDisplayMetrics().density);
        int marginEnd = (int) (8 * getResources().getDisplayMetrics().density);

        for (String day : CampusUtils.JOURS_SEMAINE) {
            TextView chip = new TextView(requireContext());
            chip.setText(day);
            chip.setTextSize(13f);
            chip.setPadding(padH, padV, padH, padV);
            updateDayChipStyle(chip, selectedDays.contains(day));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(marginEnd);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                if (selectedDays.contains(day)) {
                    selectedDays.remove(day);
                } else {
                    selectedDays.add(day);
                }
                updateDayChipStyle(chip, selectedDays.contains(day));
            });
            binding.pubDaysContainer.addView(chip);
        }
    }

    private void updateDayChipStyle(TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        chip.setTextColor(ContextCompat.getColor(requireContext(), selected ? R.color.cr_white : R.color.cr_navy));
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;
        map.getUiSettings().setZoomControlsEnabled(true);
        refreshMapPreview();
    }

    private void refreshMapPreview() {
        if (binding == null) return;
        String dep = binding.etPubDepart.getText().toString().trim();
        String arr = binding.etPubArrivee.getText().toString().trim();
        String pickup = binding.etPubPickupPoint.getText().toString().trim();
        String dropoff = binding.etPubDropoffPoint.getText().toString().trim();

        LatLng origin = CampusUtils.resolveCoords(dep, pickup, originLat, originLng);
        LatLng dest = CampusUtils.resolveCoords(arr, dropoff, destLat, destLng);

        if (origin == null || dest == null) {
            binding.pubMapWrapper.setVisibility(View.GONE);
            return;
        }
        binding.pubMapWrapper.setVisibility(View.VISIBLE);
        if (googleMap == null) return;

        googleMap.clear();
        googleMap.addMarker(new MarkerOptions()
                .position(origin)
                .title(pickup.isEmpty() ? dep : pickup)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
        googleMap.addMarker(new MarkerOptions()
                .position(dest)
                .title(dropoff.isEmpty() ? arr : dropoff)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));

        LatLngBounds bounds = new LatLngBounds.Builder().include(origin).include(dest).build();
        googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 70));

        MapsRoutesHelper.computeDrivingRoute(origin, dest, new MapsRoutesHelper.RouteCallback() {
            @Override
            public void onSuccess(MapsRoutesHelper.RouteResult result) {
                if (binding == null || googleMap == null) return;
                computedDistanceText = result.distanceText;
                computedDurationText = result.durationText;
                if (routePolyline != null) routePolyline.remove();
                if (result.path != null && !result.path.isEmpty()) {
                    routePolyline = googleMap.addPolyline(new PolylineOptions()
                            .addAll(result.path)
                            .width(10f)
                            .color(ContextCompat.getColor(requireContext(), R.color.cr_primary)));
                }
                binding.tvPubRouteMetrics.setText("Distance estimée : " + computedDistanceText + " · Durée : " + computedDurationText);
            }

            @Override
            public void onUnavailable() {
                if (binding != null) {
                    binding.tvPubRouteMetrics.setText("Aperçu des points de départ et d'arrivée");
                }
            }
        });
    }

    private void submitPublish() {
        HomeActivity home = (HomeActivity) getActivity();
        if (home == null) return;
        UserProfile driver = home.getCurrentUser();

        String depart = binding.etPubDepart.getText().toString().trim();
        String arrivee = binding.etPubArrivee.getText().toString().trim();
        String pickup = binding.etPubPickupPoint.getText().toString().trim();
        String dropoff = binding.etPubDropoffPoint.getText().toString().trim();
        String date = binding.etPubDate.getText().toString().trim();
        String heure = binding.etPubHeure.getText().toString().trim();
        String placesStr = binding.etPubPlaces.getText().toString().trim();
        String prix = binding.etPubPrix.getText().toString().trim();
        boolean recurrent = binding.switchPubRecurrent.isChecked();

        if (depart.isEmpty() || arrivee.isEmpty()) {
            showError("Veuillez indiquer la ville ou le campus de départ et d'arrivée.");
            return;
        }
        if (date.length() != 10 || heure.length() != 5) {
            showError("Date (YYYY-MM-DD) ou heure (HH:mm) invalide.");
            return;
        }

        int places;
        try {
            places = Integer.parseInt(placesStr);
        } catch (NumberFormatException e) {
            showError("Nombre de places invalide.");
            return;
        }
        if (places < 1 || places > 8) {
            showError("Le nombre de places doit être compris entre 1 et 8.");
            return;
        }
        if (prix.isEmpty()) {
            showError("Veuillez indiquer le tarif par place en DT.");
            return;
        }
        if (recurrent && selectedDays.isEmpty()) {
            showError("Sélectionnez au moins un jour pour un trajet récurrent.");
            return;
        }

        LatLng o = CampusUtils.resolveCoords(depart, pickup, originLat, originLng);
        LatLng d = CampusUtils.resolveCoords(arrivee, dropoff, destLat, destLng);

        binding.tvPubError.setVisibility(View.GONE);
        binding.btnPublishRide.setEnabled(false);

        repo.publishRide(
                driver,
                depart,
                arrivee,
                pickup,
                dropoff,
                o != null ? o.latitude : null,
                o != null ? o.longitude : null,
                d != null ? d.latitude : null,
                d != null ? d.longitude : null,
                computedDistanceText,
                computedDurationText,
                date,
                heure,
                places,
                prix,
                recurrent,
                new ArrayList<>(selectedDays),
                new FirebaseRepository.PublishCallback() {
                    @Override
                    public void onSuccess(String rideId) {
                        if (binding == null) return;
                        binding.btnPublishRide.setEnabled(true);
                        Toast.makeText(requireContext(), "Trajet publié avec succès !", Toast.LENGTH_SHORT).show();
                        resetForm();
                        if (getActivity() instanceof HomeActivity) {
                            ((HomeActivity) getActivity()).switchToMyRidesTab();
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (binding == null) return;
                        binding.btnPublishRide.setEnabled(true);
                        showError(message);
                    }
                }
        );
    }

    private void resetForm() {
        binding.etPubDepart.setText("");
        binding.etPubArrivee.setText("");
        binding.etPubPickupPoint.setText("");
        binding.etPubDropoffPoint.setText("");
        binding.etPubPrix.setText("");
        binding.etPubPlaces.setText("3");
        binding.switchPubRecurrent.setChecked(false);
        selectedDays.clear();
        setupRecurringDays();
        originLat = originLng = destLat = destLng = null;
        computedDistanceText = computedDurationText = "";
        binding.pubMapWrapper.setVisibility(View.GONE);
    }

    private void showError(String msg) {
        binding.tvPubError.setText(msg);
        binding.tvPubError.setVisibility(View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
