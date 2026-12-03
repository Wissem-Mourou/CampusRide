package fm.mrc.campusride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PublishFragment extends Fragment {

    EditText depart, arrivee, date, heure, places, prix;
    Button btnPublier;

    ApiService apiService;
    int idConducteur;

    public PublishFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_publish,
                container,
                false
        );

        depart = view.findViewById(R.id.editDepart);
        arrivee = view.findViewById(R.id.editArrivee);
        date = view.findViewById(R.id.editDate);
        heure = view.findViewById(R.id.editHeure);
        places = view.findViewById(R.id.editPlaces);
        prix = view.findViewById(R.id.editPrix);
        btnPublier = view.findViewById(R.id.btnPublier);

        if (getArguments() != null) {
            idConducteur = getArguments().getInt("id_utilisateur", -1);
        }

        apiService = ApiClient.getService();

        btnPublier.setOnClickListener(v -> publier());

        return view;
    }

    private void publier() {

        String villeDepart = depart.getText().toString().trim();
        String villeArrivee = arrivee.getText().toString().trim();
        String dateTrajet = date.getText().toString().trim();
        String heureDepart = heure.getText().toString().trim();
        String nombrePlaces = places.getText().toString().trim();
        String prixTrajet = prix.getText().toString().trim();

        if (villeDepart.isEmpty() || villeArrivee.isEmpty()
                || dateTrajet.isEmpty() || heureDepart.isEmpty()
                || nombrePlaces.isEmpty() || prixTrajet.isEmpty()) {

            Toast.makeText(requireContext(),
                    "Veuillez remplir tous les champs",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (idConducteur == -1) {
            Toast.makeText(requireContext(),
                    "Utilisateur introuvable",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, String> data = new HashMap<>();
        data.put("id_conducteur", String.valueOf(idConducteur));
        data.put("depart", villeDepart);
        data.put("arrivee", villeArrivee);
        data.put("date", dateTrajet);
        data.put("heure", heureDepart);
        data.put("places", nombrePlaces);
        data.put("prix", prixTrajet);

        btnPublier.setEnabled(false);

        apiService.publierTrajet(data).enqueue(new Callback<JsonObject>() {

            @Override
            public void onResponse(
                    Call<JsonObject> call,
                    Response<JsonObject> response) {

                if (!isAdded()) return;

                btnPublier.setEnabled(true);

                if (response.isSuccessful() && response.body() != null) {

                    JsonObject resultat = response.body();

                    String message = resultat.has("message")
                            ? resultat.get("message").getAsString()
                            : "Réponse du serveur";

                    Toast.makeText(requireContext(),
                            message,
                            Toast.LENGTH_LONG).show();

                    if (resultat.has("success")
                            && resultat.get("success").getAsBoolean()) {

                        depart.setText("");
                        arrivee.setText("");
                        date.setText("");
                        heure.setText("");
                        places.setText("");
                        prix.setText("");
                    }

                } else {
                    Toast.makeText(requireContext(),
                            "Erreur lors de la publication",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {

                if (!isAdded()) return;

                btnPublier.setEnabled(true);

                Toast.makeText(requireContext(),
                        "Impossible de contacter le serveur",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}