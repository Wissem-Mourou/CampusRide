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

public class ProfileFragment extends Fragment {

    EditText nom, prenom, email, telephone;
    Button btnModifier;

    ApiService apiService;
    int idUtilisateur;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        nom = view.findViewById(R.id.editNom);
        prenom = view.findViewById(R.id.editPrenom);
        email = view.findViewById(R.id.editEmail);
        telephone = view.findViewById(R.id.editTelephone);
        btnModifier = view.findViewById(R.id.btnModifier);

        idUtilisateur = getArguments() != null
                ? getArguments().getInt("id_utilisateur", -1)
                : -1;

        apiService = ApiClient.getService();

        if (idUtilisateur == -1) {
            afficherMessage("Utilisateur introuvable");
        } else {
            chargerProfil();
        }

        btnModifier.setOnClickListener(v -> modifierProfil());

        return view;
    }

    private void chargerProfil() {

        apiService.getProfil(idUtilisateur)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(Call<JsonObject> call,
                                           Response<JsonObject> response) {

                        if (!isAdded() || getView() == null) return;

                        if (response.isSuccessful() && response.body() != null) {

                            JsonObject resultat = response.body();

                            if (resultat.get("success").getAsBoolean()) {

                                JsonObject user = resultat.getAsJsonObject("user");

                                nom.setText(user.get("nom").getAsString());
                                prenom.setText(user.get("prenom").getAsString());
                                email.setText(user.get("email").getAsString());
                                telephone.setText(user.get("telephone").getAsString());

                            } else {
                                afficherMessage(resultat.get("message").getAsString());
                            }

                        } else {
                            afficherMessage("Erreur de chargement du profil");
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {

                        if (isAdded()) {
                            afficherMessage("Impossible de contacter le serveur");
                        }
                    }
                });
    }

    private void modifierProfil() {

        String nouveauNom = nom.getText().toString().trim();
        String nouveauPrenom = prenom.getText().toString().trim();
        String nouveauTelephone = telephone.getText().toString().trim();

        if (nouveauNom.isEmpty() || nouveauPrenom.isEmpty()
                || nouveauTelephone.isEmpty()) {

            afficherMessage("Veuillez remplir tous les champs");
            return;
        }

        Map<String, String> data = new HashMap<>();

        data.put("id_utilisateur", String.valueOf(idUtilisateur));
        data.put("nom", nouveauNom);
        data.put("prenom", nouveauPrenom);
        data.put("telephone", nouveauTelephone);

        btnModifier.setEnabled(false);

        apiService.modifierProfil(data)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(Call<JsonObject> call,
                                           Response<JsonObject> response) {

                        if (!isAdded() || getView() == null) return;

                        btnModifier.setEnabled(true);

                        if (response.isSuccessful() && response.body() != null) {

                            JsonObject resultat = response.body();

                            afficherMessage(resultat.get("message").getAsString());

                        } else {
                            afficherMessage("Erreur lors de la modification");
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {

                        if (!isAdded() || getView() == null) return;

                        btnModifier.setEnabled(true);
                        afficherMessage("Erreur de connexion");
                    }
                });
    }

    private void afficherMessage(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}