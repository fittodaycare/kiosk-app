package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class TicketCategory {

    @Json(name="type")
    public String type;

    @Json(name="label")
    public String label;

    @Json(name="visible")
    public boolean visible;
}