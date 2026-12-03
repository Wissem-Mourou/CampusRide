package fm.mrc.campusride;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MyBookingsActivity extends AppCompatActivity {

    private LinearLayout layoutDemandes;
    private int idUtilisateur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_bookings);

        layoutDemandes = findViewById(R.id.layoutDemandes);

        idUtilisateur = getIntent().getIntExtra("id_utilisateur", -1);

        if (idUtilisateur == -1) {
            Toast.makeText(this, "Utilisateur introuvable",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        chargerDemandes();
    }

    private void chargerDemandes() {

        layoutDemandes.removeAllViews();

        ApiClient.getService().mesDemandes(idUtilisateur)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(Call<JsonObject> call,
                                           Response<JsonObject> response) {

                        if (!response.isSuccessful() || response.body() == null) {
                            afficherMessage("Erreur de récupération des réservations");
                            return;
                        }

                        JsonObject resultat = response.body();

                        if (!resultat.get("success").getAsBoolean()) {
                            afficherMessage(resultat.get("message").getAsString());
                            return;
                        }

                        JsonArray demandes =
                                resultat.getAsJsonArray("demandes");

                        if (demandes == null || demandes.size() == 0) {
                            afficherMessage("Aucune réservation trouvée");
                            return;
                        }

                        for (JsonElement element : demandes) {
                            afficherDemande(element.getAsJsonObject());
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {
                        afficherMessage("Erreur de connexion au serveur");
                    }
                });
    }



    private void afficherDemande(JsonObject demande) {

        int idTrajet = demande.get("id_trajet").getAsInt();
        int idConducteur = demande.get("id_conducteur").getAsInt();

        String depart = demande.get("ville_depart").getAsString();
        String arrivee = demande.get("ville_arrivee").getAsString();

        String date = demande.get("date_trajet").getAsString();
        String heure = demande.get("heure_depart").getAsString();

        String conducteur =
                demande.get("prenom").getAsString() + " "
                        + demande.get("nom").getAsString();

        String statutDemande =
                demande.get("statut_demande").getAsString();

        String statutTrajet =
                demande.get("statut_trajet").getAsString();

        int nbPlaces = demande.get("nb_places").getAsInt();
        String prix = demande.get("prix").getAsString();

        // Conteneur de la réservation
        LinearLayout carte = new LinearLayout(this);
        carte.setOrientation(LinearLayout.VERTICAL);
        carte.setPadding(20, 20, 20, 20);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(8, 8, 8, 20);
        carte.setLayoutParams(params);

        // Titre
        TextView titre = new TextView(this);
        titre.setText(depart + " → " + arrivee);
        titre.setTextSize(20);
        titre.setGravity(Gravity.CENTER);
        titre.setPadding(0, 0, 0, 12);

        // Informations
        TextView informations = new TextView(this);

        informations.setText(
                "Conducteur : " + conducteur +
                        "\nDate : " + date +
                        "\nHeure : " + heure +
                        "\nNombre de places : " + nbPlaces +
                        "\nPrix : " + prix + " DT" +
                        "\nStatut réservation : " + statutDemande +
                        "\nStatut trajet : " + statutTrajet
        );

        informations.setTextSize(16);

        carte.addView(titre);
        carte.addView(informations);

        layoutDemandes.addView(carte);
    }


    private void afficherMessage(String message) {

        TextView texte = new TextView(this);

        texte.setText(message);
        texte.setTextSize(17);
        texte.setGravity(Gravity.CENTER);
        texte.setPadding(20, 30, 20, 30);

        layoutDemandes.removeAllViews();
        layoutDemandes.addView(texte);
    }
}
