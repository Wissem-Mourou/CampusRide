package fm.mrc.campusride;

import android.os.Build;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String EMULATOR_URL =
            "http://10.0.2.2/campusride/";

    private static final String PHONE_URL =
            "http://192.168.1.23/campusride/";

    private static final String BASE_URL =
            isEmulator() ? EMULATOR_URL : PHONE_URL;

    private static final Retrofit retrofit = new Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build();

    private static boolean isEmulator() {
        return Build.FINGERPRINT.contains("generic")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK");
    }

    public static ApiService getService() {
        return retrofit.create(ApiService.class);
    }
}