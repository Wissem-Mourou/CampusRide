package fm.mrc.campusride.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.databinding.ActivityAssistantAiBinding;
import fm.mrc.campusride.model.AiChatMessage;
import fm.mrc.campusride.model.Ride;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.GeminiAssistantClient;
import fm.mrc.campusride.ui.adapter.AiMessageAdapter;

public class AssistantAiActivity extends AppCompatActivity implements AiMessageAdapter.Listener {

    public static final String EXTRA_OPEN_RIDES = "extra_open_rides";
    public static final String RESULT_DEPART = "res_depart";
    public static final String RESULT_ARRIVEE = "res_arrivee";
    public static final String RESULT_DATE = "res_date";

    private static final String[] QUICK_PROMPTS = {
            "Quels sont les trajets disponibles vers Tunis ?",
            "Quel prix équitable conseiller entre Nabeul et Tunis ?",
            "Quels points de rencontre universitaires sont les plus pratiques ?"
    };

    private ActivityAssistantAiBinding binding;
    private UserProfile currentUser;
    private List<Ride> openRides = new ArrayList<>();
    private final List<AiChatMessage> messages = new ArrayList<>();
    private AiMessageAdapter adapter;
    private boolean loading = false;

    @SuppressWarnings("unchecked")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAssistantAiBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        currentUser = (UserProfile) getIntent().getSerializableExtra(HomeActivity.EXTRA_USER);
        ArrayList<Ride> extraRides = (ArrayList<Ride>) getIntent().getSerializableExtra(EXTRA_OPEN_RIDES);
        if (currentUser == null) {
            finish();
            return;
        }
        if (extraRides != null) {
            openRides = extraRides;
        }

        binding.btnAiBack.setOnClickListener(v -> finish());
        setupQuickPrompts();

        adapter = new AiMessageAdapter(this);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        binding.rvAiMessages.setLayoutManager(lm);
        binding.rvAiMessages.setAdapter(adapter);

        AiChatMessage welcome = new AiChatMessage();
        welcome.id = "welcome";
        welcome.role = "model";
        welcome.text = "Bonjour " + currentUser.prenom + " ! Je suis votre assistant CampusRide. "
                + "Posez-moi une question pour trouver un trajet adapté, estimer un tarif en DT ou choisir un point de rencontre universitaire.";
        messages.add(welcome);
        adapter.submitList(messages);

        binding.btnAiSend.setOnClickListener(v -> sendPrompt(binding.etAiPrompt.getText().toString()));
    }

    private void setupQuickPrompts() {
        binding.aiQuickPromptsContainer.removeAllViews();
        int padH = (int) (12 * getResources().getDisplayMetrics().density);
        int padV = (int) (8 * getResources().getDisplayMetrics().density);
        int marginEnd = (int) (8 * getResources().getDisplayMetrics().density);

        for (String prompt : QUICK_PROMPTS) {
            TextView chip = new TextView(this);
            chip.setText(prompt);
            chip.setTextSize(12f);
            chip.setTextColor(ContextCompat.getColor(this, R.color.cr_navy));
            chip.setBackgroundResource(R.drawable.bg_chip_unselected);
            chip.setPadding(padH, padV, padH, padV);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(marginEnd);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> sendPrompt(prompt));
            binding.aiQuickPromptsContainer.addView(chip);
        }
    }

    private void sendPrompt(String rawPrompt) {
        String clean = rawPrompt != null ? rawPrompt.trim() : "";
        if (clean.isEmpty() || loading) return;

        AiChatMessage userMsg = new AiChatMessage();
        userMsg.id = "u_" + System.currentTimeMillis();
        userMsg.role = "user";
        userMsg.text = clean;
        messages.add(userMsg);
        adapter.submitList(messages);
        binding.rvAiMessages.scrollToPosition(messages.size() - 1);

        binding.etAiPrompt.setText("");
        setLoading(true);

        GeminiAssistantClient.askAssistant(
                currentUser.prenom,
                clean,
                new ArrayList<>(messages),
                openRides,
                new GeminiAssistantClient.AssistantCallback() {
                    @Override
                    public void onSuccess(GeminiAssistantClient.AssistantResponse response) {
                        if (isFinishing()) return;
                        setLoading(false);

                        AiChatMessage botMsg = new AiChatMessage();
                        botMsg.id = "m_" + System.currentTimeMillis();
                        botMsg.role = "model";
                        botMsg.text = response.reply;
                        botMsg.suggestedDepart = response.suggestedDepart;
                        botMsg.suggestedArrivee = response.suggestedArrivee;
                        botMsg.suggestedDate = response.suggestedDate;

                        for (Ride r : openRides) {
                            if (response.recommendedRideIds.contains(r.id)) {
                                botMsg.recommendedRides.add(r);
                            }
                        }

                        messages.add(botMsg);
                        adapter.submitList(messages);
                        binding.rvAiMessages.scrollToPosition(messages.size() - 1);
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing()) return;
                        setLoading(false);
                        AiChatMessage errMsg = new AiChatMessage();
                        errMsg.id = "err_" + System.currentTimeMillis();
                        errMsg.role = "model";
                        errMsg.text = message;
                        messages.add(errMsg);
                        adapter.submitList(messages);
                        binding.rvAiMessages.scrollToPosition(messages.size() - 1);
                    }
                }
        );
    }

    private void setLoading(boolean isLoading) {
        loading = isLoading;
        binding.tvAiLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnAiSend.setEnabled(!isLoading);
    }

    @Override
    public void onSelectRide(Ride ride) {
        Intent i = new Intent(this, DetailActivity.class);
        i.putExtra(DetailActivity.EXTRA_RIDE_ID, ride.id);
        i.putExtra(HomeActivity.EXTRA_USER, currentUser);
        startActivity(i);
    }

    @Override
    public void onApplySuggestedSearch(String depart, String arrivee, String date) {
        Intent res = new Intent();
        res.putExtra(RESULT_DEPART, depart);
        res.putExtra(RESULT_ARRIVEE, arrivee);
        res.putExtra(RESULT_DATE, date);
        setResult(RESULT_OK, res);
        finish();
    }
}
