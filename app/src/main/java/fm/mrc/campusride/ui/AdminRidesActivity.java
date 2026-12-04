package fm.mrc.campusride.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;

import fm.mrc.campusride.databinding.ActivityAdminRidesBinding;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.FirebaseRepository;
import fm.mrc.campusride.ui.adapter.AdminRideAdapter;

public class AdminRidesActivity extends AppCompatActivity {

    private ActivityAdminRidesBinding binding;
    private FirebaseRepository repo;
    private AdminRideAdapter adapter;
    private ListenerRegistration reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminRidesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        UserProfile currentUser = (UserProfile) getIntent().getSerializableExtra(HomeActivity.EXTRA_USER);
        if (currentUser == null || !currentUser.isAdmin()) {
            finish();
            return;
        }

        repo = FirebaseRepository.getInstance(this);
        binding.btnAdminRidesBack.setOnClickListener(v -> finish());
        binding.btnGoAdminUsers.setOnClickListener(v -> {
            Intent i = new Intent(this, AdminActivity.class);
            i.putExtra(HomeActivity.EXTRA_USER, currentUser);
            startActivity(i);
            finish();
        });

        adapter = new AdminRideAdapter(ride ->
                new AlertDialog.Builder(this)
                        .setTitle("Annuler ce trajet ?")
                        .setMessage("Le trajet " + ride.villeDepart + " → " + ride.villeArrivee
                                + " sera annulé et le conducteur ainsi que les passagers seront notifiés.")
                        .setPositiveButton("Annuler le trajet", (d, which) ->
                                repo.adminCancelRide(ride, (success, msg) ->
                                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()))
                        .setNegativeButton("Fermer", null)
                        .show());

        binding.rvAdminRides.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAdminRides.setAdapter(adapter);

        reg = repo.adminSubscribeRides(list -> {
            if (!isFinishing()) adapter.submitList(list);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (reg != null) reg.remove();
    }
}
