package fm.mrc.campusride;

import android.app.AlertDialog;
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

public class AdminRidesActivity extends AppCompatActivity {

    private int idAdmin;
    private LinearLayout layoutTrajets;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_rides);

        idAdmin = getIntent().getIntExtra("id_utilisateur", 0);

        layoutTrajets = findViewById(R.id.layoutTrajetsAdmin);

        chargerTrajets();
    }

    // Charger tous les trajets
    private void chargerTrajets() {

        layoutTrajets.removeAllViews();

        ApiClient.getService().adminTrajets(idAdmin)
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

                            afficherMessage(
                                    result.has("message")
                                            ? result.get("message").getAsString()
                                            : "Erreur de récupération"
                            );
                            return;
                        }

                        JsonArray trajets =
                                result.getAsJsonArray("trajets");

                        if (trajets == null || trajets.size() == 0) {
                            afficherMessage("Aucun trajet trouvé.");
                            return;
                        }

                        for (int i = 0; i < trajets.size(); i++) {

                            JsonObject trajet =
                                    trajets.get(i).getAsJsonObject();

                            int idTrajet =
                                    trajet.get("id_trajet").getAsInt();

                            String depart =
                                    trajet.get("ville_depart").getAsString();

                            String arrivee =
                                    trajet.get("ville_arrivee").getAsString();

                            String date =
                                    trajet.get("date_trajet").getAsString();

                            String heure =
                                    trajet.get("heure_depart").getAsString();

                            String nom =
                                    trajet.get("nom").getAsString();

                            String prenom =
                                    trajet.get("prenom").getAsString();

                            String statut =
                                    trajet.get("statut").getAsString();

                            afficherTrajet(
                                    idTrajet,
                                    depart,
                                    arrivee,
                                    date,
                                    heure,
                                    prenom + " " + nom,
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

    // Afficher un trajet
    private void afficherTrajet(
            int idTrajet,
            String depart,
            String arrivee,
            String date,
            String heure,
            String conducteur,
            String statut) {

        LinearLayout carte = new LinearLayout(this);
        carte.setOrientation(LinearLayout.VERTICAL);
        carte.setPadding(20, 20, 20, 20);

        TextView informations = new TextView(this);

        informations.setText(
                "Trajet #" + idTrajet +
                        "\nDépart : " + depart +
                        "\nArrivée : " + arrivee +
                        "\nDate : " + date +
                        "\nHeure : " + heure +
                        "\nConducteur : " + conducteur +
                        "\nStatut : " + statut
        );

        informations.setTextSize(16);

        carte.addView(informations);

        // Ne pas proposer l'annulation d'un trajet déjà terminé ou annulé
        if (!statut.equals("annule") && !statut.equals("termine")) {

            Button btnAnnuler = new Button(this);
            btnAnnuler.setText("Annuler le trajet");

            btnAnnuler.setOnClickListener(v ->
                    confirmerAnnulation(idTrajet)
            );

            carte.addView(btnAnnuler);
        }

        layoutTrajets.addView(carte);

        View separateur = new View(this);
        separateur.setBackgroundColor(0xFFCCCCCC);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        2
                );

        params.setMargins(0, 15, 0, 15);

        separateur.setLayoutParams(params);

        layoutTrajets.addView(separateur);
    }

    // Confirmation avant annulation
    private void confirmerAnnulation(int idTrajet) {

        new AlertDialog.Builder(this)
                .setTitle("Modération")
                .setMessage("Voulez-vous vraiment annuler ce trajet ?")
                .setPositiveButton("Oui", (dialog, which) ->
                        modererTrajet(idTrajet))
                .setNegativeButton("Non", null)
                .show();
    }

    // Envoyer la demande d'annulation au serveur
    private void modererTrajet(int idTrajet) {

        Map<String, String> data = new HashMap<>();

        data.put("id_admin", String.valueOf(idAdmin));
        data.put("id_trajet", String.valueOf(idTrajet));

        ApiClient.getService().adminModererTrajet(data)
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
                                    AdminRidesActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();

                            if (result.has("success")
                                    && result.get("success").getAsBoolean()) {
                                chargerTrajets();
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
                AdminRidesActivity.this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}