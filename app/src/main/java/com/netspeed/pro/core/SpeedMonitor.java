package com.netspeed.pro.core;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.TrafficStats;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Process-wide measurement engine.
 *
 * Every number it publishes comes from TrafficStats byte counters and a
 * monotonic nanosecond clock. Nothing is simulated, seeded or randomised.
 */
public final class SpeedMonitor {

    public interface Listener {
        void onSpeed(Snapshot s);
    }

    /** Immutable-ish view of the latest measurement. */
    public static final class Snapshot {
        public double downBps, upBps, rawDownBps, rawUpBps;
        public long peakDownBps, peakUpBps;
        public long sessionRx, sessionTx;
        public long todayWifi, todayMobile;
        public int netType = NetState.NONE;
        public String iface = "\u2014";
        public boolean connected;
        public boolean available = true;
        public boolean running;
        public long elapsedMs;
        public long atMillis = System.currentTimeMillis();
    }

    private static volatile SpeedMonitor instance;

    public static SpeedMonitor get(Context c) {
        if (instance == null) {
            synchronized (SpeedMonitor.class) {
                if (instance == null) instance = new SpeedMonitor(c.getApplicationContext());
            }
        }
        return instance;
    }

    private final Context app;
    private final SpeedMath math = new SpeedMath();
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Handler main = new Handler(Looper.getMainLooper());

    private HandlerThread thread;
    private Handler worker;
    private ConnectivityManager.NetworkCallback callback;

    private volatile boolean running;
    private volatile Snapshot latest = new Snapshot();

    private int intervalMs = 1000;
    private long sessionRx, sessionTx;
    private double peakDown, peakUp;
    private long startNanos;
    private long pendingWifi, pendingMobile;
    private int ticksSinceFlush;
    private String peakDay = "";

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            tick();
            if (running && worker != null) worker.postDelayed(this, intervalMs);
        }
    };

    private SpeedMonitor(Context app) {
        this.app = app;
        this.intervalMs = Prefs.intervalMs(app);
    }

    public void setInterval(int ms) {
        intervalMs = Math.max(500, ms);
        if (running && worker != null) {
            worker.removeCallbacks(tickRunnable);
            worker.postDelayed(tickRunnable, intervalMs);
        }
    }

    public void start() {
        if (running) return;
        running = true;
        thread = new HandlerThread("netspeed-sampler", Process.THREAD_PRIORITY_BACKGROUND);
        thread.start();
        worker = new Handler(thread.getLooper());
        math.reset();
        sessionRx = 0;
        sessionTx = 0;
        peakDown = 0;
        peakUp = 0;
        pendingWifi = 0;
        pendingMobile = 0;
        ticksSinceFlush = 0;
        peakDay = Fmt.todayKey();
        startNanos = SystemClock.elapsedRealtimeNanos();
        registerNetworkCallback();
        worker.post(tickRunnable);
    }

    public void stop() {
        running = false;
        flushUsage();
        if (worker != null) {
            worker.removeCallbacks(tickRunnable);
            worker = null;
        }
        if (thread != null) {
            thread.quitSafely();
            thread = null;
        }
        unregisterNetworkCallback();
        Snapshot s = copy(latest);
        s.running = false;
        s.downBps = 0;
        s.upBps = 0;
        latest = s;
        dispatch(s);
    }

    public boolean isRunning() {
        return running;
    }

    public Snapshot snapshot() {
        return latest;
    }

    public void addListener(Listener l) {
        if (l == null || listeners.contains(l)) return;
        listeners.add(l);
        final Listener ref = l;
        main.post(new Runnable() {
            @Override public void run() { ref.onSpeed(latest); }
        });
    }

    public void removeListener(Listener l) {
        listeners.remove(l);
    }

    /** Forces a fresh reading, used when the dashboard becomes visible. */
    public void poke() {
        if (running && worker != null) {
            worker.removeCallbacks(tickRunnable);
            worker.post(tickRunnable);
        }
    }

    private void tick() {
        long nanos = SystemClock.elapsedRealtimeNanos();
        long rx = TrafficStats.getTotalRxBytes();
        long tx = TrafficStats.getTotalTxBytes();
        long mrx = TrafficStats.getMobileRxBytes();

        boolean available = rx >= 0 && tx >= 0;
        SpeedMath.Delta d = math.update(rx, tx, mrx, nanos);
        if (d.valid) {
            sessionRx += d.rxDelta;
            sessionTx += d.txDelta;
            pendingWifi += d.wifiDelta;
            pendingMobile += d.mobileDelta;
            if (d.downBps > peakDown) peakDown = d.downBps;
            if (d.upBps > peakUp) peakUp = d.upBps;
            ticksSinceFlush++;
            if (ticksSinceFlush >= 5) flushUsage();
        }

        int type = NetState.type(app);
        Snapshot s = new Snapshot();
        s.downBps = d.valid ? d.downBps : 0;
        s.upBps = d.valid ? d.upBps : 0;
        s.rawDownBps = d.rawDownBps;
        s.rawUpBps = d.rawUpBps;
        s.peakDownBps = (long) peakDown;
        s.peakUpBps = (long) peakUp;
        s.sessionRx = sessionRx;
        s.sessionTx = sessionTx;
        UsageStore.Day today = UsageStore.today(app);
        s.todayWifi = today.wifi + pendingWifi;
        s.todayMobile = today.mobile + pendingMobile;
        s.netType = type;
        s.iface = NetState.iface(app);
        s.connected = type != NetState.NONE;
        s.available = available;
        s.running = running;
        s.elapsedMs = (nanos - startNanos) / 1_000_000L;
        latest = s;
        dispatch(s);
    }

    private void flushUsage() {
        if (pendingWifi == 0 && pendingMobile == 0) {
            ticksSinceFlush = 0;
            return;
        }
        String today = Fmt.todayKey();
        if (!today.equals(peakDay)) {
            peakDay = today;
            peakDown = 0;
            peakUp = 0;
        }
        UsageStore.addBytes(app, pendingWifi, pendingMobile, (long) peakDown, (long) peakUp);
        pendingWifi = 0;
        pendingMobile = 0;
        ticksSinceFlush = 0;
    }

    private void dispatch(final Snapshot s) {
        if (listeners.isEmpty()) return;
        main.post(new Runnable() {
            @Override
            public void run() {
                for (Listener l : listeners) {
                    try {
                        l.onSpeed(s);
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
    }

    private static Snapshot copy(Snapshot s) {
        Snapshot n = new Snapshot();
        n.downBps = s.downBps;
        n.upBps = s.upBps;
        n.rawDownBps = s.rawDownBps;
        n.rawUpBps = s.rawUpBps;
        n.peakDownBps = s.peakDownBps;
        n.peakUpBps = s.peakUpBps;
        n.sessionRx = s.sessionRx;
        n.sessionTx = s.sessionTx;
        n.todayWifi = s.todayWifi;
        n.todayMobile = s.todayMobile;
        n.netType = s.netType;
        n.iface = s.iface;
        n.connected = s.connected;
        n.available = s.available;
        n.running = s.running;
        n.elapsedMs = s.elapsedMs;
        return n;
    }

    private void registerNetworkCallback() {
        try {
            ConnectivityManager cm = NetState.cm(app);
            if (cm == null) return;
            callback = new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network network) { rebaseline(); }
                @Override public void onLost(Network network) { rebaseline(); }
                @Override public void onCapabilitiesChanged(Network network, android.net.NetworkCapabilities caps) { rebaseline(); }
            };
            cm.registerDefaultNetworkCallback(callback);
        } catch (Exception ignored) {
        }
    }

    private void unregisterNetworkCallback() {
        if (callback == null) return;
        try {
            ConnectivityManager cm = NetState.cm(app);
            if (cm != null) cm.unregisterNetworkCallback(callback);
        } catch (Exception ignored) {
        }
        callback = null;
    }

    /**
     * Interface changed: drop the baseline so the next reading measures the new
     * interface from zero instead of reporting a spike or a stale value.
     */
    private void rebaseline() {
        if (worker == null) return;
        worker.post(new Runnable() {
            @Override
            public void run() {
                math.reset();
                if (running) {
                    worker.removeCallbacks(tickRunnable);
                    worker.postDelayed(tickRunnable, 250);
                }
            }
        });
    }
}
