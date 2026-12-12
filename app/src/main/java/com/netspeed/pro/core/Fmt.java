package com.netspeed.pro.core;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Number formatting shared by the UI and the notification. */
public final class Fmt {

    private Fmt() {}

    /** "125 KB/s", "2.45 MB/s", "0 KB/s". */
    public static String speed(double bps) {
        if (bps <= 0.5) return "0 KB/s";
        double kb = bps / 1024.0;
        if (kb >= 1024.0) return trim(kb / 1024.0, 2) + " MB/s";
        if (kb >= 100.0) return Math.round(kb) + " KB/s";
        return trim(kb, 1) + " KB/s";
    }

    /** The numeric part only, for the big gauge readout. */
    public static String speedValue(double bps) {
        if (bps <= 0.5) return "0";
        double kb = bps / 1024.0;
        if (kb >= 1024.0) return trim(kb / 1024.0, 2);
        if (kb >= 100.0) return String.valueOf(Math.round(kb));
        return trim(kb, 1);
    }

    /** The unit that goes with {@link #speedValue(double)}. */
    public static String speedUnit(double bps) {
        return bps / 1024.0 >= 1024.0 ? "MB/s" : "KB/s";
    }

    /** Compact number for the status-bar icon: "125", "2.4", "0". */
    public static String statusValue(double bps) {
        if (bps <= 0.5) return "0";
        double kb = bps / 1024.0;
        if (kb >= 1024.0) {
            double mb = kb / 1024.0;
            return mb >= 100 ? String.valueOf(Math.round(mb)) : trim(mb, 1);
        }
        if (kb >= 100.0) return String.valueOf(Math.round(kb));
        return trim(kb, 1);
    }

    /** Compact unit for the status-bar icon: "K/s" or "M/s". */
    public static String statusUnit(double bps) {
        return bps / 1024.0 >= 1024.0 ? "M/s" : "K/s";
    }

    /** "↓ 125 KB/s" - download only, used by the notification. */
    public static String notifDownload(double bps) {
        return "\u2193 " + speed(bps);
    }

    /** "1.24 GB", "820 MB", "12.4 MB", "640 KB". */
    public static String bytes(long b) {
        if (b < 1024L) return b + " B";
        double kb = b / 1024.0;
        if (kb < 1024.0) return trim(kb, 1) + " KB";
        double mb = kb / 1024.0;
        if (mb < 1024.0) return trim(mb, 1) + " MB";
        return trim(mb / 1024.0, 2) + " GB";
    }

    public static String mb(long b) {
        double mb = b / (1024.0 * 1024.0);
        if (mb < 100) return trim(mb, 1) + " MB";
        return Math.round(mb) + " MB";
    }

    public static String clock(long millis) {
        long s = Math.max(0, millis) / 1000L;
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + sec + "s";
        return sec + "s";
    }

    public static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String dayLabel(String key) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key);
            if (d == null) return key;
            return new SimpleDateFormat("EEE d MMM", Locale.US).format(d);
        } catch (Exception e) {
            return key;
        }
    }

    public static String shortDay(String key) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key);
            if (d == null) return key;
            return new SimpleDateFormat("EEE", Locale.US).format(d);
        } catch (Exception e) {
            return key;
        }
    }

    private static String trim(double v, int decimals) {
        String s = String.format(Locale.US, "%." + decimals + "f", v);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
