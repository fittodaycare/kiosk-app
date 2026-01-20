package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class PageMeta {

    @Json(name="currentPage")
    public int currentPage;

    @Json(name="itemCount")
    public int itemCount;

    @Json(name="itemsPerPage")
    public int itemsPerPage;

    @Json(name="totalItems")
    public int totalItems;

    @Json(name="totalPages")
    public int totalPages;
}