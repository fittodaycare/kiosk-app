package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class Member {

    @Json(name="center_cust_id")
    public int id;

    @Json(name="namee")
    public String name;

    @Json(name="phone")
    public String phone;
}