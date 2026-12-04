package fm.mrc.campusride.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;

import fm.mrc.campusride.databinding.ActivityAdminBinding;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.FirebaseRepository;
import fm.mrc.campusride.ui.adapter.AdminUserAdapter;

public class AdminActivity extends AppCompatActivity {

    private ActivityAdminBinding binding;
    private FirebaseRepository repo;
    private AdminUserAdapter adapter;
    private ListenerRegistration reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        UserProfile currentUser = (UserProfile) getIntent().getSerializableExtra(HomeActivity.EXTRA_USER);
        if (currentUser == null || !currentUser.isAdmin()) {
            finish();
            return;
        }

        repo = FirebaseRepository.getInstance(this);
        binding.btnAdminBack.setOnClickListener(v -> finish());
        binding.btnGoAdminRides.setOnClickListener(v -> {
            Intent i = new Intent(this, AdminRidesActivity.class);
            i.putExtra(HomeActivity.EXTRA_USER, currentUser);
            startActivity(i);
            finish();
        });

        adapter = new AdminUserAdapter(currentUser.uid, (row, nextStatus) ->
                repo.adminUpdateUserStatus(row.uid, nextStatus, (success, msg) ->
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()));

        binding.rvAdminUsers.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAdminUsers.setAdapter(adapter);

        reg = repo.adminSubscribeUsers(list -> {
            if (!isFinishing()) adapter.submitList(list);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (reg != null) reg.remove();
    }
}
