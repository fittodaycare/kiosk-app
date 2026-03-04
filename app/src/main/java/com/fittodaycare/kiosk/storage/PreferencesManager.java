package com.fittodaycare.kiosk.storage;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.fittodaycare.kiosk.common.Utils;
import com.fittodaycare.kiosk.network.model.Center;
import com.fittodaycare.kiosk.network.model.ConfigResponse;
import com.fittodaycare.kiosk.network.model.TicketType;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

public class PreferencesManager {

    private static PreferencesManager instance;

    private final SharedPreferences prefs;

    private static final String PREF_NAME = "app_prefs";

    static final String KEY_DEVICE_SECRET = "device_secret";
    static final String KEY_ACCESS_TOKEN = "access_token";
    static final String KEY_REFRESH_TOKEN = "refresh_token";

    static final String KEY_CENTER_ID = "center_id";
    static final String KEY_CENTER_NAME = "center_name";
    static final String KEY_KIOSK_ID = "kiosk_id";
    static final String KEY_COVER_URL = "cover_url";
    static final String KEY_HEADLINE = "headline";
    static final String KEY_SUBTITLE = "subtitle";
    static final String KEY_VAN_TID = "van_tid";
    static final String KEY_TERMS_SERVICE = "terms_service";
    static final String KEY_CONFIG_UPDATE_AT = "config_update_at";

    private List<TicketType> categoryConfig;

    private Center center;

    private PreferencesManager(@NonNull Context context) {
        prefs = context.getApplicationContext()
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized  PreferencesManager getInstance(Context context) {
        if (instance == null) {
            instance = new PreferencesManager(context);
        }
        return instance;
    }

    public void setDeviceSecret(String secret) {
        prefs.edit().putString(KEY_DEVICE_SECRET, secret).apply();
    }

    public String getDeviceSecret() {
        return prefs.getString(KEY_DEVICE_SECRET, null);
    }

    public void saveToken(String access, String refresh) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, access)
            .putString(KEY_REFRESH_TOKEN, refresh)
            .apply();

        JSONObject payload = Utils.decodeJWT(access);
        try {
            prefs.edit()
                .putInt(KEY_CENTER_ID, Integer.parseInt(payload.getString("cid")))
                .putInt(KEY_KIOSK_ID, Integer.parseInt(payload.getString("uid")))
                .apply();
        } catch (JSONException e) {
        }
    }

    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS_TOKEN, null);
    }

    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    public void clearToken() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .apply();
    }

    public void saveConfig(@NonNull ConfigResponse config) {
        prefs.edit()
            .putString(KEY_COVER_URL, config.coverImageUrl)
            .putString(KEY_HEADLINE, config.headline)
            .putString(KEY_SUBTITLE, config.subtitle)
            .putString(KEY_VAN_TID, config.vanTid)
            .putString(KEY_TERMS_SERVICE, config.termsService)
            .putLong(KEY_CONFIG_UPDATE_AT, config.updatedAt.getTime())
            .apply();
    }

    public String getCoverUrl() {
        return prefs.getString(KEY_COVER_URL, null);
    }

    public String getHeadline() {
        return prefs.getString(KEY_HEADLINE, null);
    }

    public String getSubtitle() {
        return prefs.getString(KEY_SUBTITLE, null);
    }

    public int getCenterId() {
        return prefs.getInt(KEY_CENTER_ID, 0);
    }

    public void setCenter(@NonNull Center center) {
        this.center = center;

        prefs.edit()
            .putString(KEY_CENTER_NAME, center.name)
            .apply();
    }

    public String getCenterName() {
        return prefs.getString(KEY_CENTER_NAME, null);
    }

    public Center getCenter() {
        return center;
    }

    public int getKioskId() {
        return prefs.getInt(KEY_KIOSK_ID, 0);
    }

    public String getVanTid() {
        return prefs.getString(KEY_VAN_TID, null);
    }

    public String getTermsService() {
        return prefs.getString(KEY_TERMS_SERVICE, null);
    }

    public void setCategoryConfig(List<TicketType> config) {
        categoryConfig = config;
    }

    public List<TicketType> getCategoryConfig() {
        return categoryConfig;
    }

    public long getConfigUpdateAt() {
        return prefs.getLong(KEY_CONFIG_UPDATE_AT, 0);
    }

    public String getTicketTypeLabel(String code) {
        for (TicketType ticketType : categoryConfig) {
            if (ticketType.code.equals(code)) return ticketType.label;
        }

        return null;
    }
}