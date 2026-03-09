package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class DoorQrResponse {

    @Json(name="qrCode")
    public String qrCode;
}