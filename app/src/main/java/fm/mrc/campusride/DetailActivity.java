package fm.mrc.campusride;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonObject;
import com.google.gson.JsonElement;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetailActivity extends AppCompatActivity {

    TextView txtTrajet;
    EditText nbPlaces;
    Button btnReservation;

    int idTrajet;
    int idUtilisateur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        txtTrajet = findViewById(R.id.txtTrajet);
        nbPlaces = findViewById(R.id.nbPlaces);
        btnReservation = findViewById(R.id.btnReservation);

        idTrajet = getIntent().getIntExtra("id_trajet", -1);
        idUtilisateur = getIntent().getIntExtra("id_utilisateur", -1);

        if (idTrajet <= 0 || idUtilisateur <= 0) {
            Toast.makeText(this,
                    "Informations du trajet ou utilisateur manquantes",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        chargerDetail();

        btnReservation.setOnClickListener(v -> envoyerDemande());
    }

    private String lireChamp(JsonObject objet, String nom) {
        if (objet.has(nom) && !objet.get(nom).isJsonNull()) {
            return objet.get(nom).getAsString();
        }
        return "Non disponible";
    }

    private void chargerDetail() {

        ApiClient.getService().detailTrajet(idTrajet)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(Call<JsonObject> call,
                                           Response<JsonObject> response) {

                        if (isFinishing()) return;

                        if (!response.isSuccessful() || response.body() == null) {
                            Toast.makeText(DetailActivity.this,
                                    "Erreur serveur",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }

                        try {
                            JsonObject result = response.body();

                            if (!result.has("success")
                                    || !result.get("success").getAsBoolean()
                                    || !result.has("trajet")
                                    || !result.get("trajet").isJsonObject()) {

                                Toast.makeText(DetailActivity.this,
                                        "Trajet introuvable",
                                        Toast.LENGTH_SHORT).show();
                                return;
                            }

                            JsonObject t = result.getAsJsonObject("trajet");

                            String details =
                                    "Départ : " + lireChamp(t, "ville_depart")
                                            + "\nArrivée : " + lireChamp(t, "ville_arrivee")
                                            + "\nDate : " + lireChamp(t, "date_trajet")
                                            + "\nHeure : " + lireChamp(t, "heure_depart")
                                            + "\nPrix : " + lireChamp(t, "prix") + " DT"
                                            + "\nPlaces disponibles : " + lireChamp(t, "places_disponibles")
                                            + "\nConducteur : " + lireChamp(t, "prenom")
                                            + " " + lireChamp(t, "nom")
                                            + "\nNote moyenne : " + lireChamp(t, "moyenne_notes");

                            txtTrajet.setText(details);

                            String statut = lireChamp(t, "statut");

                            if (statut.equals("complet")
                                    || statut.equals("termine")
                                    || statut.equals("annule")) {
                                btnReservation.setEnabled(false);
                            }

                        } catch (Exception e) {
                            Toast.makeText(DetailActivity.this,
                                    "Erreur dans les données du trajet",
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {
                        if (!isFinishing()) {
                            Toast.makeText(DetailActivity.this,
                                    "Impossible de contacter le serveur",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void envoyerDemande() {

        String nombre = nbPlaces.getText().toString().trim();

        int places;

        try {
            places = Integer.parseInt(nombre);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Nombre de places invalide",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (places <= 0) {
            Toast.makeText(this,
                    "Nombre de places invalide",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, String> data = new HashMap<>();

        data.put("id_trajet", String.valueOf(idTrajet));
        data.put("id_passager", String.valueOf(idUtilisateur));
        data.put("nb_places", String.valueOf(places));

        btnReservation.setEnabled(false);

        ApiClient.getService().envoyerDemande(data)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(Call<JsonObject> call,
                                           Response<JsonObject> response) {

                        btnReservation.setEnabled(true);

                        if (response.isSuccessful() && response.body() != null) {

                            JsonObject result = response.body();

                            String message = lireChamp(result, "message");

                            Toast.makeText(DetailActivity.this,
                                    message,
                                    Toast.LENGTH_LONG).show();

                            if (result.has("success")
                                    && result.get("success").getAsBoolean()) {
                                finish();
                            }

                        } else {
                            Toast.makeText(DetailActivity.this,
                                    "Erreur serveur : " + response.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {

                        btnReservation.setEnabled(true);

                        Toast.makeText(DetailActivity.this,
                                "Erreur de connexion",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}