package com.netspeed.pro;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

import com.netspeed.pro.core.Prefs;
import com.netspeed.pro.core.SpeedMonitor;
import com.netspeed.pro.screens.DashboardScreen;
import com.netspeed.pro.screens.SettingsScreen;
import com.netspeed.pro.screens.StatsScreen;
import com.netspeed.pro.service.SpeedService;
import com.netspeed.pro.ui.AuroraBackgroundView;
import com.netspeed.pro.ui.BottomNav;
import com.netspeed.pro.ui.Ui;

public class MainActivity extends Activity implements SpeedMonitor.Listener {

    public static final String VERSION = "1.1.0";
    public static final String BUILD = VERSION + " (2026.12.13)";
    private static final int REQ_NOTIF = 71;

    private FrameLayout root, host;
    private BottomNav nav;
    private DashboardScreen dash;
    private StatsScreen stats;
    private SettingsScreen settings;
    private int tab = 0;
    private boolean pendingNotify;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        root = new FrameLayout(this);
        root.addView(new AuroraBackgroundView(this),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));

        host = new FrameLayout(this);
        root.addView(host, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        dash = new DashboardScreen(this);
        stats = new StatsScreen(this);
        settings = new SettingsScreen(this);
        host.addView(dash.view(), fill());
        host.addView(stats.view(), fill());
        host.addView(settings.view(), fill());

        nav = new BottomNav(this);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(64));
        nlp.gravity = android.view.Gravity.BOTTOM;
        nlp.leftMargin = Ui.dp(16);
        nlp.rightMargin = Ui.dp(16);
        nlp.bottomMargin = Ui.dp(14);
        root.addView(nav, nlp);
        nav.setOnTab(i -> show(i, true));

        applyInsets();
        setContentView(root);
        show(0, false);
    }

    private FrameLayout.LayoutParams fill() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
    }

    private void applyInsets() {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = 0, bottom = 0;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars());
                top = i.top;
                bottom = i.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            host.setPadding(0, top, 0, 0);
            FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) nav.getLayoutParams();
            p.bottomMargin = Ui.dp(14) + bottom;
            nav.setLayoutParams(p);
            return insets;
        });
    }

    private void show(int index, boolean animate) {
        tab = index;
        View target = index == 0 ? dash.view() : index == 1 ? stats.view() : settings.view();
        for (int i = 0; i < 3; i++) {
            View v = i == 0 ? dash.view() : i == 1 ? stats.view() : settings.view();
            v.setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        nav.setSelected(index, animate);
        if (animate) {
            target.setAlpha(0f);
            target.setTranslationY(Ui.dp(16));
            target.animate().alpha(1f).translationY(0f).setDuration(340)
                    .setInterpolator(new DecelerateInterpolator(1.4f)).start();
        } else {
            target.setAlpha(1f);
            target.setTranslationY(0f);
        }
        if (index == 0) dash.onShow();
        else if (index == 1) stats.onShow();
        else settings.onShow();
    }

    @Override
    protected void onStart() {
        super.onStart();
        SpeedMonitor.get(this).addListener(this);
        if (Prefs.monitorOn(this)) {
            if (Prefs.notifyOn(this) && canNotify()) {
                SpeedService.start(this);
            } else {
                SpeedMonitor.get(this).setInterval(Prefs.intervalMs(this));
                SpeedMonitor.get(this).start();
            }
        }
        dash.onShow();
    }

    @Override
    protected void onStop() {
        super.onStop();
        SpeedMonitor.get(this).removeListener(this);
        if (!SpeedService.alive) SpeedMonitor.get(this).stop();
    }

    @Override
    public void onSpeed(SpeedMonitor.Snapshot s) {
        dash.update(s);
        stats.onSpeed(s);
    }

    public void setMonitoringEnabled(boolean on) {
        Prefs.setMonitorOn(this, on);
        if (on) {
            SpeedMonitor.get(this).setInterval(Prefs.intervalMs(this));
            if (Prefs.notifyOn(this) && canNotify()) SpeedService.start(this);
            else SpeedMonitor.get(this).start();
        } else {
            Prefs.setNotifyOn(this, false);
            SpeedService.stop(this);
            SpeedMonitor.get(this).stop();
        }
        settings.refresh();
        dash.onShow();
    }

    public void setNotificationEnabled(boolean on) {
        if (on && !canNotify()) {
            pendingNotify = true;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            }
            return;
        }
        Prefs.setNotifyOn(this, on);
        if (on) {
            Prefs.setMonitorOn(this, true);
            SpeedService.start(this);
        } else {
            SpeedService.stop(this);
            if (Prefs.monitorOn(this)) SpeedMonitor.get(this).start();
        }
        settings.refresh();
    }

    public void setStatusIconEnabled(boolean on) {
        Prefs.setStatusIconOn(this, on);
        if (on && (!Prefs.notifyOn(this) || !SpeedService.alive)) {
            // The icon lives in the notification slot: turn the notification
            // on too, which asks for the permission when Android requires it.
            setNotificationEnabled(true);
        }
        settings.refresh();
    }

    public void setInterval(int ms) {
        Prefs.setIntervalMs(this, ms);
        SpeedMonitor.get(this).setInterval(ms);
    }

    public void refreshScreens() {
        stats.refresh();
        dash.onShow();
    }

    private boolean canNotify() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;
        return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (pendingNotify && granted) {
                pendingNotify = false;
                setNotificationEnabled(true);
            } else {
                pendingNotify = false;
                Prefs.setNotifyOn(this, false);
                settings.refresh();
                android.widget.Toast.makeText(this,
                        "Allow notifications to show the speed in the status bar",
                        android.widget.Toast.LENGTH_LONG).show();
            }
        }
    }
}
