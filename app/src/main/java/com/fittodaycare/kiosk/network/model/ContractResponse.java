package com.fittodaycare.kiosk.network.model;

import com.squareup.moshi.Json;

public class ContractResponse {

    @Json(name="centerContractId")
    public int contractId;

    @Json(name="contractType")
    public String contractType;
}