package com.netspeed.pro.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Design system: palette, spacing, type and small view builders. */
public final class Ui {

    public static final int BG = 0xFF05070F;
    public static final int NAVY = 0xFF0A1122;
    public static final int CYAN = 0xFF22E1FF;
    public static final int ROYAL = 0xFF3B6BFF;
    public static final int PURPLE = 0xFF9A6BFF;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int TEXT = 0xFFEAF2FF;
    public static final int DIM = 0xFF93A6C8;
    public static final int FAINT = 0xFF5C7196;
    public static final int GREEN = 0xFF3BE8B0;
    public static final int AMBER = 0xFFFFC46B;

    private Ui() {}

    public static float density() {
        return android.content.res.Resources.getSystem().getDisplayMetrics().density;
    }

    public static float scaled() {
        return android.content.res.Resources.getSystem().getDisplayMetrics().scaledDensity;
    }

    public static int dp(float v) {
        return Math.round(v * density());
    }

    public static float dpf(float v) {
        return v * density();
    }

    public static float sp(float v) {
        return v * scaled();
    }

    public static Typeface thin() { return Typeface.create("sans-serif-thin", Typeface.NORMAL); }

    public static Typeface light() { return Typeface.create("sans-serif-light", Typeface.NORMAL); }

    public static Typeface regular() { return Typeface.create("sans-serif", Typeface.NORMAL); }

    public static Typeface medium() { return Typeface.create("sans-serif-medium", Typeface.NORMAL); }

    public static Typeface black() { return Typeface.create("sans-serif-black", Typeface.NORMAL); }

    public static TextView text(Context c, CharSequence s, float sizeSp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** Numbers: tabular figures so digits do not shift while values change. */
    public static TextView number(Context c, CharSequence s, float sizeSp, int color, Typeface tf) {
        TextView t = text(c, s, sizeSp, color, tf);
        t.setFontFeatureSettings("'tnum'");
        return t;
    }

    public static TextView label(Context c, CharSequence s, float sizeSp, int color) {
        TextView t = text(c, s, sizeSp, color, medium());
        t.setLetterSpacing(0.16f);
        return t;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(heightDp)));
        return v;
    }

    public static View grow(Context c) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return v;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static void margin(View v, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) v.getLayoutParams();
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        v.setLayoutParams(p);
    }

    public static GradientDrawable round(int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(dpf(radiusDp));
        return d;
    }

    public static GradientDrawable strokeRound(int fill, int strokeColor, float radiusDp, float strokeDp) {
        GradientDrawable d = round(fill, radiusDp);
        d.setStroke(Math.max(1, dp(strokeDp)), strokeColor);
        return d;
    }

    public static GradientDrawable pill(int color) {
        return round(color, 999);
    }

    public static View dot(Context c, int color, float sizeDp) {
        View v = new View(c);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        v.setBackground(d);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return v;
    }

    public static View hairline(Context c) {
        View v = new View(c);
        v.setBackgroundColor(0x1AFFFFFF);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.7f))));
        return v;
    }

    public static View vhairline(Context c, int heightDp) {
        View v = new View(c);
        v.setBackgroundColor(0x1AFFFFFF);
        v.setLayoutParams(new LinearLayout.LayoutParams(Math.max(1, dp(0.7f)), dp(heightDp)));
        return v;
    }

    public static int alpha(int color, int a) {
        return (color & 0x00FFFFFF) | (a << 24);
    }
}
