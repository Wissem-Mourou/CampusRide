package fm.mrc.campusride;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchFragment extends Fragment {

    EditText editDepart, editArrivee, editDate;
    Button btnRechercher;
    ListView listTrajets;

    ArrayList<String> trajets = new ArrayList<>();
    ArrayList<Integer> idsTrajets = new ArrayList<>();

    ArrayAdapter<String> adapter;
    ApiService apiService;

    int idUtilisateur;

    public SearchFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_search,
                container,
                false
        );

        editDepart = view.findViewById(R.id.editDepart);
        editArrivee = view.findViewById(R.id.editArrivee);
        editDate = view.findViewById(R.id.editDate);

        btnRechercher = view.findViewById(R.id.btnRechercher);
        listTrajets = view.findViewById(R.id.listTrajets);

        if (getArguments() != null) {
            idUtilisateur = getArguments().getInt("id_utilisateur", -1);
        }

        apiService = ApiClient.getService();

        adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                trajets
        );

        listTrajets.setAdapter(adapter);

        btnRechercher.setOnClickListener(v -> rechercher());

        listTrajets.setOnItemClickListener((parent, itemView, position, id) -> {

            if (position >= idsTrajets.size()) {
                return;
            }

            Intent intent = new Intent(
                    requireActivity(),
                    DetailActivity.class
            );

            intent.putExtra("id_trajet", idsTrajets.get(position));
            intent.putExtra("id_utilisateur", idUtilisateur);

            startActivity(intent);
        });

        return view;
    }

    private void rechercher() {

        String depart = editDepart.getText().toString().trim();
        String arrivee = editArrivee.getText().toString().trim();
        String date = editDate.getText().toString().trim();

        if (depart.isEmpty() || arrivee.isEmpty() || date.isEmpty()) {
            Toast.makeText(requireContext(),
                    "Veuillez remplir tous les champs",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        trajets.clear();
        idsTrajets.clear();
        adapter.notifyDataSetChanged();

        btnRechercher.setEnabled(false);

        apiService.rechercherTrajets(depart, arrivee, date)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response) {

                        if (!isAdded()) return;

                        btnRechercher.setEnabled(true);

                        if (!response.isSuccessful() || response.body() == null) {
                            Toast.makeText(requireContext(),
                                    "Erreur lors de la recherche",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }

                        try {
                            JsonObject resultat = response.body();

                            if (!resultat.has("success")
                                    || !resultat.get("success").getAsBoolean()) {

                                String message = resultat.has("message")
                                        ? resultat.get("message").getAsString()
                                        : "Erreur de recherche";

                                Toast.makeText(requireContext(),
                                        message,
                                        Toast.LENGTH_SHORT).show();
                                return;
                            }

                            JsonArray liste = resultat.getAsJsonArray("trajets");

                            if (liste == null || liste.size() == 0) {
                                Toast.makeText(requireContext(),
                                        "Aucun trajet trouvé",
                                        Toast.LENGTH_SHORT).show();
                                return;
                            }

                            for (int i = 0; i < liste.size(); i++) {

                                JsonObject trajet = liste.get(i).getAsJsonObject();

                                int idTrajet = trajet.get("id_trajet").getAsInt();

                                idsTrajets.add(idTrajet);

                                String ligne =
                                        "Départ : " + trajet.get("ville_depart").getAsString()
                                                + "\nDestination : " + trajet.get("ville_arrivee").getAsString()
                                                + "\nDate : " + trajet.get("date_trajet").getAsString()
                                                + "\nHeure : " + trajet.get("heure_depart").getAsString()
                                                + "\nPrix : " + trajet.get("prix").getAsString() + " DT"
                                                + "\nPlaces disponibles : " + trajet.get("places_disponibles").getAsString()
                                                + "\n\nAppuyez pour voir les détails";

                                trajets.add(ligne);
                            }

                            adapter.notifyDataSetChanged();

                        } catch (Exception e) {
                            Toast.makeText(requireContext(),
                                    "Erreur de lecture des trajets",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {

                        if (!isAdded()) return;

                        btnRechercher.setEnabled(true);

                        Toast.makeText(requireContext(),
                                "Impossible de contacter le serveur",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}