package fm.mrc.campusride;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditRideActivity extends AppCompatActivity {

    EditText depart, arrivee, date, heure, places, prix;
    Button btnEnregistrer;

    ApiService apiService;
    int idTrajet, idConducteur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_ride);

        depart = findViewById(R.id.editDepart);
        arrivee = findViewById(R.id.editArrivee);
        date = findViewById(R.id.editDate);
        heure = findViewById(R.id.editHeure);
        places = findViewById(R.id.editPlaces);
        prix = findViewById(R.id.editPrix);
        btnEnregistrer = findViewById(R.id.btnEnregistrer);

        idTrajet = getIntent().getIntExtra("id_trajet", -1);
        idConducteur = getIntent().getIntExtra("id_utilisateur", -1);

        depart.setText(getIntent().getStringExtra("depart"));
        arrivee.setText(getIntent().getStringExtra("arrivee"));
        date.setText(getIntent().getStringExtra("date"));
        heure.setText(getIntent().getStringExtra("heure"));
        places.setText(getIntent().getStringExtra("places"));
        prix.setText(getIntent().getStringExtra("prix"));

        boolean emulator = android.os.Build.FINGERPRINT.startsWith("generic")
                || android.os.Build.FINGERPRINT.startsWith("unknown")
                || android.os.Build.MODEL.contains("Emulator")
                || android.os.Build.MODEL.contains("Android SDK");

        apiService = ApiClient.getService();
        btnEnregistrer.setOnClickListener(v -> modifier());
    }

    private void modifier() {

        String villeDepart = depart.getText().toString().trim();
        String villeArrivee = arrivee.getText().toString().trim();
        String dateTrajet = date.getText().toString().trim();
        String heureDepart = heure.getText().toString().trim();
        String nombrePlaces = places.getText().toString().trim();
        String prixTrajet = prix.getText().toString().trim();

        if (idTrajet == -1 || idConducteur == -1
                || villeDepart.isEmpty() || villeArrivee.isEmpty()
                || dateTrajet.isEmpty() || heureDepart.isEmpty()
                || nombrePlaces.isEmpty() || prixTrajet.isEmpty()) {

            Toast.makeText(this, "Veuillez vérifier les champs",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, String> data = new HashMap<>();

        data.put("id_trajet", String.valueOf(idTrajet));
        data.put("id_conducteur", String.valueOf(idConducteur));
        data.put("depart", villeDepart);
        data.put("arrivee", villeArrivee);
        data.put("date", dateTrajet);
        data.put("heure", heureDepart);
        data.put("places", nombrePlaces);
        data.put("prix", prixTrajet);

        btnEnregistrer.setEnabled(false);

        apiService.modifierTrajet(data)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response) {

                        btnEnregistrer.setEnabled(true);

                        if (response.isSuccessful() && response.body() != null) {

                            JsonObject resultat = response.body();

                            Toast.makeText(EditRideActivity.this,
                                    resultat.get("message").getAsString(),
                                    Toast.LENGTH_SHORT).show();

                            if (resultat.get("success").getAsBoolean()) {
                                finish();
                            }

                        } else {
                            Toast.makeText(EditRideActivity.this,
                                    "Erreur lors de la modification",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {

                        btnEnregistrer.setEnabled(true);

                        Toast.makeText(EditRideActivity.this,
                                "Impossible de contacter le serveur",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
