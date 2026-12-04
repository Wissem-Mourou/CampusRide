package fm.mrc.campusride.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseUser;

import fm.mrc.campusride.databinding.ActivityMainBinding;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.FirebaseRepository;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private FirebaseRepository repo;
    private GoogleSignInClient googleSignInClient;

    private final ActivityResultLauncher<Intent> googleSignInLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    String idToken = account != null ? account.getIdToken() : null;
                    if (idToken == null || idToken.isEmpty()) {
                        showLoginError("Impossible de récupérer le jeton Google. Vérifiez google-services.json et SHA-1.");
                        return;
                    }
                    showLoading();
                    repo.signInWithGoogleToken(
                            idToken,
                            ok -> checkCurrentUser(),
                            this::showLoginError
                    );
                } catch (ApiException e) {
                    showLoginError("Connexion Google annulée ou indisponible (code " + e.getStatusCode() + ").");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repo = FirebaseRepository.getInstance(this);
        googleSignInClient = repo.buildGoogleSignInClient(this);

        binding.btnGoogleSignIn.setOnClickListener(v -> {
            binding.tvLoginError.setVisibility(View.GONE);
            googleSignInLauncher.launch(googleSignInClient.getSignInIntent());
        });

        binding.btnCompleteProfile.setOnClickListener(v -> submitOnboarding());

        binding.btnOnboardSignOut.setOnClickListener(v -> {
            repo.signOut(this);
            showLogin();
        });

        binding.btnSuspendedLogout.setOnClickListener(v -> {
            repo.signOut(this);
            showLogin();
        });

        checkCurrentUser();
    }

    private void checkCurrentUser() {
        FirebaseUser fbUser = repo.getCurrentFirebaseUser();
        if (fbUser == null) {
            showLogin();
            return;
        }
        showLoading();
        repo.fetchUserProfile(fbUser, profile -> {
            if (isFinishing() || isDestroyed()) return;
            if (profile == null) {
                showOnboarding(fbUser);
            } else if (profile.isSuspended()) {
                showSuspended();
            } else {
                openHome(profile);
            }
        }, this::showLoginError);
    }

    private void submitOnboarding() {
        FirebaseUser fbUser = repo.getCurrentFirebaseUser();
        if (fbUser == null) {
            showLogin();
            return;
        }
        String prenom = binding.etOnboardPrenom.getText().toString().trim();
        String nom = binding.etOnboardNom.getText().toString().trim();
        String tel = binding.etOnboardPhone.getText().toString().trim();

        if (prenom.isEmpty() || nom.isEmpty() || tel.length() < 4) {
            binding.tvOnboardError.setText("Veuillez saisir votre prénom, nom et un numéro de téléphone valide (min. 4 chiffres).");
            binding.tvOnboardError.setVisibility(View.VISIBLE);
            return;
        }

        binding.tvOnboardError.setVisibility(View.GONE);
        binding.btnCompleteProfile.setEnabled(false);

        repo.completeStudentProfile(fbUser, nom, prenom, tel,
                profile -> {
                    binding.btnCompleteProfile.setEnabled(true);
                    openHome(profile);
                },
                error -> {
                    binding.btnCompleteProfile.setEnabled(true);
                    binding.tvOnboardError.setText(error);
                    binding.tvOnboardError.setVisibility(View.VISIBLE);
                });
    }

    private void openHome(UserProfile profile) {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra(HomeActivity.EXTRA_USER, profile);
        startActivity(intent);
        finish();
    }

    private void showLoading() {
        binding.loadingPanel.setVisibility(View.VISIBLE);
        binding.loginPanel.setVisibility(View.GONE);
        binding.onboardingPanel.setVisibility(View.GONE);
        binding.suspendedPanel.setVisibility(View.GONE);
    }

    private void showLogin() {
        binding.loadingPanel.setVisibility(View.GONE);
        binding.loginPanel.setVisibility(View.VISIBLE);
        binding.onboardingPanel.setVisibility(View.GONE);
        binding.suspendedPanel.setVisibility(View.GONE);
    }

    private void showLoginError(String message) {
        showLogin();
        binding.tvLoginError.setText(message);
        binding.tvLoginError.setVisibility(View.VISIBLE);
    }

    private void showOnboarding(FirebaseUser fbUser) {
        binding.loadingPanel.setVisibility(View.GONE);
        binding.loginPanel.setVisibility(View.GONE);
        binding.onboardingPanel.setVisibility(View.VISIBLE);
        binding.suspendedPanel.setVisibility(View.GONE);
        binding.tvOnboardingEmail.setText(fbUser.getEmail() != null ? fbUser.getEmail() : "");

        String displayName = fbUser.getDisplayName() != null ? fbUser.getDisplayName().trim() : "";
        if (!displayName.isEmpty() && binding.etOnboardPrenom.getText().toString().isEmpty()) {
            String[] parts = displayName.split("\\s+", 2);
            binding.etOnboardPrenom.setText(parts[0]);
            if (parts.length > 1) {
                binding.etOnboardNom.setText(parts[1]);
            }
        }
    }

    private void showSuspended() {
        binding.loadingPanel.setVisibility(View.GONE);
        binding.loginPanel.setVisibility(View.GONE);
        binding.onboardingPanel.setVisibility(View.GONE);
        binding.suspendedPanel.setVisibility(View.VISIBLE);
    }
}
