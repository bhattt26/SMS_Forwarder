package com.smsforwarder.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

/**
 * Foreground Service that keeps the process alive so SmsReceiver
 * continues to work even when the app is swiped away.
 */
public class ForwardingService extends Service {

    public static final String ACTION_START = "START";
    public static final String ACTION_STOP  = "STOP";

    private static final String CHANNEL_ID   = "sms_forwarder_channel";
    private static final int    NOTIF_ID     = 1001;

    // ── Lifecycle ───────────────────────────────────────────────────────────

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }

        createNotificationChannel();
        startForeground(NOTIF_ID, buildNotification());
        return START_STICKY; // Restart automatically if killed
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    // ── Notification ────────────────────────────────────────────────────────

    private Notification buildNotification() {
        Intent openApp = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("SMS Forwarder Active")
                .setContentText("Watching for keyword matches…")
                .setSmallIcon(android.R.drawable.sym_action_chat)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "SMS Forwarder",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Keeps SMS forwarding running in the background");
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    // ── Static helpers ──────────────────────────────────────────────────────

    public static void start(Context context) {
        Intent intent = new Intent(context, ForwardingService.class);
        intent.setAction(ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    public static void stop(Context context) {
        Intent intent = new Intent(context, ForwardingService.class);
        intent.setAction(ACTION_STOP);
        context.startService(intent);
    }
}
