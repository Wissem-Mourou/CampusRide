package fm.mrc.campusride.service;

import android.os.Handler;
import android.os.Looper;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import fm.mrc.campusride.CampusRideApplication;
import fm.mrc.campusride.model.AiChatMessage;
import fm.mrc.campusride.model.Ride;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public final class GeminiAssistantClient {

    public static class AssistantResponse {
        public String reply = "";
        public List<String> recommendedRideIds = new ArrayList<>();
        public String suggestedDepart = "";
        public String suggestedArrivee = "";
        public String suggestedDate = "";
    }

    public interface AssistantCallback {
        void onSuccess(AssistantResponse response);
        void onError(String message);
    }

    private static final String MODEL_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-4-hydrogen:generateContent";
    private static final MediaType JSON_MEDIA = MediaType.get("application/json; charset=utf-8");

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    private static final Gson GSON = new Gson();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private GeminiAssistantClient() {
    }

    public static void askAssistant(
            String userPrenom,
            String message,
            List<AiChatMessage> history,
            List<Ride> openRides,
            AssistantCallback callback
    ) {
        String apiKey = CampusRideApplication.getGeminiApiKey();
        if (apiKey.isEmpty()) {
            MAIN.post(() -> callback.onError("Clé API Gemini non configurée dans .env (GEMINI_API_KEY)."));
            return;
        }

        List<JsonObject> ridesSummaries = new ArrayList<>();
        Set<String> validRideIds = new HashSet<>();
        int limit = Math.min(25, openRides != null ? openRides.size() : 0);
        for (int i = 0; i < limit; i++) {
            Ride r = openRides.get(i);
            validRideIds.add(r.id);
            JsonObject obj = new JsonObject();
            obj.addProperty("id", r.id);
            obj.addProperty("ville_depart", r.villeDepart);
            obj.addProperty("ville_arrivee", r.villeArrivee);
            obj.addProperty("pickup_point", r.pickupPoint);
            obj.addProperty("dropoff_point", r.dropoffPoint);
            obj.addProperty("date_trajet", r.dateTrajet);
            obj.addProperty("heure_depart", r.heureDepart);
            obj.addProperty("places_disponibles", r.placesDisponibles);
            obj.addProperty("prix", r.prix);
            obj.addProperty("conducteur_prenom", r.conducteurPrenom);
            obj.addProperty("conducteur_nom", r.conducteurNom);
            obj.addProperty("conducteur_note", r.conducteurNote);
            if (r.distanceText != null) obj.addProperty("distance_text", r.distanceText);
            if (r.durationText != null) obj.addProperty("duration_text", r.durationText);
            obj.addProperty("est_recurrent", r.estRecurrent);
            JsonArray days = new JsonArray();
            for (String d : r.joursRecurrence) days.add(d);
            obj.add("jours_recurrence", days);
            ridesSummaries.add(obj);
        }

        String systemPrompt = "Tu es l'assistant CampusRide, un conseiller malin et bienveillant pour le covoiturage universitaire en Tunisie.\n"
                + "L'utilisateur actuel s'appelle " + (userPrenom != null && !userPrenom.isEmpty() ? userPrenom : "Étudiant") + ".\n"
                + "Réponds dans la langue de l'utilisateur (français par défaut, ou anglais s'il écrit en anglais).\n"
                + "Utilise un ton clair, concis, sans formatage markdown lourd (pas de tableaux, pas de titres #).\n"
                + "Voici la liste en temps réel des trajets ouverts disponibles sur CampusRide (format JSON) :\n"
                + GSON.toJson(ridesSummaries) + "\n"
                + "Tu peux aider l'étudiant à :\n"
                + "1. Trouver les trajets les plus adaptés (ville, campus/point de rencontre, date, heure, budget en DT, conducteur bien noté, trajets récurrents).\n"
                + "2. Suggérer des points de rencontre universitaires pertinents (Campus El Manar, INSAT, ISET Nabeul, ENIT, Pôle Technologique El Ghazala, Université de Sousse, Gare Barcelone).\n"
                + "3. Estimer un tarif équitable par place en dinars tunisiens (DT) selon la distance entre villes universitaires.\n"
                + "4. Conseiller sur le déroulement d'une réservation ou publication sur CampusRide.\n"
                + "Règles strictes :\n"
                + "- N'invente JAMAIS un trajet qui n'est pas dans la liste fournie. Si aucun trajet ne correspond, dis-le honnêtement et propose des filtres (suggestedSearch) ou suggère de publier un trajet.\n"
                + "- Place dans recommendedRideIds uniquement les identifiants exacts (champ \"id\") des trajets pertinents issus de la liste fournie.";

        JsonObject root = new JsonObject();

        JsonObject sysInst = new JsonObject();
        JsonArray sysParts = new JsonArray();
        JsonObject sysText = new JsonObject();
        sysText.addProperty("text", systemPrompt);
        sysParts.add(sysText);
        sysInst.add("parts", sysParts);
        root.add("systemInstruction", sysInst);

        JsonArray contents = new JsonArray();
        if (history != null) {
            int start = Math.max(0, history.size() - 8);
            for (int i = start; i < history.size(); i++) {
                AiChatMessage item = history.get(i);
                if ("welcome".equals(item.id)) continue;
                JsonObject c = new JsonObject();
                c.addProperty("role", "user".equals(item.role) ? "user" : "model");
                JsonArray p = new JsonArray();
                JsonObject t = new JsonObject();
                t.addProperty("text", item.text);
                p.add(t);
                c.add("parts", p);
                contents.add(c);
            }
        }

        JsonObject currentTurn = new JsonObject();
        currentTurn.addProperty("role", "user");
        JsonArray curParts = new JsonArray();
        JsonObject curText = new JsonObject();
        curText.addProperty("text", CampusUtils.clampStr(message, 1000));
        curParts.add(curText);
        currentTurn.add("parts", curParts);
        contents.add(currentTurn);
        root.add("contents", contents);

        JsonObject genConfig = new JsonObject();
        genConfig.addProperty("responseMimeType", "application/json");
        genConfig.add("responseSchema", buildResponseSchema());
        root.add("generationConfig", genConfig);

        Request request = new Request.Builder()
                .url(MODEL_ENDPOINT + "?key=" + apiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(GSON.toJson(root), JSON_MEDIA))
                .build();

        CLIENT.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                MAIN.post(() -> callback.onError("Erreur réseau lors de la connexion à l'assistant IA."));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    MAIN.post(() -> callback.onError(
                            "L'assistant IA est momentanément indisponible. Réessayez dans quelques secondes."));
                    return;
                }

                try {
                    JsonObject json = GSON.fromJson(body, JsonObject.class);
                    JsonArray candidates = json != null ? json.getAsJsonArray("candidates") : null;
                    String rawText = "";
                    if (candidates != null && candidates.size() > 0) {
                        JsonObject content = candidates.get(0).getAsJsonObject().getAsJsonObject("content");
                        JsonArray parts = content != null ? content.getAsJsonArray("parts") : null;
                        if (parts != null && parts.size() > 0) {
                            rawText = parts.get(0).getAsJsonObject().get("text").getAsString();
                        }
                    }

                    AssistantResponse parsed = new AssistantResponse();
                    try {
                        JsonObject parsedObj = GSON.fromJson(rawText, JsonObject.class);
                        if (parsedObj != null) {
                            if (parsedObj.has("reply") && !parsedObj.get("reply").isJsonNull()) {
                                parsed.reply = parsedObj.get("reply").getAsString();
                            }
                            if (parsedObj.has("recommendedRideIds") && parsedObj.get("recommendedRideIds").isJsonArray()) {
                                for (JsonElement el : parsedObj.getAsJsonArray("recommendedRideIds")) {
                                    if (el.isJsonPrimitive()) {
                                        String id = el.getAsString();
                                        if (validRideIds.contains(id) && parsed.recommendedRideIds.size() < 5) {
                                            parsed.recommendedRideIds.add(id);
                                        }
                                    }
                                }
                            }
                            if (parsedObj.has("suggestedSearch") && parsedObj.get("suggestedSearch").isJsonObject()) {
                                JsonObject ss = parsedObj.getAsJsonObject("suggestedSearch");
                                if (ss.has("depart") && !ss.get("depart").isJsonNull()) {
                                    parsed.suggestedDepart = ss.get("depart").getAsString();
                                }
                                if (ss.has("arrivee") && !ss.get("arrivee").isJsonNull()) {
                                    parsed.suggestedArrivee = ss.get("arrivee").getAsString();
                                }
                                if (ss.has("date") && !ss.get("date").isJsonNull()) {
                                    parsed.suggestedDate = ss.get("date").getAsString();
                                }
                            }
                        }
                    } catch (Throwable parseEx) {
                        parsed.reply = !rawText.isEmpty()
                                ? rawText
                                : "Voici quelques pistes pour votre trajet universitaire.";
                    }

                    if (parsed.reply.isEmpty()) {
                        parsed.reply = "Voici les informations trouvées pour votre trajet universitaire.";
                    }
                    MAIN.post(() -> callback.onSuccess(parsed));
                } catch (Throwable t) {
                    MAIN.post(() -> callback.onError("Impossible de traiter la réponse de l'assistant IA."));
                }
            }
        });
    }

    private static JsonObject buildResponseSchema() {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "OBJECT");

        JsonObject props = new JsonObject();

        JsonObject replyProp = new JsonObject();
        replyProp.addProperty("type", "STRING");
        replyProp.addProperty("description", "Réponse claire et concise en texte simple.");
        props.add("reply", replyProp);

        JsonObject recIdsProp = new JsonObject();
        recIdsProp.addProperty("type", "ARRAY");
        JsonObject itemType = new JsonObject();
        itemType.addProperty("type", "STRING");
        recIdsProp.add("items", itemType);
        recIdsProp.addProperty("description", "Liste des IDs exacts de trajets ouverts recommandés.");
        props.add("recommendedRideIds", recIdsProp);

        JsonObject suggestedSearchProp = new JsonObject();
        suggestedSearchProp.addProperty("type", "OBJECT");
        JsonObject ssProps = new JsonObject();
        JsonObject strType = new JsonObject();
        strType.addProperty("type", "STRING");
        ssProps.add("depart", strType);
        ssProps.add("arrivee", strType.deepCopy());
        ssProps.add("date", strType.deepCopy());
        suggestedSearchProp.add("properties", ssProps);
        props.add("suggestedSearch", suggestedSearchProp);

        schema.add("properties", props);
        JsonArray required = new JsonArray();
        required.add("reply");
        required.add("recommendedRideIds");
        schema.add("required", required);
        return schema;
    }
}
