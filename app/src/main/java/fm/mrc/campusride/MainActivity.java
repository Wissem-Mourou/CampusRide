package fm.mrc.campusride;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    EditText email, password;
    Button btnLogin, btnRegister;

    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        Toast.makeText(this,
                                "Notifications autorisées",
                                Toast.LENGTH_SHORT).show();
                    }
                }
        );

        setContentView(R.layout.activity_main);

        NotificationHelper.creerCanal(this);
        demanderAutorisationNotifications();

        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);

        btnLogin.setOnClickListener(v -> login());

        btnRegister.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    RegisterActivity.class
            ));
        });
    }

    private void demanderAutorisationNotifications() {

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
            );
        }
    }

    private void login() {

        String mail = email.getText().toString().trim();
        String pass = password.getText().toString();

        if (mail.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this,
                    "Veuillez remplir tous les champs",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        ApiService api = ApiClient.getService();

        Map<String, String> data = new HashMap<>();
        data.put("email", mail);
        data.put("mot_de_passe", pass);

        btnLogin.setEnabled(false);

        api.login(data).enqueue(new Callback<JsonObject>() {

            @Override
            public void onResponse(Call<JsonObject> call,
                                   Response<JsonObject> response) {

                btnLogin.setEnabled(true);

                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(MainActivity.this,
                            "Erreur serveur : " + response.code(),
                            Toast.LENGTH_LONG).show();
                    return;
                }

                try {
                    JsonObject result = response.body();

                    if (!result.has("success")
                            || !result.get("success").getAsBoolean()) {

                        String message = result.has("message")
                                ? result.get("message").getAsString()
                                : "Connexion impossible";

                        Toast.makeText(MainActivity.this,
                                message, Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Accepter les deux noms de clés possibles
                    JsonObject user;

                    if (result.has("utilisateur")
                            && result.get("utilisateur").isJsonObject()) {

                        user = result.getAsJsonObject("utilisateur");

                    } else if (result.has("user")
                            && result.get("user").isJsonObject()) {

                        user = result.getAsJsonObject("user");

                    } else {

                        Toast.makeText(MainActivity.this,
                                "Utilisateur absent de la réponse PHP : " + result,
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (!user.has("id_utilisateur")
                            || user.get("id_utilisateur").isJsonNull()) {

                        Toast.makeText(MainActivity.this,
                                "Identifiant utilisateur manquant",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    int idUtilisateur =
                            user.get("id_utilisateur").getAsInt();

                    if (idUtilisateur <= 0) {
                        Toast.makeText(MainActivity.this,
                                "Identifiant utilisateur invalide",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    String prenom = user.has("prenom")
                            && !user.get("prenom").isJsonNull()
                            ? user.get("prenom").getAsString() : "";

                    String role = user.has("role")
                            && !user.get("role").isJsonNull()
                            ? user.get("role").getAsString() : "etudiant";

                    Intent intent = new Intent(
                            MainActivity.this,
                            HomeActivity.class
                    );

                    intent.putExtra("id_utilisateur", idUtilisateur);
                    intent.putExtra("prenom", prenom);
                    intent.putExtra("role", role);

                    startActivity(intent);
                    finish();

                } catch (Exception e) {

                    Toast.makeText(MainActivity.this,
                            "Erreur dans les données reçues du serveur",
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {

                btnLogin.setEnabled(true);

                Toast.makeText(MainActivity.this,
                        "Erreur de connexion : " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}