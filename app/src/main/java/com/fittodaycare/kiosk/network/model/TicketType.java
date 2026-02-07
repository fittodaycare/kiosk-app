package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class TicketType {

    @Json(name="type")
    public String code;

    @Json(name="label")
    public String label;

    @Json(name="visible")
    public boolean visible;
}