package fm.mrc.campusride;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MyRidesFragment extends Fragment {

    private LinearLayout layoutTrajets;
    private int idUtilisateur;

    public MyRidesFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_my_rides,
                container,
                false
        );

        layoutTrajets = view.findViewById(R.id.layoutTrajets);

        if (getArguments() != null) {
            idUtilisateur = getArguments().getInt("id_utilisateur", -1);
        }

        if (idUtilisateur == -1) {
            afficherMessage("Utilisateur introuvable");
        }

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();

        if (layoutTrajets != null && idUtilisateur != -1) {
            chargerTrajets();
        }
    }

    private void chargerTrajets() {

        if (!isAdded()) return;

        layoutTrajets.removeAllViews();

        ApiClient.getService().mesTrajets(idUtilisateur)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response) {

                        if (!isAdded()) return;

                        if (!response.isSuccessful() || response.body() == null) {
                            afficherMessage("Erreur de récupération des trajets");
                            return;
                        }

                        JsonObject resultat = response.body();

                        if (!resultat.has("success")
                                || !resultat.get("success").getAsBoolean()) {

                            String message = resultat.has("message")
                                    ? resultat.get("message").getAsString()
                                    : "Erreur de récupération";

                            afficherMessage(message);
                            return;
                        }

                        JsonArray trajets = resultat.getAsJsonArray("trajets");

                        if (trajets == null || trajets.size() == 0) {
                            afficherMessage("Vous n'avez publié aucun trajet");
                            return;
                        }

                        for (JsonElement element : trajets) {
                            afficherTrajet(element.getAsJsonObject());
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {
                        if (isAdded()) {
                            afficherMessage("Erreur de connexion au serveur");
                        }
                    }
                });
    }

    private void afficherTrajet(JsonObject trajet) {

        int idTrajet = trajet.get("id_trajet").getAsInt();

        String depart = trajet.get("ville_depart").getAsString();
        String arrivee = trajet.get("ville_arrivee").getAsString();
        String date = trajet.get("date_trajet").getAsString();
        String heure = trajet.get("heure_depart").getAsString();
        String statut = trajet.get("statut").getAsString();

        int placesTotales = trajet.get("places_totales").getAsInt();
        int placesDisponibles = trajet.get("places_disponibles").getAsInt();

        String prix = trajet.get("prix").getAsString();

        LinearLayout layoutTrajet = new LinearLayout(requireContext());
        layoutTrajet.setOrientation(LinearLayout.VERTICAL);
        layoutTrajet.setPadding(20, 20, 20, 20);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );

        params.setMargins(10, 10, 10, 20);
        layoutTrajet.setLayoutParams(params);
        layoutTrajet.setBackgroundColor(0xFFFFFFFF);

        TextView titre = new TextView(requireContext());
        titre.setText(depart + " → " + arrivee);
        titre.setTextSize(20);
        titre.setGravity(Gravity.CENTER);

        TextView informations = new TextView(requireContext());
        informations.setText(
                "\nDate : " + date +
                        "\nHeure : " + heure +
                        "\nPlaces totales : " + placesTotales +
                        "\nPlaces disponibles : " + placesDisponibles +
                        "\nPrix : " + prix + " DT" +
                        "\nStatut : " + statut
        );
        informations.setTextSize(16);

        layoutTrajet.addView(titre);
        layoutTrajet.addView(informations);

        // Modifier et annuler un trajet ouvert
        if ("ouvert".equals(statut)) {

            Button btnModifier = new Button(requireContext());
            btnModifier.setText("Modifier le trajet");

            btnModifier.setOnClickListener(v -> {

                Intent intent = new Intent(
                        requireActivity(),
                        EditRideActivity.class
                );

                intent.putExtra("id_trajet", idTrajet);
                intent.putExtra("id_utilisateur", idUtilisateur);
                intent.putExtra("depart", depart);
                intent.putExtra("arrivee", arrivee);
                intent.putExtra("date", date);
                intent.putExtra("heure", heure);
                intent.putExtra("places_totales", placesTotales);
                intent.putExtra("prix", prix);

                startActivity(intent);
            });

            layoutTrajet.addView(btnModifier);

            Button btnAnnuler = new Button(requireContext());
            btnAnnuler.setText("Annuler le trajet");

            btnAnnuler.setOnClickListener(v ->
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Annuler le trajet")
                            .setMessage("Voulez-vous vraiment annuler ce trajet ?")
                            .setPositiveButton("Oui", (dialog, which) ->
                                    annulerTrajet(idTrajet))
                            .setNegativeButton("Non", null)
                            .show()
            );

            layoutTrajet.addView(btnAnnuler);
        }

        // Terminer un trajet ouvert ou complet
        if ("ouvert".equals(statut) || "complet".equals(statut)) {

            Button btnTerminer = new Button(requireContext());
            btnTerminer.setText("Terminer le trajet");

            btnTerminer.setOnClickListener(v ->
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Terminer le trajet")
                            .setMessage("Voulez-vous vraiment terminer ce trajet ?")
                            .setPositiveButton("Oui", (dialog, which) ->
                                    terminerTrajet(idTrajet))
                            .setNegativeButton("Non", null)
                            .show()
            );

            layoutTrajet.addView(btnTerminer);
        }

        // Afficher les demandes de réservation
        JsonArray demandes = trajet.getAsJsonArray("demandes");

        if (demandes != null && demandes.size() > 0) {

            TextView titreDemandes = new TextView(requireContext());
            titreDemandes.setText("\nDemandes de réservation :");
            titreDemandes.setTextSize(17);

            layoutTrajet.addView(titreDemandes);

            for (JsonElement element : demandes) {

                JsonObject demande = element.getAsJsonObject();

                int idDemande = demande.get("id_demande").getAsInt();

                String nom = demande.get("nom").getAsString();
                String prenom = demande.get("prenom").getAsString();

                int nbPlaces = demande.get("nb_places").getAsInt();

                String statutDemande = demande.get("statut").getAsString();

                TextView infoDemande = new TextView(requireContext());

                infoDemande.setText(
                        "\nPassager : " + prenom + " " + nom +
                                "\nNombre de places : " + nbPlaces +
                                "\nStatut : " + statutDemande
                );

                infoDemande.setTextSize(15);
                layoutTrajet.addView(infoDemande);

                if ("en_attente".equals(statutDemande)
                        && "ouvert".equals(statut)) {

                    Button btnAccepter = new Button(requireContext());
                    btnAccepter.setText("Accepter");

                    btnAccepter.setOnClickListener(v ->
                            repondreDemande(idDemande, "acceptee")
                    );

                    Button btnRefuser = new Button(requireContext());
                    btnRefuser.setText("Refuser");

                    btnRefuser.setOnClickListener(v ->
                            repondreDemande(idDemande, "refusee")
                    );

                    layoutTrajet.addView(btnAccepter);
                    layoutTrajet.addView(btnRefuser);
                }
            }
        }

        layoutTrajets.addView(layoutTrajet);
    }

    // Terminer un trajet
    private void terminerTrajet(int idTrajet) {

        ApiClient.getService()
                .terminerTrajet(idTrajet, idUtilisateur)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response) {

                        if (!isAdded()) return;

                        if (response.isSuccessful() && response.body() != null) {

                            JsonObject resultat = response.body();

                            String message = resultat.has("message")
                                    ? resultat.get("message").getAsString()
                                    : "Opération terminée";

                            Toast.makeText(
                                    requireContext(),
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();

                            if (resultat.has("success")
                                    && resultat.get("success").getAsBoolean()) {
                                chargerTrajets();
                            }

                        } else {

                            String erreur = "Erreur HTTP : " + response.code();

                            try {
                                if (response.errorBody() != null) {
                                    erreur += "\n" + response.errorBody().string();
                                }
                            } catch (Exception e) {
                                erreur += "\nImpossible de lire la réponse";
                            }

                            Toast.makeText(
                                    requireContext(),
                                    erreur,
                                    Toast.LENGTH_LONG
                            ).show();

                            android.util.Log.e("CAMPUSRIDE", erreur);
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {

                        if (isAdded()) {
                            Toast.makeText(
                                    requireContext(),
                                    "Erreur : " + t.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
                });
    }

    // Accepter ou refuser une demande
    private void repondreDemande(int idDemande, String decision) {

        Map<String, String> data = new HashMap<>();

        data.put("id_demande", String.valueOf(idDemande));
        data.put("id_conducteur", String.valueOf(idUtilisateur));
        data.put("decision", decision);

        ApiClient.getService().repondreDemande(data)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response) {

                        if (!isAdded()) return;

                        if (response.isSuccessful() && response.body() != null) {

                            JsonObject resultat = response.body();

                            String message = resultat.has("message")
                                    ? resultat.get("message").getAsString()
                                    : "Opération terminée";

                            Toast.makeText(
                                    requireContext(),
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();

                            if (resultat.has("success")
                                    && resultat.get("success").getAsBoolean()) {
                                chargerTrajets();
                            }

                        } else {
                            afficherMessage("Erreur lors du traitement");
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {
                        if (isAdded()) {
                            afficherMessage("Erreur de connexion au serveur");
                        }
                    }
                });
    }

    // Annuler un trajet
    private void annulerTrajet(int idTrajet) {

        Map<String, String> data = new HashMap<>();

        data.put("id_trajet", String.valueOf(idTrajet));
        data.put("id_conducteur", String.valueOf(idUtilisateur));

        ApiClient.getService().annulerTrajet(data)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response) {

                        if (!isAdded()) return;

                        if (response.isSuccessful() && response.body() != null) {

                            JsonObject resultat = response.body();

                            String message = resultat.has("message")
                                    ? resultat.get("message").getAsString()
                                    : "Opération terminée";

                            Toast.makeText(
                                    requireContext(),
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();

                            if (resultat.has("success")
                                    && resultat.get("success").getAsBoolean()) {
                                chargerTrajets();
                            }

                        } else {
                            afficherMessage("Erreur lors de l'annulation");
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {
                        if (isAdded()) {
                            afficherMessage("Erreur de connexion au serveur");
                        }
                    }
                });
    }

    private void afficherMessage(String message) {

        if (!isAdded() || layoutTrajets == null) return;

        TextView textView = new TextView(requireContext());

        textView.setText(message);
        textView.setTextSize(17);
        textView.setPadding(20, 30, 20, 30);
        textView.setGravity(Gravity.CENTER);

        layoutTrajets.removeAllViews();
        layoutTrajets.addView(textView);
    }
}