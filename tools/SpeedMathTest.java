import com.netspeed.pro.core.Fmt;
import com.netspeed.pro.core.SpeedMath;

public class SpeedMathTest {

    static int pass = 0, fail = 0;

    static void check(String name, boolean ok, String detail) {
        if (ok) { pass++; System.out.println("PASS  " + name); }
        else { fail++; System.out.println("FAIL  " + name + "  -> " + detail); }
    }

    static void near(String name, double got, double want, double tol) {
        check(name, Math.abs(got - want) <= tol, "got " + got + " want " + want);
    }

    public static void main(String[] args) {
        long MB = 1024L * 1024L;
        long KB = 1024L;

        // 1. First reading only establishes a baseline: no speed is invented.
        SpeedMath m = new SpeedMath();
        SpeedMath.Delta d = m.update(1000 * MB, 500 * MB, 100 * MB, 1_000_000_000L);
        check("first sample is a baseline, not a speed", !d.valid && d.downBps == 0, "valid=" + d.valid);

        // 2. Steady 1 MB/s stream converges on 1 MB/s.
        long rx = 1000 * MB, tx = 500 * MB, mob = 100 * MB, t = 1_000_000_000L;
        for (int i = 0; i < 6; i++) {
            t += 1_000_000_000L;
            rx += MB; tx += 64 * KB;
            d = m.update(rx, tx, mob, t);
        }
        near("steady 1 MB/s reports 1 MB/s", d.downBps, MB, MB * 0.03);
        near("steady 64 KB/s upload reports 64 KB/s", d.upBps, 64 * KB, 64 * KB * 0.03);

        // 3. Silence is zero immediately, not a decaying tail.
        t += 1_000_000_000L;
        d = m.update(rx, tx, mob, t);
        check("no traffic reads exactly 0", d.valid && d.downBps == 0 && d.upBps == 0, "down=" + d.downBps);

        // 4. Elapsed time is measured, not assumed: a 2.5 s gap halves the rate.
        rx += MB;
        t += 2_500_000_000L;
        d = m.update(rx, tx, mob, t);
        near("rate uses real elapsed time (2.5 s)", d.downBps, (MB / 2.5) * 0.6, MB * 0.05);

        // 5. Wi-Fi / mobile split from the same delta.
        SpeedMath m2 = new SpeedMath();
        m2.update(10 * MB, 1 * MB, 4 * MB, 1_000_000_000L);
        d = m2.update(11 * MB, 1 * MB, 4 * MB + 400 * KB, 2_000_000_000L);
        check("mobile delta is taken from the mobile counter", d.mobileDelta == 400 * KB, "" + d.mobileDelta);
        check("wifi delta is total minus mobile", d.wifiDelta == MB - 400 * KB, "" + d.wifiDelta);

        // 6. Counter rollback (reboot / reset) re-baselines instead of spiking.
        SpeedMath m3 = new SpeedMath();
        m3.update(5 * MB, MB, 0, 1_000_000_000L);
        m3.update(6 * MB, MB, 0, 2_000_000_000L);
        d = m3.update(2 * MB, MB, 0, 3_000_000_000L);
        check("counter rollback yields no speed", !d.valid && d.downBps == 0, "valid=" + d.valid);
        d = m3.update(2 * MB + 512 * KB, MB, 0, 4_000_000_000L);
        check("recovers on the next clean interval", d.valid && d.rawDownBps == 512 * KB, "raw=" + d.rawDownBps);

        // 7. A long gap (sleep / interface change) never becomes a huge spike.
        SpeedMath m4 = new SpeedMath();
        m4.update(1 * MB, 0, 0, 1_000_000_000L);
        d = m4.update(50 * MB, 0, 0, 12_000_000_000L);
        check("11 s gap is re-baselined, not reported", !d.valid && d.downBps == 0, "down=" + d.downBps);

        // 8. Unsupported counters (-1) are ignored.
        SpeedMath m5 = new SpeedMath();
        d = m5.update(-1, -1, -1, 1_000_000_000L);
        check("unsupported counters produce no reading", !d.valid, "valid=" + d.valid);

        // 9. Formatting contract for the UI and the notification.
        check("zero formats as 0 KB/s", Fmt.speed(0).equals("0 KB/s"), Fmt.speed(0));
        check("125 KB/s", Fmt.speed(125 * KB).equals("125 KB/s"), Fmt.speed(125 * KB));
        check("2.45 MB/s", Fmt.speed(2.45 * MB).equals("2.45 MB/s"), Fmt.speed(2.45 * MB));
        check("bytes 1.5 KB", Fmt.bytes(1536).equals("1.5 KB"), Fmt.bytes(1536));
        check("bytes 1.24 GB", Fmt.bytes((long) (1.24 * 1024 * MB)).equals("1.24 GB"),
                Fmt.bytes((long) (1.24 * 1024 * MB)));
        String n = Fmt.notifDownload(125 * KB);
        check("notification text is download only", n.equals("\u2193 125 KB/s")
                && !n.contains("\u2191") && !n.toLowerCase().contains("upload"), n);

        // 10. Compact status-bar icon formatting.
        check("icon: zero is 0 K/s", Fmt.statusValue(0).equals("0")
                && Fmt.statusUnit(0).equals("K/s"), Fmt.statusValue(0) + Fmt.statusUnit(0));
        check("icon: 125 K/s", Fmt.statusValue(125 * KB).equals("125")
                && Fmt.statusUnit(125 * KB).equals("K/s"), Fmt.statusValue(125 * KB));
        check("icon: sub-100 KB keeps one decimal", Fmt.statusValue(45 * KB + 512).equals("45.5"),
                Fmt.statusValue(45 * KB + 512));
        check("icon: 2.4 M/s", Fmt.statusValue((long) (2.44 * MB)).equals("2.4")
                && Fmt.statusUnit((long) (2.44 * MB)).equals("M/s"), Fmt.statusValue((long) (2.44 * MB)));
        check("icon: 3-digit MB rounds", Fmt.statusValue(150L * MB).equals("150"),
                Fmt.statusValue(150L * MB));

        System.out.println("\n" + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
    }
}
