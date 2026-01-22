package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class AuthResponse {

    @Json(name="accessToken")
    public String accessToken;

    @Json(name="refreshToken")
    public String refreshToken;
}