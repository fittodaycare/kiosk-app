package com.fittodaycare.kiosk.network;

import androidx.annotation.NonNull;

import com.fittodaycare.kiosk.storage.PreferencesManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {

	private PreferencesManager tokenManager;

	public AuthInterceptor(PreferencesManager tokenManager) {
		this.tokenManager = tokenManager;
	}

	@Override
	public Response intercept(@NonNull Chain chain) throws IOException {
		Request original = chain.request();

		String path = chain.request().url().encodedPath();

		if (!path.startsWith("/auth")) {
			String token = tokenManager.getAccessToken();

			if (token != null) {
				Request request = original.newBuilder()
					.addHeader("Authorization", "Bearer " + token)
					.build();
				return chain.proceed(request);
			}
		}


		return chain.proceed(original);
	}
}