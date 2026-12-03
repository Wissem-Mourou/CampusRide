package fm.mrc.campusride;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminActivity extends AppCompatActivity {

    private int idAdmin;
    private LinearLayout layoutUtilisateurs;
    private Button btnModeration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        idAdmin = getIntent().getIntExtra("id_utilisateur", 0);

        layoutUtilisateurs = findViewById(R.id.layoutUtilisateurs);
        btnModeration = findViewById(R.id.btnModeration);

        // Accéder à la modération des trajets
        btnModeration.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminActivity.this,
                    AdminRidesActivity.class
            );

            intent.putExtra("id_utilisateur", idAdmin);
            startActivity(intent);
        });

        chargerUtilisateurs();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (layoutUtilisateurs != null) {
            chargerUtilisateurs();
        }
    }

    // Récupérer les utilisateurs
    private void chargerUtilisateurs() {

        layoutUtilisateurs.removeAllViews();

        ApiClient.getService().adminUtilisateurs(idAdmin)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response) {

                        if (!response.isSuccessful() || response.body() == null) {
                            afficherMessage("Erreur serveur");
                            return;
                        }

                        JsonObject result = response.body();

                        if (!result.has("success")
                                || !result.get("success").getAsBoolean()) {

                            afficherMessage(result.has("message")
                                    ? result.get("message").getAsString()
                                    : "Erreur de récupération");

                            return;
                        }

                        JsonArray utilisateurs =
                                result.getAsJsonArray("utilisateurs");

                        if (utilisateurs == null || utilisateurs.size() == 0) {
                            afficherMessage("Aucun utilisateur trouvé.");
                            return;
                        }

                        for (int i = 0; i < utilisateurs.size(); i++) {

                            JsonObject user =
                                    utilisateurs.get(i).getAsJsonObject();

                            int id = user.get("id_utilisateur").getAsInt();

                            String nom = user.get("nom").getAsString();
                            String prenom = user.get("prenom").getAsString();
                            String email = user.get("email").getAsString();
                            String role = user.get("role").getAsString();
                            String statut = user.get("statut").getAsString();

                            afficherUtilisateur(
                                    id,
                                    nom,
                                    prenom,
                                    email,
                                    role,
                                    statut
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<JsonObject> call,
                            Throwable t) {

                        afficherMessage("Impossible de contacter le serveur.");
                    }
                });
    }

    // Afficher un utilisateur
    private void afficherUtilisateur(
            int id,
            String nom,
            String prenom,
            String email,
            String role,
            String statut) {

        LinearLayout carte = new LinearLayout(this);
        carte.setOrientation(LinearLayout.VERTICAL);
        carte.setPadding(20, 20, 20, 20);

        TextView informations = new TextView(this);

        informations.setText(
                "Utilisateur #" + id +
                        "\nNom : " + nom +
                        "\nPrénom : " + prenom +
                        "\nEmail : " + email +
                        "\nRôle : " + role +
                        "\nStatut : " + statut
        );

        informations.setTextSize(16);

        carte.addView(informations);

        // Ne pas modifier le compte administrateur
        if (id != idAdmin && role.equals("etudiant")) {

            Button btnStatut = new Button(this);

            if (statut.equals("actif")) {
                btnStatut.setText("Suspendre");
                btnStatut.setOnClickListener(v ->
                        confirmerChangementStatut(id, "suspendu")
                );

            } else {
                btnStatut.setText("Réactiver");
                btnStatut.setOnClickListener(v ->
                        confirmerChangementStatut(id, "actif")
                );
            }

            carte.addView(btnStatut);
        }

        layoutUtilisateurs.addView(carte);

        View separateur = new View(this);
        separateur.setBackgroundColor(0xFFCCCCCC);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        2
                );

        params.setMargins(0, 15, 0, 15);

        separateur.setLayoutParams(params);
        layoutUtilisateurs.addView(separateur);
    }

    // Confirmer la suspension ou la réactivation
    private void confirmerChangementStatut(
            int idUtilisateur,
            String nouveauStatut) {

        String message = nouveauStatut.equals("suspendu")
                ? "Voulez-vous suspendre cet utilisateur ?"
                : "Voulez-vous réactiver cet utilisateur ?";

        new AlertDialog.Builder(this)
                .setTitle("Gestion utilisateur")
                .setMessage(message)
                .setPositiveButton("Oui", (dialog, which) ->
                        modifierStatut(idUtilisateur, nouveauStatut))
                .setNegativeButton("Non", null)
                .show();
    }

    // Modifier le statut
    private void modifierStatut(
            int idUtilisateur,
            String nouveauStatut) {

        Map<String, String> data = new HashMap<>();

        data.put("id_admin", String.valueOf(idAdmin));
        data.put("id_utilisateur", String.valueOf(idUtilisateur));
        data.put("statut", nouveauStatut);

        ApiClient.getService().adminModifierStatut(data)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            JsonObject result = response.body();

                            String message = result.has("message")
                                    ? result.get("message").getAsString()
                                    : "Réponse du serveur";

                            Toast.makeText(
                                    AdminActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();

                            if (result.has("success")
                                    && result.get("success").getAsBoolean()) {
                                chargerUtilisateurs();
                            }

                        } else {
                            afficherMessage("Erreur serveur");
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<JsonObject> call,
                            Throwable t) {

                        afficherMessage("Erreur de connexion.");
                    }
                });
    }

    private void afficherMessage(String message) {

        Toast.makeText(
                AdminActivity.this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}