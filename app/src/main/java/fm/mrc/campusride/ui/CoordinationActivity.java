package fm.mrc.campusride.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;

import fm.mrc.campusride.databinding.ActivityCoordinationBinding;
import fm.mrc.campusride.model.Ride;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.FirebaseRepository;
import fm.mrc.campusride.ui.adapter.RideMessageAdapter;

public class CoordinationActivity extends AppCompatActivity {

    public static final String EXTRA_RIDE = "extra_ride";
    public static final String EXTRA_OTHER_UID = "extra_other_uid";
    public static final String EXTRA_OTHER_NAME = "extra_other_name";

    private ActivityCoordinationBinding binding;
    private FirebaseRepository repo;
    private Ride ride;
    private UserProfile currentUser;
    private RideMessageAdapter adapter;
    private ListenerRegistration msgReg;
    private String revealedPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCoordinationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ride = (Ride) getIntent().getSerializableExtra(EXTRA_RIDE);
        currentUser = (UserProfile) getIntent().getSerializableExtra(HomeActivity.EXTRA_USER);
        String otherUid = getIntent().getStringExtra(EXTRA_OTHER_UID);
        String otherName = getIntent().getStringExtra(EXTRA_OTHER_NAME);

        if (ride == null || currentUser == null || otherUid == null) {
            finish();
            return;
        }

        repo = FirebaseRepository.getInstance(this);
        binding.btnCoordBack.setOnClickListener(v -> finish());
        binding.tvCoordSubtitle.setText(ride.villeDepart + " → " + ride.villeArrivee + " · " + ride.dateTrajet);
        if (otherName != null && !otherName.isEmpty()) {
            binding.tvCoordContactLabel.setText("Contact : " + otherName);
        }

        repo.getCoordinationContact(ride.id, otherUid, phone -> {
            if (isFinishing()) return;
            if (phone != null && !phone.isEmpty()) {
                revealedPhone = phone;
                binding.tvCoordContactPhone.setText(phone);
                binding.btnCoordCall.setVisibility(View.VISIBLE);
            } else {
                binding.tvCoordContactPhone.setText("Numéro non renseigné");
                binding.btnCoordCall.setVisibility(View.GONE);
            }
        });

        binding.btnCoordCall.setOnClickListener(v -> {
            if (!revealedPhone.isEmpty()) {
                Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + revealedPhone));
                startActivity(dial);
            }
        });

        adapter = new RideMessageAdapter(currentUser.uid);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        binding.rvCoordMessages.setLayoutManager(lm);
        binding.rvCoordMessages.setAdapter(adapter);

        msgReg = repo.subscribeRideMessages(ride.id, list -> {
            if (isFinishing()) return;
            adapter.submitList(list);
            if (list != null && !list.isEmpty()) {
                binding.rvCoordMessages.scrollToPosition(list.size() - 1);
            }
        });

        binding.btnCoordSend.setOnClickListener(v -> sendMessage());
    }

    private void sendMessage() {
        String text = binding.etCoordMessage.getText().toString().trim();
        if (text.isEmpty()) return;
        binding.btnCoordSend.setEnabled(false);
        repo.sendRideMessage(ride.id, currentUser, text, (success, msg) -> {
            if (isFinishing()) return;
            binding.btnCoordSend.setEnabled(true);
            if (success) {
                binding.etCoordMessage.setText("");
            } else {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (msgReg != null) msgReg.remove();
    }
}
