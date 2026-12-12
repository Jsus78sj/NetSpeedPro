package com.netspeed.pro.core;

/**
 * Pure, Android-free measurement core.
 *
 * Turns two consecutive cumulative byte-counter readings into a bytes/second
 * figure. Nothing here is simulated: every number comes from the deltas of the
 * counters handed in by TrafficStats.
 *
 * Design rules (see README):
 *  - the first reading, a counter rollback, or a gap longer than 5 s only
 *    re-baselines, and never produces a speed;
 *  - elapsed time is measured in nanoseconds from the caller, so the reported
 *    rate is bytes / real elapsed time, not bytes / expected interval;
 *  - zero incoming traffic is reported as exactly 0 immediately, while a
 *    non-zero rate is eased with an EMA so single-sample jitter cannot make
 *    the number flicker.
 */
public final class SpeedMath {

    /** Result of one update. */
    public static final class Delta {
        public boolean valid;
        public long rxDelta, txDelta, mobileDelta, wifiDelta;
        public double downBps, upBps, rawDownBps, rawUpBps;
        public double dt;
    }

    private long lastRx = -1, lastTx = -1, lastMobile = -1, lastNanos = -1;
    private double smoothDown, smoothUp, rawDown, rawUp;
    private double alpha = 0.6;
    private long maxGapNanos = 5_000_000_000L;

    public void setAlpha(double a) {
        if (a > 0 && a <= 1) alpha = a;
    }

    public void setMaxGapMillis(long ms) {
        if (ms > 0) maxGapNanos = ms * 1_000_000L;
    }

    public void reset() {
        lastRx = lastTx = lastMobile = lastNanos = -1;
        smoothDown = smoothUp = rawDown = rawUp = 0;
    }

    public boolean primed() {
        return lastNanos > 0;
    }

    public double downBps() { return smoothDown; }

    public double upBps() { return smoothUp; }

    public double rawDownBps() { return rawDown; }

    public double rawUpBps() { return rawUp; }

    /**
     * @param rx       cumulative received bytes (TrafficStats.getTotalRxBytes())
     * @param tx       cumulative transmitted bytes
     * @param mobileRx cumulative mobile received bytes
     * @param nanos    monotonic elapsed time (SystemClock.elapsedRealtimeNanos())
     */
    public Delta update(long rx, long tx, long mobileRx, long nanos) {
        Delta d = new Delta();
        if (rx < 0 || tx < 0 || nanos <= 0) return d;   // counters unsupported
        if (mobileRx < 0) mobileRx = 0;

        boolean rollback = rx < lastRx || tx < lastTx || mobileRx < lastMobile;
        long dtN = nanos - lastNanos;
        if (lastNanos < 0 || rollback || dtN <= 0 || dtN > maxGapNanos) {
            lastRx = rx; lastTx = tx; lastMobile = mobileRx; lastNanos = nanos;
            smoothDown = smoothUp = rawDown = rawUp = 0;
            return d;                                    // re-baseline, no speed
        }

        d.dt = dtN / 1_000_000_000.0;
        d.rxDelta = rx - lastRx;
        d.txDelta = tx - lastTx;
        d.mobileDelta = Math.min(mobileRx - lastMobile, d.rxDelta);
        if (d.mobileDelta < 0) d.mobileDelta = 0;
        d.wifiDelta = d.rxDelta - d.mobileDelta;
        if (d.wifiDelta < 0) d.wifiDelta = 0;

        d.rawDownBps = d.rxDelta / d.dt;
        d.rawUpBps = d.txDelta / d.dt;

        if (d.rxDelta == 0) {
            smoothDown = 0;                  // silence is reported as zero at once
        } else {
            smoothDown = smoothDown * (1 - alpha) + d.rawDownBps * alpha;
        }
        if (d.txDelta == 0) {
            smoothUp = 0;
        } else {
            smoothUp = smoothUp * (1 - alpha) + d.rawUpBps * alpha;
        }
        rawDown = d.rawDownBps;
        rawUp = d.rawUpBps;

        d.downBps = smoothDown;
        d.upBps = smoothUp;
        d.valid = true;

        lastRx = rx; lastTx = tx; lastMobile = mobileRx; lastNanos = nanos;
        return d;
    }
}
