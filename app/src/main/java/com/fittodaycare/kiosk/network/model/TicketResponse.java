package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

import java.util.List;

public class TicketResponse extends BaseResponse {

    @Json(name="items")
    public List<Ticket> items;

    @Json(name="meta")
    public PageMeta pageMeta;
}