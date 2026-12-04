package fm.mrc.campusride.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;

import fm.mrc.campusride.databinding.ActivityNotificationsBinding;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.FirebaseRepository;
import fm.mrc.campusride.ui.adapter.NotificationAdapter;

public class NotificationsActivity extends AppCompatActivity {

    private ActivityNotificationsBinding binding;
    private FirebaseRepository repo;
    private NotificationAdapter adapter;
    private ListenerRegistration notifReg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        UserProfile user = (UserProfile) getIntent().getSerializableExtra(HomeActivity.EXTRA_USER);
        if (user == null) {
            finish();
            return;
        }

        repo = FirebaseRepository.getInstance(this);
        binding.btnNotifBack.setOnClickListener(v -> finish());

        adapter = new NotificationAdapter(item -> {
            if (!item.read) {
                repo.markNotificationRead(item.idNotification);
            }
        });
        binding.rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        binding.rvNotifications.setAdapter(adapter);

        notifReg = repo.subscribeNotifications(user.uid, list -> {
            if (isFinishing()) return;
            adapter.submitList(list);
            binding.emptyNotifPanel.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (notifReg != null) notifReg.remove();
    }
}
