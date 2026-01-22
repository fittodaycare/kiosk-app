package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class AvailableResponse {

    @Json(name="available")
    public boolean available;
}