package fm.mrc.campusride;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

public class HomeActivity extends AppCompatActivity {

    int idUtilisateur;
    String prenom;
    String role;

    Button btnSearch, btnPublish, btnMyRides, btnProfile;
    Button btnMyBookings, btnNotifications, btnAdmin;
    TextView txtBienvenue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        idUtilisateur = getIntent().getIntExtra("id_utilisateur", -1);
        prenom = getIntent().getStringExtra("prenom");
        role = getIntent().getStringExtra("role");

        txtBienvenue = findViewById(R.id.txtBienvenue);

        btnSearch = findViewById(R.id.btnSearch);
        btnPublish = findViewById(R.id.btnPublish);
        btnMyRides = findViewById(R.id.btnMyRides);
        btnProfile = findViewById(R.id.btnProfile);

        btnMyBookings = findViewById(R.id.btnMyBookings);
        btnNotifications = findViewById(R.id.btnNotifications);
        btnAdmin = findViewById(R.id.btnAdmin);

        txtBienvenue.setText("Bienvenue " + prenom);

        // Afficher le bouton Admin uniquement pour l'administrateur
        if ("admin".equals(role)) {
            btnAdmin.setVisibility(View.VISIBLE);
        } else {
            btnAdmin.setVisibility(View.GONE);
        }

        // Fragment affiché au démarrage
        if (savedInstanceState == null) {
            updateNavSelection(btnSearch);
            afficherFragment(new SearchFragment());
        }

        // Navigation en bas
        btnSearch.setOnClickListener(v -> {
            updateNavSelection(btnSearch);
            afficherFragment(new SearchFragment());
        });

        btnPublish.setOnClickListener(v -> {
            updateNavSelection(btnPublish);
            afficherFragment(new PublishFragment());
        });

        btnMyRides.setOnClickListener(v -> {
            updateNavSelection(btnMyRides);
            afficherFragment(new MyRidesFragment());
        });

        btnProfile.setOnClickListener(v -> {
            updateNavSelection(btnProfile);
            afficherFragment(new ProfileFragment());
        });

        // Boutons du haut
        btnMyBookings.setOnClickListener(v -> {
            Intent intent = new Intent(this, MyBookingsActivity.class);
            intent.putExtra("id_utilisateur", idUtilisateur);
            startActivity(intent);
        });

        btnNotifications.setOnClickListener(v -> {
            Intent intent = new Intent(this, NotificationsActivity.class);
            intent.putExtra("id_utilisateur", idUtilisateur);
            startActivity(intent);
        });

        btnAdmin.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminActivity.class);
            intent.putExtra("id_utilisateur", idUtilisateur);
            startActivity(intent);
        });
    }

    private void updateNavSelection(Button selectedBtn) {
        if (btnSearch instanceof MaterialButton) {
            resetNavButton((MaterialButton) btnSearch);
            resetNavButton((MaterialButton) btnPublish);
            resetNavButton((MaterialButton) btnMyRides);
            resetNavButton((MaterialButton) btnProfile);

            highlightNavButton((MaterialButton) selectedBtn);
        }
    }

    private void resetNavButton(MaterialButton btn) {
        int colorSecondary = ContextCompat.getColor(this, R.color.text_secondary);
        btn.setTextColor(colorSecondary);
        btn.setIconTint(ColorStateList.valueOf(colorSecondary));
    }

    private void highlightNavButton(MaterialButton btn) {
        int colorPrimary = ContextCompat.getColor(this, R.color.primary);
        btn.setTextColor(colorPrimary);
        btn.setIconTint(ColorStateList.valueOf(colorPrimary));
    }

    private void afficherFragment(Fragment fragment) {

        Bundle bundle = new Bundle();
        bundle.putInt("id_utilisateur", idUtilisateur);

        fragment.setArguments(bundle);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
