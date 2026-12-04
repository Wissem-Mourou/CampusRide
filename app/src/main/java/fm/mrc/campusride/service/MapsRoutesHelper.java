package fm.mrc.campusride.service;

import android.os.Handler;
import android.os.Looper;

import com.google.android.gms.maps.model.LatLng;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import fm.mrc.campusride.CampusRideApplication;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public final class MapsRoutesHelper {

    public static class RouteResult {
        public final List<LatLng> path;
        public final String distanceText;
        public final String durationText;

        public RouteResult(List<LatLng> path, String distanceText, String durationText) {
            this.path = path;
            this.distanceText = distanceText;
            this.durationText = durationText;
        }
    }

    public interface RouteCallback {
        void onSuccess(RouteResult result);
        void onUnavailable();
    }

    private static final String ROUTES_ENDPOINT = "https://routes.googleapis.com/directions/v2:computeRoutes";
    private static final MediaType JSON_MEDIA = MediaType.get("application/json; charset=utf-8");

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build();

    private static final Gson GSON = new Gson();
    private static Handler mainHandler;
    private static final Set<String> FAILED_ROUTE_KEYS = Collections.synchronizedSet(new HashSet<>());
    private static volatile boolean quotaBlocked = false;

    private MapsRoutesHelper() {
    }

    private static void postMain(Runnable runnable) {
        if (mainHandler == null) {
            mainHandler = new Handler(Looper.getMainLooper());
        }
        mainHandler.post(runnable);
    }

    public static void computeDrivingRoute(LatLng origin, LatLng destination, RouteCallback callback) {
        if (origin == null || destination == null) {
            postMain(callback::onUnavailable);
            return;
        }
        String apiKey = CampusRideApplication.getMapsApiKey();
        if (apiKey.isEmpty() || quotaBlocked) {
            postMain(callback::onUnavailable);
            return;
        }

        String key = String.format(Locale.US, "%.4f,%.4f->%.4f,%.4f",
                origin.latitude, origin.longitude, destination.latitude, destination.longitude);
        if (FAILED_ROUTE_KEYS.contains(key)) {
            postMain(callback::onUnavailable);
            return;
        }

        JsonObject payload = new JsonObject();
        payload.add("origin", wrapLatLng(origin));
        payload.add("destination", wrapLatLng(destination));
        payload.addProperty("travelMode", "DRIVE");
        payload.addProperty("routingPreference", "TRAFFIC_UNAWARE");

        Request request = new Request.Builder()
                .url(ROUTES_ENDPOINT)
                .addHeader("Content-Type", "application/json")
                .addHeader("X-Goog-Api-Key", apiKey)
                .addHeader("X-Goog-FieldMask", "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline")
                .addHeader("X-Goog-Maps-Solution-ID", CampusRideApplication.GMP_ATTRIBUTION_ID)
                .post(RequestBody.create(GSON.toJson(payload), JSON_MEDIA))
                .build();

        CLIENT.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                FAILED_ROUTE_KEYS.add(key);
                postMain(callback::onUnavailable);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                int code = response.code();
                String body = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    if (code == 429 || code == 403) {
                        quotaBlocked = true;
                    }
                    FAILED_ROUTE_KEYS.add(key);
                    postMain(callback::onUnavailable);
                    return;
                }

                try {
                    JsonObject root = GSON.fromJson(body, JsonObject.class);
                    JsonArray routes = root != null ? root.getAsJsonArray("routes") : null;
                    if (routes == null || routes.size() == 0) {
                        FAILED_ROUTE_KEYS.add(key);
                        postMain(callback::onUnavailable);
                        return;
                    }

                    JsonObject route = routes.get(0).getAsJsonObject();
                    long meters = route.has("distanceMeters") ? route.get("distanceMeters").getAsLong() : 0L;
                    String durationRaw = route.has("duration") ? route.get("duration").getAsString() : "0s";
                    long seconds = parseDurationSeconds(durationRaw);

                    String encoded = "";
                    if (route.has("polyline") && route.getAsJsonObject("polyline").has("encodedPolyline")) {
                        encoded = route.getAsJsonObject("polyline").get("encodedPolyline").getAsString();
                    }

                    List<LatLng> decoded = decodePolyline(encoded);
                    String distanceText = meters > 0
                            ? String.format(Locale.FRANCE, "%.1f km", meters / 1000.0)
                            : "";
                    String durationText = seconds > 0
                            ? Math.max(1, Math.round(seconds / 60.0)) + " min"
                            : "";

                    RouteResult result = new RouteResult(decoded, distanceText, durationText);
                    postMain(() -> callback.onSuccess(result));
                } catch (Throwable t) {
                    FAILED_ROUTE_KEYS.add(key);
                    postMain(callback::onUnavailable);
                }
            }
        });
    }

    private static JsonObject wrapLatLng(LatLng point) {
        JsonObject latLng = new JsonObject();
        latLng.addProperty("latitude", point.latitude);
        latLng.addProperty("longitude", point.longitude);
        JsonObject location = new JsonObject();
        location.add("latLng", latLng);
        JsonObject wrapper = new JsonObject();
        wrapper.add("location", location);
        return wrapper;
    }

    private static long parseDurationSeconds(String raw) {
        if (raw == null || raw.isEmpty()) return 0L;
        try {
            String digits = raw.replace("s", "").trim();
            return (long) Double.parseDouble(digits);
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    public static List<LatLng> decodePolyline(String encoded) {
        List<LatLng> poly = new ArrayList<>();
        if (encoded == null || encoded.isEmpty()) return poly;
        int index = 0;
        int len = encoded.length();
        int lat = 0;
        int lng = 0;
        while (index < len) {
            int b;
            int shift = 0;
            int result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20 && index < len);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;

            shift = 0;
            result = 0;
            while (index < len) {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
                if (b < 0x20) break;
            }
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;

            poly.add(new LatLng(lat / 1E5, lng / 1E5));
        }
        return poly;
    }
}
