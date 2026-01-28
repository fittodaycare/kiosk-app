package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

import java.util.Date;
import java.util.List;

public class ConfigResponse {

    @Json(name="coverImageUrl")
    public String coverImageUrl;

    @Json(name="headline")
    public String headline;

    @Json(name="subtitle")
    public String subtitle;

    @Json(name="vanTid")
    public String vanTid;

    @Json(name="termsService")
    public String termsService;

    @Json(name="categoryConfig")
    public List<TicketCategory> categoryConfig;

    @Json(name="updatedAt")
    public Date updatedAt;
}