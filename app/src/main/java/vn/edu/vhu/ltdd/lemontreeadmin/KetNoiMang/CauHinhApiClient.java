package vn.edu.vhu.ltdd.lemontreeadmin.KetNoiMang;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class CauHinhApiClient {

    public static final String DEFAULT_BASE_URL = "https://doan-int4211-api.onrender.com/";
    private static final String PREF_SYNC = "SyncPrefs";
    private static final String KEY_BASE_URL = "base_url_override";

    private static Retrofit retrofit = null;
    private static String currentBaseUrl = null;

    public static Retrofit getClient() {
        return getClient(null, null);
    }

    public static Retrofit getClient(Context context) {
        return getClient(context, null);
    }

    public static Retrofit getClient(Context context, String bearerToken) {
        String targetUrl = DEFAULT_BASE_URL;

        if (context != null) {
            SharedPreferences prefs = context.getApplicationContext()
                    .getSharedPreferences(PREF_SYNC, Context.MODE_PRIVATE);
            String savedUrl = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL);
            if (savedUrl != null && !savedUrl.trim().isEmpty()) {
                targetUrl = savedUrl.trim();
            }
        }

        if (!targetUrl.endsWith("/")) {
            targetUrl = targetUrl + "/";
        }

        if (retrofit == null || !targetUrl.equals(currentBaseUrl) || bearerToken != null) {
            OkHttpClient.Builder clientBuilder = new OkHttpClient.Builder()
                    .connectTimeout(60, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS);

            if (bearerToken != null && !bearerToken.trim().isEmpty()) {
                String tokenHeader = bearerToken.startsWith("Bearer ")
                        ? bearerToken
                        : "Bearer " + bearerToken;
                clientBuilder.addInterceptor(chain -> {
                    Request original = chain.request();
                    Request authorized = original.newBuilder()
                            .header("Authorization", tokenHeader)
                            .build();
                    return chain.proceed(authorized);
                });
            }

            Retrofit built = new Retrofit.Builder()
                    .baseUrl(targetUrl)
                    .client(clientBuilder.build())
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            if (bearerToken == null) {
                retrofit = built;
                currentBaseUrl = targetUrl;
            }
            return built;
        }

        return retrofit;
    }

    public static void resetClient() {
        retrofit = null;
        currentBaseUrl = null;
    }
}
