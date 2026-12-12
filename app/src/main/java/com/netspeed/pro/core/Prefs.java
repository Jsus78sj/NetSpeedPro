package com.netspeed.pro.core;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {

    public static final String FILE = "netspeed_pro";
    private static final String K_MONITOR = "monitor_on";
    private static final String K_NOTIFY = "notify_on";
    private static final String K_INTERVAL = "interval_ms";
    private static final String K_STATUS_ICON = "status_icon";

    private Prefs() {}

    public static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean monitorOn(Context c) {
        return sp(c).getBoolean(K_MONITOR, true);
    }

    public static void setMonitorOn(Context c, boolean v) {
        sp(c).edit().putBoolean(K_MONITOR, v).apply();
    }

    public static boolean notifyOn(Context c) {
        return sp(c).getBoolean(K_NOTIFY, false);
    }

    public static void setNotifyOn(Context c, boolean v) {
        sp(c).edit().putBoolean(K_NOTIFY, v).apply();
    }

    /** Show the numeric speed itself as the status-bar icon. */
    public static boolean statusIconOn(Context c) {
        return sp(c).getBoolean(K_STATUS_ICON, false);
    }

    public static void setStatusIconOn(Context c, boolean v) {
        sp(c).edit().putBoolean(K_STATUS_ICON, v).apply();
    }

    public static int intervalMs(Context c) {
        return sp(c).getInt(K_INTERVAL, 1000);
    }

    public static void setIntervalMs(Context c, int v) {
        sp(c).edit().putInt(K_INTERVAL, v).apply();
    }
}
