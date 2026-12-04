package fm.mrc.campusride.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.databinding.ActivityHomeBinding;
import fm.mrc.campusride.model.NotificationItem;
import fm.mrc.campusride.model.Ride;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.FirebaseRepository;

public class HomeActivity extends AppCompatActivity {

    public static final String EXTRA_USER = "extra_user";

    private ActivityHomeBinding binding;
    private FirebaseRepository repo;
    private UserProfile currentUser;

    private final List<Ride> openRidesCache = new ArrayList<>();
    private ListenerRegistration ridesReg;
    private ListenerRegistration notifReg;

    private final SearchFragment searchFragment = new SearchFragment();
    private final PublishFragment publishFragment = new PublishFragment();
    private final MyRidesFragment myRidesFragment = new MyRidesFragment();
    private final ProfileFragment profileFragment = new ProfileFragment();

    private final ActivityResultLauncher<Intent> aiLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    String dep = data.getStringExtra(AssistantAiActivity.RESULT_DEPART);
                    String arr = data.getStringExtra(AssistantAiActivity.RESULT_ARRIVEE);
                    String date = data.getStringExtra(AssistantAiActivity.RESULT_DATE);
                    binding.bottomNav.setSelectedItemId(R.id.nav_search);
                    searchFragment.applyExternalFilters(dep, arr, date);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        currentUser = (UserProfile) getIntent().getSerializableExtra(EXTRA_USER);
        if (currentUser == null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        repo = FirebaseRepository.getInstance(this);
        setupTopBar();
        setupBottomNav();
        startGlobalListeners();

        if (savedInstanceState == null) {
            showFragment(searchFragment);
        }
    }

    private void setupTopBar() {
        binding.btnTopAdmin.setVisibility(currentUser.isAdmin() ? View.VISIBLE : View.GONE);

        binding.btnTopBookings.setOnClickListener(v -> {
            Intent i = new Intent(this, MyBookingsActivity.class);
            i.putExtra(EXTRA_USER, currentUser);
            startActivity(i);
        });

        binding.btnTopNotifications.setOnClickListener(v -> {
            Intent i = new Intent(this, NotificationsActivity.class);
            i.putExtra(EXTRA_USER, currentUser);
            startActivity(i);
        });

        binding.btnTopAi.setOnClickListener(v -> openAssistantAi());

        binding.btnTopAdmin.setOnClickListener(v -> {
            Intent i = new Intent(this, AdminActivity.class);
            i.putExtra(EXTRA_USER, currentUser);
            startActivity(i);
        });

        binding.btnTopLogout.setOnClickListener(v -> performLogout());
    }

    private void setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_search) {
                showFragment(searchFragment);
                return true;
            } else if (id == R.id.nav_publish) {
                showFragment(publishFragment);
                return true;
            } else if (id == R.id.nav_my_rides) {
                showFragment(myRidesFragment);
                return true;
            } else if (id == R.id.nav_profile) {
                showFragment(profileFragment);
                return true;
            }
            return false;
        });
    }

    private void showFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void startGlobalListeners() {
        ridesReg = repo.subscribeOpenRides(rides -> {
            openRidesCache.clear();
            if (rides != null) openRidesCache.addAll(rides);
            if (searchFragment.isAdded()) {
                searchFragment.onOpenRidesUpdated(openRidesCache);
            }
        });

        notifReg = repo.subscribeNotifications(currentUser.uid, items -> {
            int unread = 0;
            if (items != null) {
                for (NotificationItem n : items) {
                    if (!n.read) unread++;
                }
            }
            if (unread > 0) {
                binding.tvNotifBadge.setVisibility(View.VISIBLE);
                binding.tvNotifBadge.setText(unread > 9 ? "9+" : String.valueOf(unread));
            } else {
                binding.tvNotifBadge.setVisibility(View.GONE);
            }
        });
    }

    public UserProfile getCurrentUser() {
        return currentUser;
    }

    public void updateCurrentUser(UserProfile updated) {
        this.currentUser = updated;
        binding.btnTopAdmin.setVisibility(updated.isAdmin() ? View.VISIBLE : View.GONE);
    }

    public List<Ride> getOpenRidesCache() {
        return new ArrayList<>(openRidesCache);
    }

    public void switchToMyRidesTab() {
        binding.bottomNav.setSelectedItemId(R.id.nav_my_rides);
    }

    public void openAssistantAi() {
        Intent i = new Intent(this, AssistantAiActivity.class);
        i.putExtra(EXTRA_USER, currentUser);
        i.putExtra(AssistantAiActivity.EXTRA_OPEN_RIDES, new ArrayList<>(openRidesCache));
        aiLauncher.launch(i);
    }

    public void performLogout() {
        repo.signOut(this);
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ridesReg != null) ridesReg.remove();
        if (notifReg != null) notifReg.remove();
    }
}
