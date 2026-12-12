package com.netspeed.pro.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.netspeed.pro.MainActivity;
import com.netspeed.pro.core.Fmt;
import com.netspeed.pro.core.SpeedMonitor;
import com.netspeed.pro.core.UsageStore;
import com.netspeed.pro.ui.BarChartView;
import com.netspeed.pro.ui.GlassCard;
import com.netspeed.pro.ui.MeterBar;
import com.netspeed.pro.ui.Ui;

import java.util.ArrayList;
import java.util.List;

public class StatsScreen {

    private final Context c;
    private final ScrollView scroll;
    private final LinearLayout content;

    private TextView weekTotal, weekAvg, selDate, selWifi, selMobile;
    private BarChartView chart;
    private MeterBar wifiBar, mobileBar;
    private TextView todayWifi, todayMobile, wifiPct, mobilePct;
    private TextView peakDown, peakUp, sessionTotal;
    private LinearLayout historyBox;
    private List<UsageStore.Day> days = new ArrayList<>();

    public StatsScreen(MainActivity host) {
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
        content.addView(header());
        content.addView(card(weekCard(), 16));
        content.addView(card(splitCard(), 14));
        content.addView(card(recordCard(), 14));
        content.addView(card(historyCard(), 14));
        refresh();
    }

    private View header() {
        LinearLayout box = Ui.col(c);
        box.addView(Ui.text(c, "Statistics", 25f, Ui.TEXT, Ui.light()));
        TextView sub = Ui.text(c, "Every byte counted on this device", 11.5f, Ui.DIM, Ui.regular());
        LinearLayout.LayoutParams p = Ui.lp(-2, -2);
        p.topMargin = Ui.dp(4);
        box.addView(sub, p);
        return box;
    }

    private View weekCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, "LAST 7 DAYS", 10f, Ui.DIM));

        weekTotal = Ui.number(c, "0 B", 32f, Ui.TEXT, Ui.light());
        LinearLayout.LayoutParams tl = Ui.lp(-2, -2);
        tl.topMargin = Ui.dp(8);
        box.addView(weekTotal, tl);

        weekAvg = Ui.text(c, "avg 0 B per day", 10.5f, Ui.FAINT, Ui.regular());
        LinearLayout.LayoutParams al = Ui.lp(-2, -2);
        al.topMargin = Ui.dp(3);
        box.addView(weekAvg, al);

        chart = new BarChartView(c);
        chart.setOnSelect(this::select);
        LinearLayout.LayoutParams cl = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(168));
        cl.topMargin = Ui.dp(14);
        box.addView(chart, cl);

        LinearLayout detail = Ui.row(c);
        detail.setBackground(Ui.strokeRound(0x0DFFFFFF, 0x14FFFFFF, 14, 0.9f));
        detail.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
        LinearLayout d1 = Ui.col(c);
        selDate = Ui.text(c, "\u2014", 11f, Ui.TEXT, Ui.medium());
        d1.addView(selDate);
        detail.addView(d1, Ui.lp(0, -2, 1f));
        LinearLayout d2 = Ui.col(c);
        d2.addView(Ui.label(c, "WI-FI", 8.5f, Ui.FAINT));
        selWifi = Ui.number(c, "0 B", 12f, Ui.CYAN, Ui.medium());
        d2.addView(selWifi);
        detail.addView(d2);
        LinearLayout d3 = Ui.col(c);
        d3.addView(Ui.label(c, "MOBILE", 8.5f, Ui.FAINT));
        selMobile = Ui.number(c, "0 B", 12f, Ui.PURPLE, Ui.medium());
        d3.addView(selMobile);
        LinearLayout.LayoutParams d3p = Ui.lp(-2, -2);
        d3p.leftMargin = Ui.dp(16);
        detail.addView(d3, d3p);

        LinearLayout.LayoutParams dl = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        dl.topMargin = Ui.dp(12);
        box.addView(detail, dl);

        card.addView(box);
        return card;
    }

    private View splitCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, "TODAY'S SPLIT", 10f, Ui.DIM));
        box.addView(Ui.spacer(c, 12));

        LinearLayout row = Ui.row(c);
        row.addView(Ui.dot(c, Ui.CYAN, 7));
        TextView n = Ui.text(c, "Wi-Fi", 11.5f, Ui.TEXT, Ui.medium());
        LinearLayout.LayoutParams np = Ui.lp(-2, -2);
        np.leftMargin = Ui.dp(8);
        row.addView(n, np);
        row.addView(Ui.grow(c));
        wifiPct = Ui.text(c, "0%", 11f, Ui.DIM, Ui.medium());
        row.addView(wifiPct);
        box.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        wifiBar = new MeterBar(c);
        wifiBar.setColors(Ui.CYAN, 0xFF1E7FE0);
        LinearLayout.LayoutParams wl = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(7));
        wl.topMargin = Ui.dp(7);
        box.addView(wifiBar, wl);

        todayWifi = Ui.number(c, "0 B", 12f, Ui.DIM, Ui.medium());
        LinearLayout.LayoutParams tw = Ui.lp(-2, -2);
        tw.topMargin = Ui.dp(6);
        box.addView(todayWifi, tw);

        LinearLayout row2 = Ui.row(c);
        row2.addView(Ui.dot(c, Ui.PURPLE, 7));
        TextView n2 = Ui.text(c, "Mobile data", 11.5f, Ui.TEXT, Ui.medium());
        LinearLayout.LayoutParams np2 = Ui.lp(-2, -2);
        np2.leftMargin = Ui.dp(8);
        row2.addView(n2, np2);
        row2.addView(Ui.grow(c));
        mobilePct = Ui.text(c, "0%", 11f, Ui.DIM, Ui.medium());
        row2.addView(mobilePct);
        LinearLayout.LayoutParams r2l = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        r2l.topMargin = Ui.dp(16);
        box.addView(row2, r2l);

        mobileBar = new MeterBar(c);
        mobileBar.setColors(0xFFB98CFF, 0xFF6D3BE0);
        LinearLayout.LayoutParams ml = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(7));
        ml.topMargin = Ui.dp(7);
        box.addView(mobileBar, ml);

        todayMobile = Ui.number(c, "0 B", 12f, Ui.DIM, Ui.medium());
        LinearLayout.LayoutParams tm = Ui.lp(-2, -2);
        tm.topMargin = Ui.dp(6);
        box.addView(todayMobile, tm);

        card.addView(box);
        return card;
    }

    private View recordCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, "SPEED RECORD", 10f, Ui.DIM));
        box.addView(Ui.spacer(c, 14));

        LinearLayout r1 = Ui.row(c);
        peakDown = stat(r1, "Peak download", "0 KB/s");
        peakUp = stat(r1, "Peak upload", "0 KB/s");
        box.addView(r1, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(Ui.spacer(c, 14));
        LinearLayout r2 = Ui.row(c);
        sessionTotal = stat(r2, "Session traffic", "0 B");
        stat(r2, "Sampling", "1 s");
        box.addView(r2, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card.addView(box);
        return card;
    }

    private TextView stat(LinearLayout parent, String label, String value) {
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, label.toUpperCase(), 8.5f, Ui.FAINT));
        TextView v = Ui.number(c, value, 14.5f, Ui.TEXT, Ui.light());
        LinearLayout.LayoutParams p = Ui.lp(-2, -2);
        p.topMargin = Ui.dp(5);
        box.addView(v, p);
        parent.addView(box, Ui.lp(0, -2, 1f));
        return v;
    }

    private View historyCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, "HISTORY", 10f, Ui.DIM));
        historyBox = Ui.col(c);
        LinearLayout.LayoutParams hl = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        hl.topMargin = Ui.dp(10);
        box.addView(historyBox, hl);
        card.addView(box);
        return card;
    }

    private View card(View v, int topDp) {
        LinearLayout.LayoutParams p = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        p.topMargin = Ui.dp(topDp);
        v.setLayoutParams(p);
        return v;
    }

    public void onSpeed(SpeedMonitor.Snapshot s) {
        if (peakDown == null) return;
        peakDown.setText(Fmt.speed(s.peakDownBps));
        peakUp.setText(Fmt.speed(s.peakUpBps));
        sessionTotal.setText(Fmt.bytes(s.sessionRx + s.sessionTx));
    }

    public void onShow() {
        refresh();
        SpeedMonitor.Snapshot s = SpeedMonitor.get(c).snapshot();
        peakDown.setText(Fmt.speed(s.peakDownBps));
        peakUp.setText(Fmt.speed(s.peakUpBps));
        sessionTotal.setText(Fmt.bytes(s.sessionRx + s.sessionTx));
    }

    public void refresh() {
        days = UsageStore.lastDays(c, 7);
        List<BarChartView.Bar> bars = new ArrayList<>();
        long total = 0;
        for (UsageStore.Day d : days) {
            BarChartView.Bar b = new BarChartView.Bar();
            b.label = Fmt.shortDay(d.date);
            b.wifi = d.wifi;
            b.mobile = d.mobile;
            bars.add(b);
            total += d.total();
        }
        chart.setBars(bars);
        weekTotal.setText(Fmt.bytes(total));
        weekAvg.setText("avg " + Fmt.bytes(total / 7) + " per day");
        select(days.size() - 1);

        UsageStore.Day today = UsageStore.today(c);
        long t = today.total();
        todayWifi.setText(Fmt.bytes(today.wifi));
        todayMobile.setText(Fmt.bytes(today.mobile));
        int wp = t > 0 ? Math.round(today.wifi * 100f / t) : 0;
        wifiPct.setText(wp + "%");
        mobilePct.setText((t > 0 ? 100 - wp : 0) + "%");
        wifiBar.setFraction(t > 0 ? today.wifi / (float) t : 0f, true);
        mobileBar.setFraction(t > 0 ? today.mobile / (float) t : 0f, true);

        historyBox.removeAllViews();
        for (int i = days.size() - 1; i >= 0; i--) {
            UsageStore.Day d = days.get(i);
            LinearLayout row = Ui.row(c);
            row.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
            TextView day = Ui.text(c, Fmt.dayLabel(d.date), 11.5f, Ui.DIM, Ui.regular());
            row.addView(day, Ui.lp(0, -2, 1f));
            TextView w = Ui.number(c, Fmt.bytes(d.wifi), 10.5f, Ui.CYAN, Ui.medium());
            row.addView(w);
            TextView m = Ui.number(c, Fmt.bytes(d.mobile), 10.5f, Ui.PURPLE, Ui.medium());
            LinearLayout.LayoutParams mp = Ui.lp(-2, -2);
            mp.leftMargin = Ui.dp(12);
            row.addView(m, mp);
            TextView tot = Ui.number(c, Fmt.bytes(d.total()), 11.5f, Ui.TEXT, Ui.medium());
            LinearLayout.LayoutParams tp = Ui.lp(Ui.dp(74), -2);
            tot.setGravity(Gravity.END);
            row.addView(tot, tp);
            historyBox.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            if (i > 0) historyBox.addView(Ui.hairline(c));
        }
    }

    private void select(int index) {
        if (days.isEmpty() || index < 0 || index >= days.size()) return;
        UsageStore.Day d = days.get(index);
        selDate.setText(Fmt.dayLabel(d.date));
        selWifi.setText(Fmt.bytes(d.wifi));
        selMobile.setText(Fmt.bytes(d.mobile));
        chart.setSelected(index);
    }
}
