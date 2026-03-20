package com.smsforwarder.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Restarts the ForwardingService after the device reboots,
 * so forwarding continues without the user reopening the app.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            PrefsHelper prefs = new PrefsHelper(context);
            if (prefs.isEnabled()) {
                ForwardingService.start(context);
            }
        }
    }
}
