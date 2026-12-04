package fm.mrc.campusride;

import android.app.Application;

import com.google.android.gms.maps.MapsApiSettings;
import com.google.android.libraries.places.api.Places;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;

public class CampusRideApplication extends Application {

    public static final String GMP_ATTRIBUTION_ID = "gmp_mcp_codeassist_v1_aistudio";

    @Override
    public void onCreate() {
        super.onCreate();
        initFirebaseIfNeeded();
        initGoogleMapsAndPlaces();
    }

    private void initFirebaseIfNeeded() {
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseOptions options = new FirebaseOptions.Builder()
                    .setProjectId(getString(R.string.firebase_project_id))
                    .setApplicationId(getString(R.string.firebase_application_id))
                    .setApiKey(getString(R.string.firebase_api_key))
                    .setStorageBucket(getString(R.string.firebase_storage_bucket))
                    .setGcmSenderId(getString(R.string.firebase_gcm_sender_id))
                    .build();
            FirebaseApp.initializeApp(this, options);
        }
    }

    private void initGoogleMapsAndPlaces() {
        try {
            MapsApiSettings.addInternalUsageAttributionId(this, GMP_ATTRIBUTION_ID);
        } catch (Throwable ignored) {
            // Safe fallback if Play Services Maps is unavailable on an emulator without GMS
        }

        String apiKey = getMapsApiKey();
        if (!apiKey.isEmpty()) {
            try {
                if (!Places.isInitialized()) {
                    Places.initializeWithNewPlacesApiEnabled(getApplicationContext(), apiKey);
                }
                Places.addInternalUsageAttributionId(GMP_ATTRIBUTION_ID);
            } catch (Throwable ignored) {
                // Handled gracefully in UI when Places client is unavailable
            }
        }
    }

    public static String getMapsApiKey() {
        String key = cleanKey(BuildConfig.MAPS_API_KEY);
        if (!key.isEmpty()) {
            return key;
        }
        return cleanKey(BuildConfig.VITE_GOOGLE_MAPS_API_KEY);
    }

    public static String getGeminiApiKey() {
        return cleanKey(BuildConfig.GEMINI_API_KEY);
    }

    private static String cleanKey(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replace("\"", "").trim();
        if (cleaned.startsWith("YOUR_")) return "";
        return cleaned;
    }
}
