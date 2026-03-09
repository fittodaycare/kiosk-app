package com.fittodaycare.kiosk.network;

import android.content.Context;

import com.fittodaycare.kiosk.R;
import com.fittodaycare.kiosk.storage.PreferencesManager;
import com.squareup.moshi.Moshi;
import com.squareup.moshi.adapters.Rfc3339DateJsonAdapter;

import java.util.Date;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.moshi.MoshiConverterFactory;

public class ApiClient {

    private static Retrofit retrofit = null;

    public static String BASE_URL;

    public static Retrofit getClient(Context context) {
        if (retrofit == null) {
            BASE_URL = context.getResources().getString(R.string.api_base_url);

            HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor();

            if (context.getResources().getBoolean(R.bool.http_log_enabled)) {
                interceptor.setLevel(HttpLoggingInterceptor.Level.BODY);
            }

            PreferencesManager tokenManager = PreferencesManager.getInstance(context);

            Moshi moshi = new Moshi.Builder()
                .add(Date.class, new Rfc3339DateJsonAdapter().nullSafe())
                .build();

            OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(interceptor)
                .addInterceptor(new AuthInterceptor(tokenManager))
                .authenticator(new TokenAuthenticator(tokenManager))
                .build();

            retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .client(client)
                .build();
        }

        return retrofit;
    }
}