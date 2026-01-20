package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class Ticket {

    @Json(name="cp_center_prod_id")
    public int id;

    @Json(name="cp_namee")
    public String name;

    @Json(name="cp_sell_price")
    public int price;

    @Json(name="cp_cover_image_url")
    public String coverImageUrl;
}