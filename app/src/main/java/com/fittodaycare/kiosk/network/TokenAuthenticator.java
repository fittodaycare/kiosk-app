package com.fittodaycare.kiosk.network;

import android.util.Log;

import androidx.annotation.NonNull;

import com.fittodaycare.kiosk.storage.PreferencesManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.Route;

public class TokenAuthenticator implements Authenticator {

	public static final String TAG = TokenAuthenticator.class.getSimpleName();

	private PreferencesManager tokenManager;

	public TokenAuthenticator(PreferencesManager tokenManager) {
		this.tokenManager = tokenManager;
	}

	@Override
	public Request authenticate(Route route, @NonNull Response response) {

		// 무한 루프 방지
		if (responseCount(response) >= 2) {
			return null; // 재시도 중단 → 401 그대로 반환
		}

		String accessToken = tokenManager.getAccessToken();
		String refreshToken = tokenManager.getRefreshToken();
		if (accessToken == null || refreshToken == null) return null;

		// Refresh Token으로 새 Access Token 요청 (동기)
		JSONObject body = new JSONObject();
		try {
			body.put("accessToken", accessToken);
			body.put("refreshToken", refreshToken);
		} catch (JSONException e) {
			Log.e(TAG, "Exception", e);
			return null;
		}

		Request request = new Request.Builder()
			.url(ApiClient.BASE_URL + "/auth")
			.header("Authorization", "Bearer " + tokenManager.getAccessToken())
			.put(RequestBody.create(
				body.toString(),
				MediaType.get("application/json; charset=utf-8")
			))
			.build();

		OkHttpClient client = new OkHttpClient();

		try (Response authResponse = client.newCall(request).execute()) {
			if (!authResponse.isSuccessful()) {
				if (authResponse.code() == 401) {
					tokenManager.clearToken();
				}

				return null;
			}

			body = new JSONObject(authResponse.body().string());

			accessToken = body.getString("accessToken");
			tokenManager.saveToken(accessToken, body.getString("refreshToken"));
		} catch (JSONException | IOException e) {
			Log.e(TAG, "Exception", e);
			return null;
		}

		// 실패했던 요청을 새 토큰으로 재생성
		return response.request().newBuilder()
			.header("Authorization", "Bearer " + accessToken)
			.build();
	}

	private int responseCount(Response response) {
		int count = 1;
		while ((response = response.priorResponse()) != null) {
			count++;
		}
		return count;
	}
}