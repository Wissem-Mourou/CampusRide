package fm.mrc.campusride;

import android.os.Build;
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

public class RegisterActivity extends AppCompatActivity {

    EditText nom, prenom, email, telephone, password;
    Button btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        nom = findViewById(R.id.nom);
        prenom = findViewById(R.id.prenom);
        email = findViewById(R.id.email);
        telephone = findViewById(R.id.telephone);
        password = findViewById(R.id.password);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> register());
    }

    private void register() {

        String n = nom.getText().toString().trim();
        String p = prenom.getText().toString().trim();
        String e = email.getText().toString().trim();
        String t = telephone.getText().toString().trim();
        String m = password.getText().toString();

        if (n.isEmpty() || p.isEmpty() || e.isEmpty()
                || t.isEmpty() || m.isEmpty()) {

            Toast.makeText(this,
                    "Veuillez remplir tous les champs",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        ApiService api = ApiClient.getService();
        Map<String, String> data = new HashMap<>();
        data.put("nom", n);
        data.put("prenom", p);
        data.put("email", e);
        data.put("telephone", t);
        data.put("mot_de_passe", m);

        btnRegister.setEnabled(false);

        api.register(data).enqueue(new Callback<JsonObject>() {

            @Override
            public void onResponse(Call<JsonObject> call,
                                   Response<JsonObject> response) {

                btnRegister.setEnabled(true);

                if (response.isSuccessful() && response.body() != null) {

                    JsonObject result = response.body();

                    boolean success = result.has("success")
                            && result.get("success").getAsBoolean();

                    String message = result.has("message")
                            ? result.get("message").getAsString()
                            : "Réponse du serveur reçue";

                    Toast.makeText(RegisterActivity.this,
                            message, Toast.LENGTH_LONG).show();

                    if (success) {
                        finish();
                    }

                } else {
                    Toast.makeText(RegisterActivity.this,
                            "Erreur serveur : " + response.code(),
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {

                btnRegister.setEnabled(true);

                Toast.makeText(RegisterActivity.this,
                        "Erreur de connexion : " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean isEmulator() {
        return Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK");
    }
}
