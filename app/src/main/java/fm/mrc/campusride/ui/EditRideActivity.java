package fm.mrc.campusride.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.maps.model.LatLng;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import fm.mrc.campusride.R;
import fm.mrc.campusride.databinding.ActivityEditRideBinding;
import fm.mrc.campusride.model.Ride;
import fm.mrc.campusride.service.CampusUtils;
import fm.mrc.campusride.service.FirebaseRepository;

public class EditRideActivity extends AppCompatActivity {

    public static final String EXTRA_RIDE = "extra_ride";

    private ActivityEditRideBinding binding;
    private FirebaseRepository repo;
    private Ride ride;
    private Double originLat, originLng, destLat, destLng;
    private final Set<String> selectedDays = new LinkedHashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditRideBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ride = (Ride) getIntent().getSerializableExtra(EXTRA_RIDE);
        if (ride == null) {
            finish();
            return;
        }

        repo = FirebaseRepository.getInstance(this);
        binding.btnEditBack.setOnClickListener(v -> finish());

        originLat = ride.originLat;
        originLng = ride.originLng;
        destLat = ride.destinationLat;
        destLng = ride.destinationLng;
        if (ride.joursRecurrence != null) {
            selectedDays.addAll(ride.joursRecurrence);
        }

        binding.etEditDepart.setText(ride.villeDepart);
        binding.etEditPickupPoint.setText(ride.pickupPoint);
        binding.etEditArrivee.setText(ride.villeArrivee);
        binding.etEditDropoffPoint.setText(ride.dropoffPoint);
        binding.etEditDate.setText(ride.dateTrajet);
        binding.etEditHeure.setText(ride.heureDepart);
        binding.etEditPlaces.setText(String.valueOf(ride.placesTotales));
        binding.etEditPrix.setText(ride.prix);
        binding.switchEditRecurrent.setChecked(ride.estRecurrent);
        binding.editDaysScroll.setVisibility(ride.estRecurrent ? View.VISIBLE : View.GONE);

        binding.btnEditPickDepart.setOnClickListener(v ->
                PlacePickerBottomSheet.newInstance("Modifier le départ", (city, point, lat, lng) -> {
                    binding.etEditDepart.setText(city);
                    binding.etEditPickupPoint.setText(point);
                    originLat = lat;
                    originLng = lng;
                }).show(getSupportFragmentManager(), "edit_depart"));

        binding.btnEditPickArrivee.setOnClickListener(v ->
                PlacePickerBottomSheet.newInstance("Modifier l'arrivée", (city, point, lat, lng) -> {
                    binding.etEditArrivee.setText(city);
                    binding.etEditDropoffPoint.setText(point);
                    destLat = lat;
                    destLng = lng;
                }).show(getSupportFragmentManager(), "edit_arrivee"));

        binding.etEditDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (dp, y, m, d) ->
                    binding.etEditDate.setText(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)),
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        binding.etEditHeure.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, min) ->
                binding.etEditHeure.setText(String.format(Locale.US, "%02d:%02d", h, min)), 8, 0, true).show());

        setupRecurringDays();
        binding.switchEditRecurrent.setOnCheckedChangeListener((buttonView, isChecked) ->
                binding.editDaysScroll.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        binding.btnSaveEditRide.setOnClickListener(v -> saveChanges());
    }

    private void setupRecurringDays() {
        binding.editDaysContainer.removeAllViews();
        int padH = (int) (14 * getResources().getDisplayMetrics().density);
        int padV = (int) (8 * getResources().getDisplayMetrics().density);
        int marginEnd = (int) (8 * getResources().getDisplayMetrics().density);

        for (String day : CampusUtils.JOURS_SEMAINE) {
            TextView chip = new TextView(this);
            chip.setText(day);
            chip.setTextSize(13f);
            chip.setPadding(padH, padV, padH, padV);
            updateDayChipStyle(chip, selectedDays.contains(day));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(marginEnd);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                if (selectedDays.contains(day)) selectedDays.remove(day);
                else selectedDays.add(day);
                updateDayChipStyle(chip, selectedDays.contains(day));
            });
            binding.editDaysContainer.addView(chip);
        }
    }

    private void updateDayChipStyle(TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        chip.setTextColor(ContextCompat.getColor(this, selected ? R.color.cr_white : R.color.cr_navy));
    }

    private void saveChanges() {
        String dep = binding.etEditDepart.getText().toString().trim();
        String arr = binding.etEditArrivee.getText().toString().trim();
        String pickup = binding.etEditPickupPoint.getText().toString().trim();
        String dropoff = binding.etEditDropoffPoint.getText().toString().trim();
        String date = binding.etEditDate.getText().toString().trim();
        String heure = binding.etEditHeure.getText().toString().trim();
        String placesStr = binding.etEditPlaces.getText().toString().trim();
        String prix = binding.etEditPrix.getText().toString().trim();
        boolean recurrent = binding.switchEditRecurrent.isChecked();

        if (dep.isEmpty() || arr.isEmpty() || date.length() != 10 || heure.length() != 5 || prix.isEmpty()) {
            showError("Veuillez vérifier tous les champs obligatoires.");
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
            showError("Le nombre de places doit être entre 1 et 8.");
            return;
        }

        LatLng o = CampusUtils.resolveCoords(dep, pickup, originLat, originLng);
        LatLng d = CampusUtils.resolveCoords(arr, dropoff, destLat, destLng);

        binding.tvEditError.setVisibility(View.GONE);
        binding.btnSaveEditRide.setEnabled(false);

        repo.editRide(
                ride,
                dep,
                arr,
                pickup,
                dropoff,
                o != null ? o.latitude : null,
                o != null ? o.longitude : null,
                d != null ? d.latitude : null,
                d != null ? d.longitude : null,
                ride.distanceText,
                ride.durationText,
                date,
                heure,
                places,
                prix,
                recurrent,
                new ArrayList<>(selectedDays),
                (success, message) -> {
                    if (isFinishing()) return;
                    binding.btnSaveEditRide.setEnabled(true);
                    if (success) {
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        showError(message);
                    }
                }
        );
    }

    private void showError(String msg) {
        binding.tvEditError.setText(msg);
        binding.tvEditError.setVisibility(View.VISIBLE);
    }
}
