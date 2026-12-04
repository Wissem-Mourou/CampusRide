package fm.mrc.campusride.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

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
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.databinding.ActivityDetailBinding;
import fm.mrc.campusride.model.PassengerBooking;
import fm.mrc.campusride.model.Ride;
import fm.mrc.campusride.model.RideRating;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.CampusUtils;
import fm.mrc.campusride.service.FirebaseRepository;
import fm.mrc.campusride.service.MapsRoutesHelper;
import fm.mrc.campusride.ui.adapter.RatingAdapter;

public class DetailActivity extends AppCompatActivity implements OnMapReadyCallback {

    public static final String EXTRA_RIDE_ID = "extra_ride_id";

    private ActivityDetailBinding binding;
    private FirebaseRepository repo;
    private String rideId;
    private UserProfile currentUser;
    private Ride currentRide;
    private List<RideRating> currentRatings = new ArrayList<>();
    private RatingAdapter ratingAdapter;

    private GoogleMap googleMap;
    private Polyline routePolyline;
    private String lastRouteKey = "";

    private ListenerRegistration rideReg;
    private ListenerRegistration ratingsReg;
    private ListenerRegistration bookingsReg;
    private boolean isAcceptedPassenger = false;
    private String myBookingStatus = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        rideId = getIntent().getStringExtra(EXTRA_RIDE_ID);
        currentUser = (UserProfile) getIntent().getSerializableExtra(HomeActivity.EXTRA_USER);
        if (rideId == null || rideId.isEmpty() || currentUser == null) {
            finish();
            return;
        }

        repo = FirebaseRepository.getInstance(this);
        binding.btnDetailBack.setOnClickListener(v -> finish());

        ratingAdapter = new RatingAdapter();
        binding.rvDetailRatings.setLayoutManager(new LinearLayoutManager(this));
        binding.rvDetailRatings.setAdapter(ratingAdapter);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.detailMapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        binding.btnSendBooking.setOnClickListener(v -> submitBooking());
        binding.btnOpenCoordination.setOnClickListener(v -> openCoordination());

        subscribeData();
    }

    private void subscribeData() {
        rideReg = repo.subscribeRideById(rideId, ride -> {
            if (isFinishing() || isDestroyed()) return;
            if (ride == null) {
                Toast.makeText(this, "Trajet introuvable.", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            boolean firstLoad = currentRide == null;
            currentRide = ride;
            bindRide(ride);
            if (firstLoad) {
                subscribeDriverInfo(ride.idConducteur);
            }
            renderMapRoute();
        });

        bookingsReg = repo.subscribePassengerBookings(currentUser.uid, list -> {
            isAcceptedPassenger = false;
            myBookingStatus = "";
            if (list != null) {
                for (PassengerBooking b : list) {
                    if (rideId.equals(b.idTrajet)) {
                        myBookingStatus = b.statutDemande;
                        isAcceptedPassenger = "acceptee".equals(b.statutDemande);
                        break;
                    }
                }
            }
            if (currentRide != null) {
                updateBookingSection(currentRide);
            }
        });
    }

    private void subscribeDriverInfo(String driverUid) {
        repo.getDriverPublicProfile(driverUid, driver -> {
            if (driver != null && !isFinishing()) {
                binding.tvDetailUniVerified.setVisibility(driver.isUniversityVerified ? View.VISIBLE : View.GONE);
            }
        });
        ratingsReg = repo.subscribeDriverRatings(driverUid, ratings -> {
            currentRatings = ratings != null ? ratings : new ArrayList<>();
            ratingAdapter.submitList(currentRatings);
            binding.tvNoRatings.setVisibility(currentRatings.isEmpty() ? View.VISIBLE : View.GONE);
            String fallback = currentRide != null ? currentRide.conducteurNote : "Nouveau conducteur";
            binding.tvDetailDriverRating.setText(CampusUtils.computeDriverRatingSummary(currentRatings, fallback));
        });
    }

    private void bindRide(Ride r) {
        binding.tvDetailRouteTitle.setText(r.villeDepart + " → " + r.villeArrivee);
        binding.tvDetailPrice.setText(r.prix + " DT");
        binding.tvDetailStatusBadge.setText(CampusUtils.formatRideStatusLabel(r.statut));
        binding.tvDetailStatusBadge.setTextColor(CampusUtils.formatRideStatusColor(this, r.statut));
        binding.tvDetailSchedule.setText(r.dateTrajet + " à " + r.heureDepart);

        StringBuilder pts = new StringBuilder();
        if (!r.pickupPoint.isEmpty()) pts.append("Départ : ").append(r.pickupPoint);
        if (!r.dropoffPoint.isEmpty()) {
            if (pts.length() > 0) pts.append("\n");
            pts.append("Arrivée : ").append(r.dropoffPoint);
        }
        binding.tvDetailPickupDropoff.setText(pts.toString());
        binding.tvDetailPickupDropoff.setVisibility(pts.length() > 0 ? View.VISIBLE : View.GONE);

        if (r.estRecurrent && !r.joursRecurrence.isEmpty()) {
            binding.tvDetailRecurrent.setVisibility(View.VISIBLE);
            binding.tvDetailRecurrent.setText("Trajet hebdomadaire : " + String.join(", ", r.joursRecurrence));
        } else {
            binding.tvDetailRecurrent.setVisibility(View.GONE);
        }

        String init = "";
        if (!r.conducteurPrenom.isEmpty()) init += r.conducteurPrenom.substring(0, 1).toUpperCase();
        if (!r.conducteurNom.isEmpty()) init += r.conducteurNom.substring(0, 1).toUpperCase();
        binding.tvDetailDriverInitials.setText(init.isEmpty() ? "CD" : init);
        binding.tvDetailDriverName.setText((r.conducteurPrenom + " " + r.conducteurNom).trim());
        binding.tvDetailDriverRating.setText(CampusUtils.computeDriverRatingSummary(currentRatings, r.conducteurNote));

        if (r.distanceText != null && r.durationText != null) {
            binding.tvDetailMapMetrics.setText("Distance estimée : " + r.distanceText + " · Durée : " + r.durationText);
        }

        updateBookingSection(r);
    }

    private void updateBookingSection(Ride r) {
        binding.tvDetailSeatsAvail.setText(r.placesDisponibles + " / " + r.placesTotales + " place(s) disponible(s)");

        boolean isOwnRide = currentUser.uid.equals(r.idConducteur);
        boolean canBook = !isOwnRide
                && "ouvert".equals(r.statut)
                && r.placesDisponibles > 0
                && (myBookingStatus.isEmpty() || "annulee_passager".equals(myBookingStatus));

        if (canBook) {
            binding.bookingFormGroup.setVisibility(View.VISIBLE);
            List<Integer> seatOpts = new ArrayList<>();
            for (int i = 1; i <= r.placesDisponibles; i++) seatOpts.add(i);
            ArrayAdapter<Integer> spAdapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_spinner_item, seatOpts);
            spAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            binding.spinnerBookingSeats.setAdapter(spAdapter);
        } else {
            binding.bookingFormGroup.setVisibility(View.GONE);
        }

        if (isOwnRide) {
            binding.tvBookingFeedback.setVisibility(View.VISIBLE);
            binding.tvBookingFeedback.setTextColor(ContextCompat.getColor(this, R.color.cr_text_muted));
            binding.tvBookingFeedback.setText("Vous êtes le conducteur de ce trajet.");
        } else if (!myBookingStatus.isEmpty() && !"annulee_passager".equals(myBookingStatus)) {
            binding.tvBookingFeedback.setVisibility(View.VISIBLE);
            binding.tvBookingFeedback.setTextColor(CampusUtils.formatBookingStatusColor(this, myBookingStatus));
            binding.tvBookingFeedback.setText("Statut de votre demande : "
                    + CampusUtils.formatBookingStatusLabel(myBookingStatus));
        } else {
            binding.tvBookingFeedback.setVisibility(View.GONE);
        }

        binding.btnOpenCoordination.setVisibility(isAcceptedPassenger ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;
        map.getUiSettings().setZoomControlsEnabled(true);
        renderMapRoute();
    }

    private void renderMapRoute() {
        if (currentRide == null) return;
        LatLng origin = CampusUtils.resolveCoords(
                currentRide.villeDepart, currentRide.pickupPoint, currentRide.originLat, currentRide.originLng);
        LatLng dest = CampusUtils.resolveCoords(
                currentRide.villeArrivee, currentRide.dropoffPoint, currentRide.destinationLat, currentRide.destinationLng);

        if (origin == null || dest == null) {
            binding.detailMapWrapper.setVisibility(View.GONE);
            return;
        }
        binding.detailMapWrapper.setVisibility(View.VISIBLE);
        if (googleMap == null) return;

        String key = origin.latitude + "," + origin.longitude + "->" + dest.latitude + "," + dest.longitude;
        if (key.equals(lastRouteKey)) return;
        lastRouteKey = key;

        googleMap.clear();
        googleMap.addMarker(new MarkerOptions()
                .position(origin)
                .title(currentRide.pickupPoint.isEmpty() ? currentRide.villeDepart : currentRide.pickupPoint)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
        googleMap.addMarker(new MarkerOptions()
                .position(dest)
                .title(currentRide.dropoffPoint.isEmpty() ? currentRide.villeArrivee : currentRide.dropoffPoint)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));

        LatLngBounds bounds = new LatLngBounds.Builder().include(origin).include(dest).build();
        googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 80));

        MapsRoutesHelper.computeDrivingRoute(origin, dest, new MapsRoutesHelper.RouteCallback() {
            @Override
            public void onSuccess(MapsRoutesHelper.RouteResult result) {
                if (isFinishing() || googleMap == null) return;
                if (routePolyline != null) routePolyline.remove();
                if (result.path != null && !result.path.isEmpty()) {
                    routePolyline = googleMap.addPolyline(new PolylineOptions()
                            .addAll(result.path)
                            .width(10f)
                            .color(ContextCompat.getColor(DetailActivity.this, R.color.cr_primary)));
                }
                binding.tvDetailMapMetrics.setText("Distance estimée : " + result.distanceText + " · Durée : " + result.durationText);
            }

            @Override
            public void onUnavailable() {
                if (!isFinishing() && binding.tvDetailMapMetrics.getText().toString().isEmpty()) {
                    binding.tvDetailMapMetrics.setText("Aperçu des points de départ et d'arrivée");
                }
            }
        });
    }

    private void submitBooking() {
        if (currentRide == null || binding.spinnerBookingSeats.getSelectedItem() == null) return;
        int seats = (Integer) binding.spinnerBookingSeats.getSelectedItem();
        binding.btnSendBooking.setEnabled(false);

        repo.sendBookingRequest(currentUser, currentRide, seats, (success, message) -> {
            if (isFinishing()) return;
            binding.btnSendBooking.setEnabled(true);
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });
    }

    private void openCoordination() {
        if (currentRide == null) return;
        Intent i = new Intent(this, CoordinationActivity.class);
        i.putExtra(CoordinationActivity.EXTRA_RIDE, currentRide);
        i.putExtra(CoordinationActivity.EXTRA_OTHER_UID, currentRide.idConducteur);
        i.putExtra(CoordinationActivity.EXTRA_OTHER_NAME,
                (currentRide.conducteurPrenom + " " + currentRide.conducteurNom).trim());
        i.putExtra(HomeActivity.EXTRA_USER, currentUser);
        startActivity(i);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (rideReg != null) rideReg.remove();
        if (ratingsReg != null) ratingsReg.remove();
        if (bookingsReg != null) bookingsReg.remove();
    }
}
