package com.netspeed.pro.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;

import com.netspeed.pro.MainActivity;
import com.netspeed.pro.R;
import com.netspeed.pro.core.Fmt;
import com.netspeed.pro.core.Prefs;
import com.netspeed.pro.core.SpeedMonitor;
import com.netspeed.pro.ui.StatusIcon;

/**
 * Keeps the sampler alive and shows the live download speed in the status bar.
 *
 * The notification carries DOWNLOAD SPEED ONLY - never upload, never anything
 * else. Updates are throttled and skipped when the rendered text is unchanged,
 * so a steady connection costs no extra notification work.
 */
public class SpeedService extends Service implements SpeedMonitor.Listener {

    public static final String ACTION_START = "com.netspeed.pro.START";
    public static final String ACTION_STOP = "com.netspeed.pro.STOP";
    private static final String CHANNEL_ID = "speed_monitor";
    private static final int NOTIF_ID = 1001;
    private static final long MIN_UPDATE_MS = 900;

    public static volatile boolean alive;

    private SpeedMonitor monitor;
    private String lastText = "";
    private long lastPostAt = 0;
    private boolean started;

    public static void start(Context c) {
        Intent i = new Intent(c, SpeedService.class).setAction(ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) c.startForegroundService(i);
        else c.startService(i);
    }

    public static void stop(Context c) {
        c.stopService(new Intent(c, SpeedService.class));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        monitor = SpeedMonitor.get(this);
        startForeground(NOTIF_ID, buildNotification(0));
        started = true;
        alive = true;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            Prefs.setNotifyOn(this, false);
            Prefs.setMonitorOn(this, false);
            if (monitor != null) monitor.stop();
            stopSelf();
            return START_NOT_STICKY;
        }
        monitor.setInterval(Prefs.intervalMs(this));
        monitor.addListener(this);
        monitor.start();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (monitor != null) monitor.removeListener(this);
        started = false;
        alive = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onSpeed(SpeedMonitor.Snapshot s) {
        if (!started) return;
        String text = Fmt.notifDownload(s.downBps);
        long now = SystemClock.elapsedRealtime();
        if (text.equals(lastText) || now - lastPostAt < MIN_UPDATE_MS) return;
        lastText = text;
        lastPostAt = now;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(NOTIF_ID, buildNotification(s.downBps));
    }

    private Notification buildNotification(double downBps) {
        Intent open = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(this, 0, open, flags());

        Intent stop = new Intent(this, SpeedService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop, flags());

        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        if (Prefs.statusIconOn(this)) {
            b.setSmallIcon(StatusIcon.iconFor(Fmt.statusValue(downBps), Fmt.statusUnit(downBps)));
        } else {
            b.setSmallIcon(R.drawable.ic_stat_speed);
        }
        b.setContentTitle("NetSpeed Pro")
                .setContentText(Fmt.notifDownload(downBps))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setLocalOnly(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setColor(0xFF22E1FF)
                .setContentIntent(content)
                .addAction(new Notification.Action.Builder(R.drawable.ic_stat_speed, "Stop", stopPi).build());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }
        return b.build();
    }

    private int flags() {
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        return f;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Speed monitor",
                NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Live download speed in the status bar");
        ch.setShowBadge(false);
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }
}
