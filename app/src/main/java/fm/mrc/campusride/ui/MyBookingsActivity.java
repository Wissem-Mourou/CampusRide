package fm.mrc.campusride.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;

import fm.mrc.campusride.R;
import fm.mrc.campusride.databinding.ActivityMyBookingsBinding;
import fm.mrc.campusride.model.PassengerBooking;
import fm.mrc.campusride.model.Ride;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.FirebaseRepository;
import fm.mrc.campusride.ui.adapter.BookingAdapter;

public class MyBookingsActivity extends AppCompatActivity implements BookingAdapter.Listener {

    private ActivityMyBookingsBinding binding;
    private FirebaseRepository repo;
    private UserProfile currentUser;
    private BookingAdapter adapter;
    private ListenerRegistration bookingsReg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMyBookingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        currentUser = (UserProfile) getIntent().getSerializableExtra(HomeActivity.EXTRA_USER);
        if (currentUser == null) {
            finish();
            return;
        }

        repo = FirebaseRepository.getInstance(this);
        binding.btnBookingsBack.setOnClickListener(v -> finish());

        adapter = new BookingAdapter(this);
        binding.rvMyBookings.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMyBookings.setAdapter(adapter);

        bookingsReg = repo.subscribePassengerBookings(currentUser.uid, list -> {
            if (isFinishing()) return;
            adapter.submitList(list);
            binding.emptyBookingsPanel.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public void onOpenRide(PassengerBooking booking) {
        Intent i = new Intent(this, DetailActivity.class);
        i.putExtra(DetailActivity.EXTRA_RIDE_ID, booking.idTrajet);
        i.putExtra(HomeActivity.EXTRA_USER, currentUser);
        startActivity(i);
    }

    @Override
    public void onOpenCoordination(PassengerBooking booking) {
        Ride ride = new Ride();
        ride.id = booking.idTrajet;
        ride.idConducteur = booking.idConducteur;
        ride.conducteurNom = booking.nom;
        ride.conducteurPrenom = booking.prenom;
        ride.villeDepart = booking.villeDepart;
        ride.villeArrivee = booking.villeArrivee;
        ride.dateTrajet = booking.dateTrajet;
        ride.heureDepart = booking.heureDepart;

        Intent i = new Intent(this, CoordinationActivity.class);
        i.putExtra(CoordinationActivity.EXTRA_RIDE, ride);
        i.putExtra(CoordinationActivity.EXTRA_OTHER_UID, booking.idConducteur);
        i.putExtra(CoordinationActivity.EXTRA_OTHER_NAME, (booking.prenom + " " + booking.nom).trim());
        i.putExtra(HomeActivity.EXTRA_USER, currentUser);
        startActivity(i);
    }

    @Override
    public void onRateDriver(PassengerBooking booking) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_rate_driver, null);
        TextView tvTitle = dialogView.findViewById(R.id.tvRateDialogTitle);
        RatingBar ratingBar = dialogView.findViewById(R.id.ratingBarDriver);
        EditText etComment = dialogView.findViewById(R.id.etRateComment);
        tvTitle.setText("Noter " + booking.prenom + " " + booking.nom);

        new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Envoyer l'avis", (d, which) -> {
                    int stars = Math.max(1, Math.min(5, Math.round(ratingBar.getRating())));
                    String comment = etComment.getText().toString().trim();
                    repo.submitDriverRating(currentUser, booking, stars, comment, (success, msg) ->
                            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Fermer", null)
                .show();
    }

    @Override
    public void onCancelBooking(PassengerBooking booking) {
        new AlertDialog.Builder(this)
                .setTitle("Annuler la réservation ?")
                .setMessage("Voulez-vous annuler votre demande pour "
                        + booking.villeDepart + " → " + booking.villeArrivee + " ?")
                .setPositiveButton("Oui, annuler", (d, which) ->
                        repo.cancelPassengerBooking(currentUser, booking, (success, msg) ->
                                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()))
                .setNegativeButton("Non", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bookingsReg != null) bookingsReg.remove();
    }
}
