package fm.mrc.campusride.service;

import android.content.Context;

import androidx.annotation.ColorInt;
import androidx.core.content.ContextCompat;

import com.google.android.gms.maps.model.LatLng;
import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.CampusLandmark;
import fm.mrc.campusride.model.RideRating;

public final class CampusUtils {

    private CampusUtils() {
    }

    public static final List<CampusLandmark> CAMPUS_LANDMARKS = Collections.unmodifiableList(Arrays.asList(
            new CampusLandmark("Campus El Manar (Tunis)", "Tunis", 36.8378, 10.1496),
            new CampusLandmark("INSAT Tunis", "Tunis", 36.8429, 10.1966),
            new CampusLandmark("Pôle El Ghazala", "Ariana", 36.8942, 10.1887),
            new CampusLandmark("Gare Barcelone (Tunis)", "Tunis", 36.7955, 10.1803),
            new CampusLandmark("ISET Nabeul", "Nabeul", 36.4379, 10.6768),
            new CampusLandmark("Centre-ville Hammamet", "Hammamet", 36.4008, 10.6167),
            new CampusLandmark("Université de Sousse", "Sousse", 35.8256, 10.6084),
            new CampusLandmark("ENIT Tunis", "Tunis", 36.8312, 10.1465),
            new CampusLandmark("Campus La Manouba", "Manouba", 36.8141, 10.0616),
            new CampusLandmark("Université de Monastir", "Monastir", 35.7643, 10.8113)
    ));

    public static final List<String> JOURS_SEMAINE = Collections.unmodifiableList(
            Arrays.asList("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
    );

    private static final Map<String, LatLng> CITY_FALLBACK_COORDS;

    static {
        Map<String, LatLng> map = new LinkedHashMap<>();
        map.put("tunis", new LatLng(36.8065, 10.1815));
        map.put("nabeul", new LatLng(36.4513, 10.7357));
        map.put("hammamet", new LatLng(36.4008, 10.6167));
        map.put("sousse", new LatLng(35.8256, 10.6084));
        map.put("monastir", new LatLng(35.7643, 10.8113));
        map.put("sfax", new LatLng(34.7406, 10.7603));
        map.put("bizerte", new LatLng(37.2746, 9.8739));
        map.put("ariana", new LatLng(36.8665, 10.1647));
        map.put("manouba", new LatLng(36.8101, 10.0956));
        map.put("ben arous", new LatLng(36.7531, 10.2189));
        CITY_FALLBACK_COORDS = Collections.unmodifiableMap(map);
    }

    public static LatLng resolveCoords(String cityName, String landmarkName, Double lat, Double lng) {
        if (lat != null && lng != null) {
            return new LatLng(lat, lng);
        }
        String city = cityName != null ? cityName : "";
        String landmark = landmarkName != null ? landmarkName : "";
        String combined = (landmark + " " + city).toLowerCase(Locale.ROOT);

        for (CampusLandmark lm : CAMPUS_LANDMARKS) {
            String lmLower = lm.name.toLowerCase(Locale.ROOT);
            if (combined.contains(lmLower)
                    || (!landmark.trim().isEmpty() && lmLower.contains(landmark.trim().toLowerCase(Locale.ROOT)))) {
                return new LatLng(lm.lat, lm.lng);
            }
        }

        String cityLower = city.trim().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, LatLng> entry : CITY_FALLBACK_COORDS.entrySet()) {
            if (cityLower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    public static String formatRideStatusLabel(String statut) {
        if (statut == null) return "Ouvert";
        switch (statut) {
            case "complet":
                return "Complet";
            case "termine":
                return "Terminé";
            case "annule":
                return "Annulé";
            case "ouvert":
            default:
                return "Ouvert";
        }
    }

    @ColorInt
    public static int formatRideStatusColor(Context context, String statut) {
        if ("complet".equals(statut)) {
            return ContextCompat.getColor(context, R.color.cr_warning_text);
        } else if ("termine".equals(statut)) {
            return ContextCompat.getColor(context, R.color.cr_text_muted);
        } else if ("annule".equals(statut)) {
            return ContextCompat.getColor(context, R.color.cr_error);
        }
        return ContextCompat.getColor(context, R.color.cr_success);
    }

    public static String formatBookingStatusLabel(String statut) {
        if (statut == null) return "En attente";
        switch (statut) {
            case "acceptee":
                return "Acceptée";
            case "refusee":
                return "Refusée";
            case "annulee_passager":
                return "Annulée";
            case "en_attente":
            default:
                return "En attente";
        }
    }

    @ColorInt
    public static int formatBookingStatusColor(Context context, String statut) {
        if ("acceptee".equals(statut)) {
            return ContextCompat.getColor(context, R.color.cr_success);
        } else if ("refusee".equals(statut)) {
            return ContextCompat.getColor(context, R.color.cr_error);
        } else if ("annulee_passager".equals(statut)) {
            return ContextCompat.getColor(context, R.color.cr_text_muted);
        }
        return ContextCompat.getColor(context, R.color.cr_warning_text);
    }

    public static String formatUserStatusLabel(String statut) {
        return "actif".equalsIgnoreCase(statut) ? "Actif" : "Suspendu";
    }

    @ColorInt
    public static int formatUserStatusColor(Context context, String statut) {
        return "actif".equalsIgnoreCase(statut)
                ? ContextCompat.getColor(context, R.color.cr_success)
                : ContextCompat.getColor(context, R.color.cr_error);
    }

    public static String extractUniversityDomain(String email) {
        if (email == null) return "";
        String[] parts = email.trim().toLowerCase(Locale.ROOT).split("@");
        return parts.length > 1 ? parts[1] : "";
    }

    public static boolean isUniversityVerifiedDomain(String domain) {
        if (domain == null || domain.isEmpty()) return false;
        return domain.endsWith(".rnu.tn")
                || domain.endsWith(".edu")
                || domain.endsWith(".edu.tn")
                || domain.contains("utm.tn")
                || domain.contains("ucar.tn")
                || domain.contains("iset");
    }

    public static String computeDriverRatingSummary(List<RideRating> ratings, String fallbackNote) {
        if (ratings == null || ratings.isEmpty()) {
            return (fallbackNote != null && !fallbackNote.isEmpty()) ? fallbackNote : "Nouveau conducteur";
        }
        double sum = 0;
        for (RideRating r : ratings) {
            sum += r.note;
        }
        double avg = sum / ratings.size();
        return String.format(Locale.FRANCE, "%.1f / 5 (%d avis)", avg, ratings.size());
    }

    public static String formatTimestampLabel(Object tsObj) {
        if (tsObj instanceof Timestamp) {
            Date date = ((Timestamp) tsObj).toDate();
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE);
            return sdf.format(date);
        }
        return "À l'instant";
    }

    public static String clampStr(String value, int maxLen) {
        if (value == null) return "";
        String trimmed = value.trim();
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    public static String nowFormatted() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        return sdf.format(new Date());
    }

    public static String todayIso() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(new Date());
    }
}
