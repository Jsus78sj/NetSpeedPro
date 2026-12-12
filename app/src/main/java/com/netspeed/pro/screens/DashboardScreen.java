package com.netspeed.pro.screens;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.netspeed.pro.MainActivity;
import com.netspeed.pro.core.Fmt;
import com.netspeed.pro.core.NetState;
import com.netspeed.pro.core.SpeedMonitor;
import com.netspeed.pro.ui.GaugeView;
import com.netspeed.pro.ui.GlassCard;
import com.netspeed.pro.ui.MeterBar;
import com.netspeed.pro.ui.SparkChartView;
import com.netspeed.pro.ui.Ui;

public class DashboardScreen {

    private final Context c;
    private final ScrollView scroll;
    private final LinearLayout content;

    private GaugeView gauge;
    private TextView statusText;
    private View statusDot;
    private TextView upValue, peakValue, chartAvg, totalToday, wifiValue, mobileValue;
    private TextView typeValue, ifaceValue, rxValue, txValue, sessionChip;
    private MeterBar wifiBar, mobileBar;
    private SparkChartView chart;
    private ValueAnimator pulse;

    public DashboardScreen(MainActivity host) {
        this.c = host;
        scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setFillViewport(true);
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
        View head = header();
        head.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(head);
        content.addView(card(gaugeCard(), 16));
        content.addView(card(chartCard(), 14));
        content.addView(card(todayCard(), 14));
        content.addView(card(connectionCard(), 14));
        content.addView(footer(), marginTop(ViewGroup.LayoutParams.MATCH_PARENT, 20, 0));
    }

    private View header() {
        LinearLayout outer = Ui.col(c);
        LinearLayout row = Ui.row(c);

        LinearLayout brandBox = Ui.col(c);
        LinearLayout brandRow = Ui.row(c);
        TextView brand = Ui.text(c, "NetSpeed", 21f, Ui.TEXT, Ui.light());
        brand.setLetterSpacing(0.01f);
        brandRow.addView(brand);
        TextView pro = Ui.text(c, "PRO", 8.5f, 0xFF05070F, Ui.black());
        pro.setLetterSpacing(0.14f);
        pro.setPadding(Ui.dp(7), Ui.dp(3), Ui.dp(7), Ui.dp(3));
        GradientDrawable pg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Ui.CYAN, Ui.ROYAL});
        pg.setCornerRadius(Ui.dpf(7));
        pro.setBackground(pg);
        LinearLayout.LayoutParams plp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = Ui.dp(8);
        brandRow.addView(pro, plp);
        brandBox.addView(brandRow);

        TextView sub = Ui.text(c, "Real-time network monitor", 11.5f, Ui.DIM, Ui.regular());
        LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(4);
        brandBox.addView(sub, slp);

        row.addView(brandBox, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout pill = Ui.row(c);
        pill.setBackground(Ui.strokeRound(0x14FFFFFF, 0x2BFFFFFF, 999, 0.9f));
        pill.setPadding(Ui.dp(10), Ui.dp(6), Ui.dp(12), Ui.dp(6));
        statusDot = Ui.dot(c, Ui.GREEN, 7);
        pill.addView(statusDot);
        statusText = Ui.text(c, "Connecting", 10.5f, Ui.TEXT, Ui.medium());
        LinearLayout.LayoutParams tlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(6);
        pill.addView(statusText, tlp);
        row.addView(pill);

        outer.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        pulse = ValueAnimator.ofFloat(0.3f, 1f);
        pulse.setDuration(1100);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.addUpdateListener(a -> {
            if (statusDot != null) statusDot.setAlpha((Float) a.getAnimatedValue());
        });
        pulse.start();
        return outer;
    }

    private View gaugeCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);

        LinearLayout top = Ui.row(c);
        TextView cap = Ui.label(c, "LIVE THROUGHPUT", 10f, Ui.DIM);
        top.addView(cap);
        top.addView(Ui.grow(c));
        TextView chip = Ui.text(c, "1 s", 10f, Ui.CYAN, Ui.medium());
        chip.setPadding(Ui.dp(9), Ui.dp(4), Ui.dp(9), Ui.dp(4));
        chip.setBackground(Ui.pill(0x1A22E1FF));
        top.addView(chip);
        box.addView(top, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        gauge = new GaugeView(c);
        LinearLayout.LayoutParams glp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(2);
        box.addView(gauge, glp);

        box.addView(Ui.hairline(c), lpTop(ViewGroup.LayoutParams.MATCH_PARENT, 1, 12));

        LinearLayout stats = Ui.row(c);
        LinearLayout left = Ui.col(c);
        left.addView(Ui.label(c, "UPLOAD", 9.5f, Ui.FAINT));
        upValue = Ui.number(c, "0 KB/s", 16f, Ui.TEXT, Ui.light());
        left.addView(upValue, marginTop(-2, 4, 0));
        stats.addView(left, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View div = Ui.vhairline(c, 26);
        stats.addView(div);

        LinearLayout right = Ui.col(c);
        right.addView(Ui.label(c, "PEAK", 9.5f, Ui.FAINT));
        peakValue = Ui.number(c, "0 KB/s", 16f, Ui.TEXT, Ui.light());
        right.addView(peakValue, marginTop(-2, 4, 0));
        LinearLayout.LayoutParams rlp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rlp.leftMargin = Ui.dp(16);
        stats.addView(right, rlp);

        box.addView(stats, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(box);
        return card;
    }

    private View chartCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);

        LinearLayout top = Ui.row(c);
        top.addView(Ui.label(c, "THROUGHPUT", 10f, Ui.DIM));
        top.addView(Ui.grow(c));
        top.addView(legend(Ui.CYAN, "Download"));
        LinearLayout.LayoutParams g2 = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        g2.leftMargin = Ui.dp(10);
        top.addView(legend(Ui.PURPLE, "Upload"), g2);
        box.addView(top, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        chart = new SparkChartView(c);
        LinearLayout.LayoutParams clp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(148));
        clp.topMargin = Ui.dp(12);
        box.addView(chart, clp);

        LinearLayout foot = Ui.row(c);
        foot.addView(Ui.text(c, "Last 60 seconds", 10f, Ui.FAINT, Ui.regular()));
        foot.addView(Ui.grow(c));
        chartAvg = Ui.text(c, "avg \u2014", 10.5f, Ui.DIM, Ui.medium());
        foot.addView(chartAvg);
        LinearLayout.LayoutParams flp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(10);
        box.addView(foot, flp);

        card.addView(box);
        return card;
    }

    private View legend(int color, String text) {
        LinearLayout l = Ui.row(c);
        l.addView(Ui.dot(c, color, 6));
        TextView t = Ui.text(c, text, 9.5f, Ui.DIM, Ui.medium());
        LinearLayout.LayoutParams p = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.leftMargin = Ui.dp(5);
        l.addView(t, p);
        return l;
    }

    private View todayCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);

        LinearLayout top = Ui.row(c);
        top.addView(Ui.label(c, "TODAY", 10f, Ui.DIM));
        top.addView(Ui.grow(c));
        sessionChip = Ui.text(c, "session 0 B", 10f, Ui.DIM, Ui.medium());
        top.addView(sessionChip);
        box.addView(top, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        totalToday = Ui.number(c, "0 B", 34f, Ui.TEXT, Ui.light());
        box.addView(totalToday, marginTop(-2, 10, 0));

        TextView sub = Ui.text(c, "data used today \u00b7 measured on device", 10.5f, Ui.FAINT, Ui.regular());
        box.addView(sub, marginTop(-2, 3, 0));

        box.addView(usageRow(Ui.CYAN, "Wi-Fi", true), marginTop(-1, 18, 0));
        box.addView(usageRow(Ui.PURPLE, "Mobile data", false), marginTop(-1, 14, 0));

        card.addView(box);
        return card;
    }

    private View usageRow(int color, String label, boolean wifi) {
        LinearLayout box = Ui.col(c);
        LinearLayout row = Ui.row(c);
        row.addView(Ui.dot(c, color, 7));
        TextView name = Ui.text(c, label, 11.5f, Ui.TEXT, Ui.medium());
        LinearLayout.LayoutParams nlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.leftMargin = Ui.dp(8);
        row.addView(name, nlp);
        row.addView(Ui.grow(c));
        TextView value = Ui.number(c, "0 B", 12.5f, Ui.DIM, Ui.medium());
        row.addView(value);
        box.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        MeterBar bar = new MeterBar(c);
        if (wifi) {
            bar.setColors(Ui.CYAN, 0xFF1E7FE0);
            wifiBar = bar;
            wifiValue = value;
        } else {
            bar.setColors(0xFFB98CFF, 0xFF6D3BE0);
            mobileBar = bar;
            mobileValue = value;
        }
        LinearLayout.LayoutParams blp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(7));
        blp.topMargin = Ui.dp(8);
        box.addView(bar, blp);
        return box;
    }

    private View connectionCard() {
        GlassCard card = new GlassCard(c);
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, "CONNECTION", 10f, Ui.DIM));
        box.addView(Ui.spacer(c, 14));

        LinearLayout r1 = Ui.row(c);
        typeValue = cell(r1, "Network", "\u2014");
        ifaceValue = cell(r1, "Interface", "\u2014");
        box.addView(r1, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        box.addView(Ui.spacer(c, 14));

        LinearLayout r2 = Ui.row(c);
        rxValue = cell(r2, "Session down", "0 B");
        txValue = cell(r2, "Session up", "0 B");
        box.addView(r2, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card.addView(box);
        return card;
    }

    private TextView cell(LinearLayout parent, String label, String value) {
        LinearLayout box = Ui.col(c);
        box.addView(Ui.label(c, label.toUpperCase(), 9f, Ui.FAINT));
        TextView v = Ui.number(c, value, 14f, Ui.TEXT, Ui.regular());
        box.addView(v, marginTop(-2, 5, 0));
        parent.addView(box, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return v;
    }

    private View footer() {
        TextView t = Ui.text(c, "NetSpeed Pro \u00b7 v" + MainActivity.BUILD, 9.5f, Ui.FAINT, Ui.regular());
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.04f);
        t.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private LinearLayout.LayoutParams marginTop(int w, int topDp, int bottomDp) {
        LinearLayout.LayoutParams p = Ui.lp(w, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = Ui.dp(topDp);
        p.bottomMargin = Ui.dp(bottomDp);
        return p;
    }

    private LinearLayout.LayoutParams lpTop(int w, int h, int topDp) {
        LinearLayout.LayoutParams p = Ui.lp(w, h);
        p.topMargin = Ui.dp(topDp);
        return p;
    }

    private View card(View v, int topDp) {
        LinearLayout.LayoutParams p = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = Ui.dp(topDp);
        v.setLayoutParams(p);
        return v;
    }

    public void onShow() {
        SpeedMonitor.Snapshot s = SpeedMonitor.get(c).snapshot();
        update(s);
    }

    public void update(SpeedMonitor.Snapshot s) {
        if (gauge == null) return;
        boolean live = s.running;
        gauge.setSpeed(live ? s.downBps : 0);
        gauge.setConnected(s.connected && live);

        upValue.setText("\u2191 " + Fmt.speed(live ? s.upBps : 0));
        peakValue.setText(Fmt.speed(s.peakDownBps));

        if (live) chart.push(s.downBps, s.upBps);
        int len = chart.length();
        double sum = 0;
        for (int i = 0; i < len; i++) sum += chart.valueAt(i);
        chartAvg.setText(len > 0 ? "avg " + Fmt.speed(sum / len) : "avg \u2014");

        long total = s.todayWifi + s.todayMobile;
        totalToday.setText(Fmt.bytes(total));
        wifiValue.setText(Fmt.bytes(s.todayWifi));
        mobileValue.setText(Fmt.bytes(s.todayMobile));
        wifiBar.setFraction(total > 0 ? s.todayWifi / (float) total : 0f, true);
        mobileBar.setFraction(total > 0 ? s.todayMobile / (float) total : 0f, true);
        sessionChip.setText("session " + Fmt.bytes(s.sessionRx + s.sessionTx));

        typeValue.setText(NetState.label(s.netType));
        ifaceValue.setText(s.iface);
        rxValue.setText(Fmt.bytes(s.sessionRx));
        txValue.setText(Fmt.bytes(s.sessionTx));

        if (!live) {
            statusText.setText("Paused");
            statusDot.setBackground(dotBg(Ui.FAINT));
        } else if (!s.connected) {
            statusText.setText("Offline");
            statusDot.setBackground(dotBg(0xFFFF6B8A));
        } else {
            statusText.setText(NetState.label(s.netType));
            statusDot.setBackground(dotBg(Ui.GREEN));
        }
    }

    private GradientDrawable dotBg(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }
}
