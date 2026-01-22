package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class ErrorResponse {

    @Json(name="statusCode")
    public int statusCode;

    @Json(name="message")
    public String message;

    @Json(name="error")
    public String error;
}