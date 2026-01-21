package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

import java.util.Date;

public class ConfigResponse extends BaseResponse {

    @Json(name="coverImageUrl")
    public String coverImageUrl;

    @Json(name="headline")
    public String headline;

    @Json(name="subtitle")
    public String subtitle;

    @Json(name="updatedAt")
    public Date updatedAt;
}