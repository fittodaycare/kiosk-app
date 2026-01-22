package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class SignupResponse {

    @Json(name="centerCustomerId")
    public int memberId;

    @Json(name="name")
    public String name;

    @Json(name="phone")
    public String phone;
}