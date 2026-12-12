package com.netspeed.pro.core;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;

/** Thin, honest wrapper over the platform's current-network state. */
public final class NetState {

    public static final int NONE = 0;
    public static final int WIFI = 1;
    public static final int MOBILE = 2;
    public static final int ETHERNET = 3;
    public static final int OTHER = 4;

    private NetState() {}

    public static ConnectivityManager cm(Context c) {
        return (ConnectivityManager) c.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    public static int type(Context c) {
        ConnectivityManager cm = cm(c);
        if (cm == null) return NONE;
        try {
            Network n = cm.getActiveNetwork();
            if (n == null) return NONE;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            if (caps == null) return NONE;
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return WIFI;
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return MOBILE;
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return ETHERNET;
            return OTHER;
        } catch (Exception e) {
            return NONE;
        }
    }

    public static boolean connected(Context c) {
        return type(c) != NONE;
    }

    public static String label(int type) {
        switch (type) {
            case WIFI: return "Wi-Fi";
            case MOBILE: return "Mobile data";
            case ETHERNET: return "Ethernet";
            case OTHER: return "Connected";
            default: return "Offline";
        }
    }

    public static String iface(Context c) {
        ConnectivityManager cm = cm(c);
        if (cm == null) return "\u2014";
        try {
            Network n = cm.getActiveNetwork();
            if (n == null) return "\u2014";
            LinkProperties lp = cm.getLinkProperties(n);
            if (lp == null || lp.getInterfaceName() == null) return "\u2014";
            return lp.getInterfaceName();
        } catch (Exception e) {
            return "\u2014";
        }
    }

    /** Legacy call kept for the mobile-generation string on old devices. */
    @SuppressWarnings("deprecation")
    public static String legacyDetail(Context c) {
        ConnectivityManager cm = cm(c);
        if (cm == null) return "";
        try {
            NetworkInfo ni = cm.getActiveNetworkInfo();
            if (ni == null || ni.getSubtypeName() == null) return "";
            return ni.getSubtypeName();
        } catch (Exception e) {
            return "";
        }
    }
}
