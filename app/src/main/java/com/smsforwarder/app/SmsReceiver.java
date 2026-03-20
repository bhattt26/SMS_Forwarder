package com.smsforwarder.app;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.telephony.SmsMessage;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Listens for every incoming SMS.
 * If the app is enabled AND the message body contains at least one configured
 * keyword, it forwards the message via SMS and/or WhatsApp.
 */
public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG    = "SmsForwarder";
    private static final String ACTION = "android.provider.Telephony.SMS_RECEIVED";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ACTION.equals(intent.getAction())) return;

        PrefsHelper prefs = new PrefsHelper(context);

        // App must be enabled
        if (!prefs.isEnabled()) return;

        // Must have a target number
        String targetNumber = prefs.getTargetNumber().trim();
        if (targetNumber.isEmpty()) {
            Log.w(TAG, "No target number set — skipping.");
            return;
        }

        // Build the full message body from PDU bundles
        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        Object[] pdus = (Object[]) bundle.get("pdus");
        String format  = bundle.getString("format", "3gpp");
        if (pdus == null || pdus.length == 0) return;

        StringBuilder bodyBuilder = new StringBuilder();
        String sender = "";
        for (Object pdu : pdus) {
            SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu, format);
            if (sender.isEmpty()) sender = sms.getOriginatingAddress();
            bodyBuilder.append(sms.getMessageBody());
        }
        String body = bodyBuilder.toString();

        Log.d(TAG, "SMS received from " + sender + ": " + body);

        // Keyword match (case-insensitive)
        List<String> keywords = prefs.getKeywordList();
        if (!keywords.isEmpty() && !containsKeyword(body, keywords)) {
            Log.d(TAG, "No keyword match — not forwarding.");
            return;
        }

        String forwardText = "[Forwarded from " + sender + "]\n" + body;
        Log.i(TAG, "Keyword matched! Forwarding to " + targetNumber);

        if (prefs.isViaSms()) {
            sendViaSms(context, targetNumber, forwardText, prefs.getSimIndex());
        }
        if (prefs.isViaWhatsApp()) {
            sendViaWhatsApp(context, targetNumber, forwardText);
        }
    }

    // ── Keyword matching ────────────────────────────────────────────────────

    private boolean containsKeyword(String body, List<String> keywords) {
        String lower = body.toLowerCase();
        for (String kw : keywords) {
            if (!kw.isEmpty() && lower.contains(kw)) return true;
        }
        return false;
    }

    // ── SMS forwarding via selected SIM ─────────────────────────────────────

    @SuppressLint("MissingPermission")
    private void sendViaSms(Context context, String number, String text, int simIndex) {
        try {
            SmsManager smsManager;

            SubscriptionManager subscriptionManager =
                    (SubscriptionManager) context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);

            List<SubscriptionInfo> subs = subscriptionManager.getActiveSubscriptionInfoList();

            if (subs != null && simIndex < subs.size()) {
                int subId = subs.get(simIndex).getSubscriptionId();
                smsManager = SmsManager.getSmsManagerForSubscriptionId(subId);
                Log.d(TAG, "Sending via SIM " + (simIndex + 1) + " (subId=" + subId + ")");
            } else {
                // Fallback to default SIM
                smsManager = SmsManager.getDefault();
                Log.w(TAG, "SIM " + (simIndex + 1) + " not found, using default SIM.");
            }

            // Split long messages automatically
            ArrayList<String> parts = smsManager.divideMessage(text);
            smsManager.sendMultipartTextMessage(number, null, parts, null, null);
            Log.i(TAG, "SMS forwarded successfully to " + number);

        } catch (Exception e) {
            Log.e(TAG, "SMS send failed: " + e.getMessage(), e);
        }
    }

    // ── WhatsApp forwarding ──────────────────────────────────────────────────
    // Note: This opens WhatsApp with the message pre-filled.
    // Fully silent background sending is not possible on stock Android
    // without WhatsApp Business API.

    private void sendViaWhatsApp(Context context, String number, String text) {
        try {
            // Strip non-digits from number, add country code if missing
            String cleaned = number.replaceAll("[^\\d+]", "");

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(android.net.Uri.parse(
                    "https://api.whatsapp.com/send?phone=" + cleaned +
                    "&text=" + android.net.Uri.encode(text)
            ));
            intent.setPackage("com.whatsapp");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            Log.i(TAG, "WhatsApp intent launched for " + cleaned);
        } catch (Exception e) {
            Log.e(TAG, "WhatsApp launch failed: " + e.getMessage(), e);
        }
    }
}
