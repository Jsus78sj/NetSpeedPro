package com.netspeed.pro.screens;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.netspeed.pro.MainActivity;
import com.netspeed.pro.core.Prefs;
import com.netspeed.pro.core.UsageStore;
import com.netspeed.pro.ui.GlassCard;
import com.netspeed.pro.ui.PremiumSwitch;
import com.netspeed.pro.ui.Ui;

public class SettingsScreen {

    private final MainActivity host;
    private final Context c;
    private final ScrollView scroll;
    private final LinearLayout content;

    private PremiumSwitch monitorSwitch, notifySwitch, statusIconSwitch;
    private TextView[] segs;
    private final int[] intervals = {1000, 2000, 3000};

    public SettingsScreen(MainActivity host) {
        this.host = host;
        this.c = host;
        scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        content = Ui.col(c);
        content.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(100));
        scroll.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        build();
    }

    public View view() {
        return scroll;
    }

    private void build() {
        LinearLayout head = Ui.col(c);
        head.addView(Ui.text(c, "Settings", 25f, Ui.TEXT, Ui.light()));
        TextView sub = Ui.text(c, "Precision monitoring, on your terms", 11.5f, Ui.DIM, Ui.regular());
        LinearLayout.LayoutParams p = Ui.lp(-2, -2);
        p.topMargin = Ui.dp(4);
        head.addView(sub, p);
        content.addView(head);

        content.addView(card(monitorCard(), 16));
        content.addView(card(notifyCard(), 14));
        content.addView(card(dataCard(), 14));
        content.addView(card(aboutCard(), 14));
        content.addView(card(footer(), 18));
        refresh();
    }

    private View monitorCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, "MONITORING", 10f, Ui.DIM));
        box.addView(Ui.spacer(c, 12));

        LinearLayout row = Ui.row(c);
        LinearLayout text = Ui.col(c);
        text.addView(Ui.text(c, "Live monitoring", 13f, Ui.TEXT, Ui.medium()));
        text.addView(Ui.text(c, "Reads Android TrafficStats counters", 10.5f, Ui.FAINT, Ui.regular()));
        row.addView(text, Ui.lp(0, -2, 1f));
        monitorSwitch = new PremiumSwitch(c);
        monitorSwitch.setOnChange(v -> host.setMonitoringEnabled(v));
        row.addView(monitorSwitch);
        box.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        box.addView(Ui.hairline(c), hairlineTop(16));

        LinearLayout row2 = Ui.row(c);
        LinearLayout t2 = Ui.col(c);
        t2.addView(Ui.text(c, "Update interval", 13f, Ui.TEXT, Ui.medium()));
        t2.addView(Ui.text(c, "Sampling window", 10.5f, Ui.FAINT, Ui.regular()));
        row2.addView(t2, Ui.lp(0, -2, 1f));
        row2.addView(segment());
        LinearLayout.LayoutParams r2 = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        r2.topMargin = Ui.dp(16);
        box.addView(row2, r2);

        card.addView(box);
        return card;
    }

    private View segment() {
        LinearLayout box = Ui.row(c);
        box.setBackground(Ui.pill(0x14FFFFFF));
        box.setPadding(Ui.dp(3), Ui.dp(3), Ui.dp(3), Ui.dp(3));
        String[] labels = {"1 s", "2 s", "3 s"};
        segs = new TextView[3];
        for (int i = 0; i < 3; i++) {
            TextView t = Ui.text(c, labels[i], 10.5f, Ui.DIM, Ui.medium());
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(11), Ui.dp(6), Ui.dp(11), Ui.dp(6));
            final int idx = i;
            t.setOnClickListener(v -> {
                host.setInterval(intervals[idx]);
                paintSegment(idx);
            });
            segs[i] = t;
            box.addView(t);
        }
        return box;
    }

    private void paintSegment(int active) {
        for (int i = 0; i < segs.length; i++) {
            if (i == active) {
                GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{Ui.CYAN, Ui.ROYAL});
                g.setCornerRadius(Ui.dpf(999));
                segs[i].setBackground(g);
                segs[i].setTextColor(0xFF05070F);
            } else {
                segs[i].setBackground(null);
                segs[i].setTextColor(Ui.DIM);
            }
        }
    }

    private View notifyCard() {
        GlassCard card = new GlassCard(c);
        card.setAccent(Ui.PURPLE);
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, "STATUS BAR", 10f, Ui.DIM));
        box.addView(Ui.spacer(c, 12));

        LinearLayout row = Ui.row(c);
        LinearLayout text = Ui.col(c);
        text.addView(Ui.text(c, "Speed in notification", 13f, Ui.TEXT, Ui.medium()));
        text.addView(Ui.text(c, "Download speed only", 10.5f, Ui.FAINT, Ui.regular()));
        row.addView(text, Ui.lp(0, -2, 1f));
        notifySwitch = new PremiumSwitch(c);
        notifySwitch.setOnChange(v -> host.setNotificationEnabled(v));
        row.addView(notifySwitch);
        box.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        box.addView(Ui.hairline(c), hairlineTop(16));

        LinearLayout iconRow = Ui.row(c);
        LinearLayout iconText = Ui.col(c);
        iconText.addView(Ui.text(c, "Speed in status bar", 13f, Ui.TEXT, Ui.medium()));
        iconText.addView(Ui.text(c, "Live number replaces the arrow icon", 10.5f, Ui.FAINT, Ui.regular()));
        iconRow.addView(iconText, Ui.lp(0, -2, 1f));
        statusIconSwitch = new PremiumSwitch(c);
        statusIconSwitch.setOnChange(v -> host.setStatusIconEnabled(v));
        iconRow.addView(statusIconSwitch);
        box.addView(iconRow, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout preview = Ui.col(c);
        preview.setBackground(Ui.strokeRound(0x4D05070F, 0x1FFFFFFF, 16, 0.9f));
        preview.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        LinearLayout pr = Ui.row(c);
        View icon = Ui.dot(c, Ui.CYAN, 8);
        pr.addView(icon);
        TextView title = Ui.text(c, "NetSpeed Pro", 11f, Ui.DIM, Ui.medium());
        LinearLayout.LayoutParams tp = Ui.lp(-2, -2);
        tp.leftMargin = Ui.dp(8);
        pr.addView(title, tp);
        preview.addView(pr);
        TextView line = Ui.number(c, "\u2193 125 KB/s", 19f, Ui.WHITE, Ui.light());
        LinearLayout.LayoutParams lp = Ui.lp(-2, -2);
        lp.topMargin = Ui.dp(6);
        preview.addView(line, lp);

        LinearLayout.LayoutParams pl = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        pl.topMargin = Ui.dp(14);
        box.addView(preview, pl);

        TextView note = Ui.text(c,
                "Upload speed stays inside the app. The notification and status bar never show it, and never show anything else.",
                10f, Ui.FAINT, Ui.regular());
        note.setLineSpacing(Ui.dpf(3), 1f);
        LinearLayout.LayoutParams nl = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        nl.topMargin = Ui.dp(10);
        box.addView(note, nl);

        card.addView(box);
        return card;
    }

    private View dataCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, "DATA", 10f, Ui.DIM));
        box.addView(Ui.spacer(c, 6));
        box.addView(actionRow("Reset today's usage", "Clears only today's counters", v -> {
            UsageStore.resetToday(c);
            host.refreshScreens();
            Toast.makeText(c, "Today's usage cleared", Toast.LENGTH_SHORT).show();
        }));
        box.addView(Ui.hairline(c), hairlineTop(4));
        box.addView(actionRow("Clear all history", "Removes every stored day", v -> {
            UsageStore.clearAll(c);
            host.refreshScreens();
            Toast.makeText(c, "History cleared", Toast.LENGTH_SHORT).show();
        }));
        card.addView(box);
        return card;
    }

    private View actionRow(String title, String sub, View.OnClickListener l) {
        LinearLayout row = Ui.row(c);
        row.setPadding(0, Ui.dp(12), 0, Ui.dp(12));
        LinearLayout text = Ui.col(c);
        text.addView(Ui.text(c, title, 12.5f, Ui.TEXT, Ui.medium()));
        text.addView(Ui.text(c, sub, 10f, Ui.FAINT, Ui.regular()));
        row.addView(text, Ui.lp(0, -2, 1f));
        TextView arrow = Ui.text(c, "\u203A", 18f, Ui.FAINT, Ui.light());
        row.addView(arrow);
        row.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setOnClickListener(l);
        row.setClickable(true);
        return row;
    }

    private View aboutCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, "ABOUT", 10f, Ui.DIM));
        box.addView(Ui.spacer(c, 12));
        box.addView(infoRow("Version", MainActivity.VERSION));
        box.addView(infoRow("Build", MainActivity.BUILD));
        box.addView(infoRow("Measurement", "Android TrafficStats"));
        box.addView(infoRow("Privacy", "Nothing leaves the device"));
        card.addView(box);
        return card;
    }

    private View infoRow(String label, String value) {
        LinearLayout row = Ui.row(c);
        row.setPadding(0, Ui.dp(7), 0, Ui.dp(7));
        row.addView(Ui.text(c, label, 11.5f, Ui.DIM, Ui.regular()), Ui.lp(0, -2, 1f));
        row.addView(Ui.text(c, value, 11.5f, Ui.TEXT, Ui.medium()));
        row.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private View footer() {
        TextView t = Ui.text(c, "NetSpeed Pro \u00b7 v" + MainActivity.BUILD, 9.5f, Ui.FAINT, Ui.regular());
        t.setGravity(Gravity.CENTER);
        t.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private LinearLayout.LayoutParams hairlineTop(int topDp) {
        LinearLayout.LayoutParams p = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 1);
        p.topMargin = Ui.dp(topDp);
        p.bottomMargin = Ui.dp(topDp);
        return p;
    }

    private View card(View v, int topDp) {
        LinearLayout.LayoutParams p = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        p.topMargin = Ui.dp(topDp);
        v.setLayoutParams(p);
        return v;
    }

    public void onShow() {
        refresh();
    }

    public void refresh() {
        if (monitorSwitch != null) monitorSwitch.setChecked(Prefs.monitorOn(c), false);
        if (notifySwitch != null) notifySwitch.setChecked(Prefs.notifyOn(c), false);
        if (statusIconSwitch != null) statusIconSwitch.setChecked(Prefs.statusIconOn(c), false);
        int ms = Prefs.intervalMs(c);
        int idx = ms >= 3000 ? 2 : ms >= 2000 ? 1 : 0;
        if (segs != null) paintSegment(idx);
    }
}
