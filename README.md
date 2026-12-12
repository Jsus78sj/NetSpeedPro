# NetSpeed Pro

A premium Android network monitor: live download speed, Wi-Fi/mobile data usage,
history charts, and a persistent status-bar notification that shows the
**download speed only**.

* `com.netspeed.pro` · minSdk 26 (Android 8) · targetSdk 34 · no third-party libraries
* Kotlin-free, AndroidX-free: plain Java + custom `Canvas` views, so the APK is ~53 KB

## What the app does

**Dashboard** – animated 270° gauge with a gradient arc, bloom and tick ring; the big
readout is the current download speed. Upload speed and session peak sit underneath the
gauge. Below: a live 60-second throughput chart (download area + dashed upload line,
touch to scrub), today's Wi-Fi/mobile consumption with capacity bars, and connection
details (network type, interface name, session bytes).

**Statistics** – 7-day stacked bar chart (Wi-Fi vs mobile) with tap-to-select, today's
split, speed record, and a day-by-day history list.

**Settings** – monitoring switch, sampling interval (1 s / 2 s / 3 s), notification
switch, reset today / clear history, build stamp.

## Measurement accuracy

All numbers come from `TrafficStats` byte counters and `SystemClock.elapsedRealtimeNanos()`.
Nothing is simulated, seeded or randomised. The rules live in
`core/SpeedMath.java`, which has no Android dependency and is unit-tested on the JVM
(`tools/run-tests.sh`):

1. **Rate = real bytes / real elapsed time.** The denominator is the measured
   nanosecond delta between two readings, not the expected interval, so a late or
   early sample cannot inflate the number.
2. **The first reading is only a baseline.** No speed is invented before two
   readings exist.
3. **Counter rollback re-baselines.** If a counter goes backwards (reboot, counter
   reset), that sample produces no speed and the next interval measures from the
   new baseline.
4. **Gaps are re-baselined.** A gap longer than 5 s (doze, sleep, interface change)
   is treated as a new baseline instead of becoming a spike.
5. **Silence is zero, instantly.** A zero byte delta is reported as exactly
   `0 KB/s` with no decay tail.
6. **Jitter is eased, not invented.** Non-zero rates pass through an EMA
   (`alpha = 0.6`), which settles in about two samples at 1 s — enough to stop
   flicker without a visible lag.
7. **Network changes reset the baseline.** A `registerDefaultNetworkCallback`
   listener re-baselines on `onAvailable`, `onLost` and `onCapabilitiesChanged`,
   so switching Wi-Fi ⇄ mobile never shows a false spike.
8. **Wi-Fi vs mobile split** comes from `getTotalRxBytes()` and
   `getMobileRxBytes()` on the same delta; Wi-Fi is the difference, clamped so a
   counter race cannot produce a negative.
9. **Daily totals** accumulate the same deltas while monitoring runs, flushed to
   `SharedPreferences` every 5 s (and on stop) to keep flash writes low.
10. **Unsupported counters** (`TrafficStats.UNSUPPORTED`, i.e. `-1`) are ignored
    rather than rendered as a fake rate.

## Notification policy

The notification and status bar show the **download speed only**:

```
NetSpeed Pro
↓ 125 KB/s
```

* Upload speed is never sent to the notification — it lives in the dashboard and
  statistics only.
* Updates are throttled to one per 900 ms and skipped when the rendered text has
  not changed, so a steady connection costs no extra notification work.
* The notification is ongoing while monitoring is enabled, uses a silent
  `IMPORTANCE_LOW` channel, and carries a single **Stop** action.
* The foreground service type is `dataSync` with the matching permission.

## Build

**Android Studio** – open this folder, let Gradle sync, run `app`.

**Command line, no Gradle** – needs JDK 17, Android SDK build-tools 34.0.0 and
platform 34:

```bash
ANDROID_SDK_ROOT=/path/to/Android/Sdk ./build.sh
# -> build/NetSpeedPro.apk
```

`build.sh` runs `aapt2 compile/link → javac → d8 → zipalign → apksigner` and signs
with `keystore/netspeed.jks` (store/key password `netspeed123`, alias `netspeed`).
**Replace that key with your own release key before publishing.**

**Tests**

```bash
./tools/run-tests.sh
```

## Install

```bash
adb install -r build/NetSpeedPro.apk
```

or copy the APK to the phone and open it (allow installing unknown apps for your
file manager).

## Layout

```
app/src/main/java/com/netspeed/pro/
  MainActivity.java            screens, insets, service/permission wiring
  core/SpeedMath.java          pure measurement core (unit-tested)
  core/SpeedMonitor.java       sampler thread, network callback, session/daily totals
  core/UsageStore.java         per-day Wi-Fi/mobile history
  core/Prefs.java              settings
  core/NetState.java           active network type + interface name
  core/Fmt.java                speed/byte formatting
  service/SpeedService.java    foreground service + download-only notification
  screens/…                    dashboard, statistics, settings
  ui/…                         aurora background, glass card, gauge, charts,
                               meter bar, switch, bottom navigation
```
