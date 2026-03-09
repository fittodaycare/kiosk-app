package com.fittodaycare.kiosk.network;

import com.fittodaycare.kiosk.network.model.AuthResponse;
import com.fittodaycare.kiosk.network.model.Center;
import com.fittodaycare.kiosk.network.model.ConfigResponse;
import com.fittodaycare.kiosk.network.model.ContractResponse;
import com.fittodaycare.kiosk.network.model.DoorQrResponse;
import com.fittodaycare.kiosk.network.model.MemberResponse;
import com.fittodaycare.kiosk.network.model.PrivacyPolicy;
import com.fittodaycare.kiosk.network.model.SignupResponse;
import com.fittodaycare.kiosk.network.model.TicketResponse;

import java.util.List;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

public interface ApiInterface {

    @POST("auth")
    Call<AuthResponse> authenticate(@Body Map<String, Object> body);

    @GET("center/0/kiosk/config")
    Call<ConfigResponse> getConfig();

    @GET("center/{centerId}")
    Call<Center> getCenter(@Path("centerId") int centerId);

    @GET("customer-app/center/0/setting/person-info/lastest")
    Call<List<PrivacyPolicy>> getPrivacyPolicy();

    @GET("center/0/customer")
    Call<MemberResponse> searchMember(@QueryMap Map<String, Object> queries);

    @GET("center/0/product/ticket")
    Call<TicketResponse> searchTicket(@QueryMap Map<String, Object> queries);

    @GET("center/0/customer/phone/{phone}/duplicate")
    Call<ResponseBody> existsByPhoneNumber(@Path("phone") String phoneNumber, @Query("parentTelNoYn") boolean parentTelNoYn);

    @POST("customer-app/my/0/send/sms/auth")
    Call<ResponseBody> sendPhoneAuthCode(@Body Map<String, Object> body);

    @GET("customer-app/my/0/auth/sms/check/authno")
    Call<ResponseBody> verifyPhoneCode(@QueryMap Map<String, Object> queries);

    @POST("center/0/customer")
    Call<SignupResponse> registerUser(@Body Map<String, Object> body);

    @POST("center/{centerId}/customer/{customerId}/contract")
    Call<ContractResponse> createContract(@Path("centerId") int centerId, @Path("customerId") int customerId, @Body Map<String, Object> body);

    @POST("center/{centerId}/door/qr")
    Call<DoorQrResponse> createQr(@Path("centerId") int centerId, @Body Map<String, Object> body);
}