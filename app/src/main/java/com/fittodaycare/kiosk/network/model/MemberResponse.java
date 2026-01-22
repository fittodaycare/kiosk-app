package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

import java.util.List;

public class MemberResponse {

    @Json(name="items")
    public List<Member> items;
}