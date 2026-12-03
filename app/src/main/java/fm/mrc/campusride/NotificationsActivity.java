package fm.mrc.campusride;

import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationsActivity extends AppCompatActivity {

    ListView listNotifications;
    ArrayList<String> notifications = new ArrayList<>();
    ArrayAdapter<String> adapter;
    ApiService apiService;
    int idUtilisateur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        listNotifications = findViewById(R.id.listNotifications);

        idUtilisateur = getIntent().getIntExtra("id_utilisateur", -1);

        apiService = ApiClient.getService();

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                notifications
        );

        listNotifications.setAdapter(adapter);

        if (idUtilisateur <= 0) {
            Toast.makeText(this, "Utilisateur introuvable",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        chargerNotifications();
    }

    private void chargerNotifications() {

        apiService.getNotifications(idUtilisateur)
                .enqueue(new Callback<JsonObject>() {

                    @Override
                    public void onResponse(
                            Call<JsonObject> call,
                            Response<JsonObject> response) {

                        if (!response.isSuccessful() || response.body() == null) {
                            Toast.makeText(NotificationsActivity.this,
                                    "Erreur serveur : " + response.code(),
                                    Toast.LENGTH_LONG).show();
                            return;
                        }

                        try {
                            JsonObject resultat = response.body();

                            if (!resultat.has("success")) {
                                Toast.makeText(NotificationsActivity.this,
                                        "Réponse serveur invalide",
                                        Toast.LENGTH_LONG).show();
                                return;
                            }

                            if (!resultat.get("success").getAsBoolean()) {
                                String message = resultat.has("message")
                                        ? resultat.get("message").getAsString()
                                        : "Erreur de chargement";

                                Toast.makeText(NotificationsActivity.this,
                                        message,
                                        Toast.LENGTH_LONG).show();
                                return;
                            }

                            notifications.clear();

                            if (resultat.has("notifications")
                                    && resultat.get("notifications").isJsonArray()) {

                                JsonArray liste =
                                        resultat.getAsJsonArray("notifications");

                                for (int i = 0; i < liste.size(); i++) {

                                    JsonObject notification =
                                            liste.get(i).getAsJsonObject();

                                    String message =
                                            notification.has("message")
                                                    ? notification.get("message").getAsString()
                                                    : "Notification";

                                    String date =
                                            notification.has("date_notification")
                                                    ? notification.get("date_notification").getAsString()
                                                    : "";

                                    notifications.add(message + "\n" + date);
                                }
                            }

                            if (notifications.isEmpty()) {
                                notifications.add("Aucune notification.");
                            }

                            adapter.notifyDataSetChanged();

                        } catch (Exception e) {
                            Log.e("NOTIFICATIONS_ERROR",
                                    "Erreur de lecture JSON", e);

                            Toast.makeText(NotificationsActivity.this,
                                    "Format de réponse invalide",
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {

                        Log.e("NOTIFICATIONS_ERROR",
                                "Erreur de connexion ou de format JSON", t);

                        Toast.makeText(NotificationsActivity.this,
                                "Erreur : " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}