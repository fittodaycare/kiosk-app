package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class Center {

    @Json(name="centerName")
    public String name;

    @Json(name="bizNo")
    public String bizNo;

    @Json(name="contactUserName")
    public String contactUserName;

    @Json(name="contactUserTel")
    public String contactUserTel;

    @Json(name="address")
    public String address;

    @Json(name="addressDetail")
    public String addressDetail;

    public String getFullAdreess() {
        return address + " " + addressDetail;
    }
}