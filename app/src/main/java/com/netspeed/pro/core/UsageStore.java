package com.netspeed.pro.core;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Daily Wi-Fi / mobile totals, built by accumulating the real byte deltas that
 * SpeedMonitor measures while monitoring is on. Record format:
 * date|wifiBytes|mobileBytes|peakDownBps|peakUpBps  (one per line, newest last)
 */
public final class UsageStore {

    private static final String KEY = "usage_history";
    private static final int MAX_DAYS = 60;

    public static final class Day {
        public String date = "";
        public long wifi;
        public long mobile;
        public long peakDown;
        public long peakUp;

        public long total() {
            return wifi + mobile;
        }
    }

    private UsageStore() {}

    public static synchronized void addBytes(Context c, long wifi, long mobile, long peakDown, long peakUp) {
        if (wifi <= 0 && mobile <= 0 && peakDown <= 0 && peakUp <= 0) return;
        List<Day> days = read(c);
        String today = Fmt.todayKey();
        Day d = null;
        for (Day x : days) if (x.date.equals(today)) { d = x; break; }
        if (d == null) {
            d = new Day();
            d.date = today;
            days.add(d);
        }
        d.wifi += Math.max(0, wifi);
        d.mobile += Math.max(0, mobile);
        if (peakDown > d.peakDown) d.peakDown = peakDown;
        if (peakUp > d.peakUp) d.peakUp = peakUp;
        while (days.size() > MAX_DAYS) days.remove(0);
        write(c, days);
    }

    public static synchronized Day today(Context c) {
        String key = Fmt.todayKey();
        for (Day d : read(c)) if (d.date.equals(key)) return d;
        Day d = new Day();
        d.date = key;
        return d;
    }

    /** Oldest first, always exactly {@code n} entries, missing days as zero. */
    public static synchronized List<Day> lastDays(Context c, int n) {
        List<Day> all = read(c);
        List<Day> out = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (int i = n - 1; i >= 0; i--) {
            String key = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    .format(new java.util.Date(now - i * 86_400_000L));
            Day found = null;
            for (Day d : all) if (d.date.equals(key)) { found = d; break; }
            if (found == null) {
                found = new Day();
                found.date = key;
            }
            out.add(found);
        }
        return out;
    }

    public static synchronized void resetToday(Context c) {
        List<Day> days = read(c);
        String today = Fmt.todayKey();
        for (int i = 0; i < days.size(); i++) {
            if (days.get(i).date.equals(today)) {
                Day d = new Day();
                d.date = today;
                days.set(i, d);
            }
        }
        write(c, days);
    }

    public static synchronized void clearAll(Context c) {
        sp(c).edit().remove(KEY).apply();
    }

    private static SharedPreferences sp(Context c) {
        return Prefs.sp(c);
    }

    private static List<Day> read(Context c) {
        List<Day> out = new ArrayList<>();
        String raw = sp(c).getString(KEY, "");
        if (raw == null || raw.isEmpty()) return out;
        for (String line : raw.split("\n")) {
            if (line.trim().isEmpty()) continue;
            String[] p = line.split("\\|");
            if (p.length < 3) continue;
            try {
                Day d = new Day();
                d.date = p[0];
                d.wifi = Long.parseLong(p[1]);
                d.mobile = Long.parseLong(p[2]);
                if (p.length > 3) d.peakDown = Long.parseLong(p[3]);
                if (p.length > 4) d.peakUp = Long.parseLong(p[4]);
                out.add(d);
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    private static void write(Context c, List<Day> days) {
        StringBuilder sb = new StringBuilder();
        for (Day d : days) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(d.date).append('|').append(d.wifi).append('|').append(d.mobile)
                    .append('|').append(d.peakDown).append('|').append(d.peakUp);
        }
        sp(c).edit().putString(KEY, sb.toString()).apply();
    }
}
