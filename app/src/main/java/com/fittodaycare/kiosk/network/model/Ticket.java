package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class Ticket {

    @Json(name="cp_center_prod_id")
    public int id;

    @Json(name="cp_namee")
    public String name;

    @Json(name="cp_prod_type_cd")
    public String productType;

    @Json(name="cp_center_prod_ver")
    public int productVersion;

    @Json(name="cp_prod_comment")
    public String comment;

    @Json(name="cp_ticket_type_cd")
    public String ticketType;

    @Json(name="cp_sell_price")
    public int price;

    @Json(name="cp_cover_image_url")
    public String coverImageUrl;

    @Json(name="cp_period_type_cd")
    public String periodType;

    @Json(name="cp_period_cnt")
    public int periodCount;

    @Json(name="cp_less_cnt")
    public int lessonCount;

    @Json(name="cp_less_cnt_type_cd")
    public String lessonCountType;

    public String getDurationLabel() {
        String duration = "";

        if (!ticketType.equals("S") && !ticketType.equals("L")) {
            if (lessonCountType.equals("U")) {
                duration = "무제한";
            } else {
                duration = String.format("%d회", lessonCount);
            }

            duration += " / ";
        }
        duration += String.format("%s%s", periodCount, periodType.equals("M") ? "개월" : "일");

        return duration;
    }
}