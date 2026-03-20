package com.smsforwarder.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Central SharedPreferences helper.
 * All settings are stored here and read by SmsReceiver / ForwardingService.
 */
public class PrefsHelper {

    private static final String PREFS_NAME    = "sms_forwarder_prefs";
    private static final String KEY_ENABLED   = "enabled";
    private static final String KEY_KEYWORDS  = "keywords";       // comma-separated
    private static final String KEY_TARGET    = "target_number";
    private static final String KEY_SIM_INDEX = "sim_index";      // 0 = SIM 1, 1 = SIM 2
    private static final String KEY_VIA_SMS   = "via_sms";
    private static final String KEY_VIA_WA    = "via_whatsapp";

    private final SharedPreferences prefs;

    public PrefsHelper(Context context) {
        prefs = context.getApplicationContext()
                       .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // ── Enabled toggle ──────────────────────────────────────────────────────
    public boolean isEnabled() { return prefs.getBoolean(KEY_ENABLED, false); }
    public void setEnabled(boolean v) { prefs.edit().putBoolean(KEY_ENABLED, v).apply(); }

    // ── Keywords ────────────────────────────────────────────────────────────
    public String getKeywordsRaw() { return prefs.getString(KEY_KEYWORDS, ""); }
    public void setKeywordsRaw(String csv) { prefs.edit().putString(KEY_KEYWORDS, csv).apply(); }

    /** Returns a trimmed, lower-case list of non-empty keywords. */
    public List<String> getKeywordList() {
        String raw = getKeywordsRaw().trim();
        if (raw.isEmpty()) return Collections.emptyList();
        String[] parts = raw.split(",");
        for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim().toLowerCase();
        return Arrays.asList(parts);
    }

    // ── Target number ───────────────────────────────────────────────────────
    public String getTargetNumber() { return prefs.getString(KEY_TARGET, ""); }
    public void setTargetNumber(String n) { prefs.edit().putString(KEY_TARGET, n).apply(); }

    // ── SIM index ───────────────────────────────────────────────────────────
    public int getSimIndex() { return prefs.getInt(KEY_SIM_INDEX, 0); }
    public void setSimIndex(int i) { prefs.edit().putInt(KEY_SIM_INDEX, i).apply(); }

    // ── Forward channels ────────────────────────────────────────────────────
    public boolean isViaSms()       { return prefs.getBoolean(KEY_VIA_SMS, true);  }
    public boolean isViaWhatsApp()  { return prefs.getBoolean(KEY_VIA_WA,  false); }
    public void setViaSms(boolean v)      { prefs.edit().putBoolean(KEY_VIA_SMS, v).apply(); }
    public void setViaWhatsApp(boolean v) { prefs.edit().putBoolean(KEY_VIA_WA, v).apply(); }
}
