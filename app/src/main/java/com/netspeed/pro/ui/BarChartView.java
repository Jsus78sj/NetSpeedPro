package com.netspeed.pro.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import com.netspeed.pro.core.Fmt;

import java.util.ArrayList;
import java.util.List;

/** Seven-day stacked Wi-Fi / mobile usage chart with tap-to-select. */
public class BarChartView extends View {

    public interface OnSelect {
        void onSelect(int index);
    }

    public static final class Bar {
        public String label = "";
        public long wifi;
        public long mobile;

        public long total() {
            return wifi + mobile;
        }
    }

    private final List<Bar> bars = new ArrayList<>();
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wifiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mobilePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final RectF chip = new RectF();

    private int selected = -1;
    private float grow;
    private OnSelect listener;

    public BarChartView(Context c) {
        super(c);
        labelPaint.setTypeface(Ui.medium());
        labelPaint.setTextSize(Ui.sp(10));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setLetterSpacing(0.08f);
        valuePaint.setTypeface(Ui.medium());
        valuePaint.setTextSize(Ui.sp(9.5f));
        valuePaint.setTextAlign(Paint.Align.CENTER);
        trackPaint.setColor(0x0DFFFFFF);
    }

    public void setOnSelect(OnSelect l) {
        listener = l;
    }

    public void setBars(List<Bar> list) {
        bars.clear();
        bars.addAll(list);
        selected = bars.isEmpty() ? -1 : bars.size() - 1;
        invalidate();
    }

    public void setSelected(int i) {
        selected = i;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(760);
        a.setInterpolator(new DecelerateInterpolator(1.5f));
        a.addUpdateListener(an -> {
            grow = (Float) an.getAnimatedValue();
            invalidate();
        });
        a.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || bars.isEmpty()) return;

        float labelBand = Ui.dpf(24);
        float topBand = Ui.dpf(18);
        float baseY = h - labelBand;
        float plotH = baseY - topBand;

        long max = 1;
        for (Bar b : bars) max = Math.max(max, b.total());
        float scaleMax = niceCeil(max);

        float slot = w / (float) bars.size();
        float barW = Math.min(Ui.dpf(26), slot * 0.52f);

        for (int i = 0; i < bars.size(); i++) {
            Bar b = bars.get(i);
            float cx = slot * i + slot / 2f;
            boolean sel = i == selected;

            r.set(cx - barW / 2f, topBand, cx + barW / 2f, baseY);
            trackPaint.setColor(sel ? 0x14FFFFFF : 0x0AFFFFFF);
            canvas.drawRoundRect(r, barW / 2f, barW / 2f, trackPaint);

            float totalH = plotH * Math.min(1f, b.total() / scaleMax) * grow;
            float wifiH = b.total() > 0 ? totalH * (b.wifi / (float) b.total()) : 0;
            float mobileH = totalH - wifiH;
            float gap = b.wifi > 0 && b.mobile > 0 ? Ui.dpf(2.5f) : 0;

            if (mobileH > 0.5f) {
                float top = baseY - totalH;
                r.set(cx - barW / 2f, top, cx + barW / 2f, top + mobileH);
                mobilePaint.setShader(new LinearGradient(0, top, 0, top + mobileH,
                        new int[]{sel ? 0xFFB98CFF : 0xFF9A6BFF, 0xFF6D3BE0},
                        null, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(r, barW / 2f, barW / 2f, mobilePaint);
            }
            if (wifiH > 0.5f) {
                float top = baseY - wifiH;
                r.set(cx - barW / 2f, top, cx + barW / 2f, baseY - (mobileH > 0 ? gap : 0));
                wifiPaint.setShader(new LinearGradient(0, top, 0, baseY,
                        new int[]{sel ? 0xFF6BF0FF : 0xFF22E1FF, 0xFF1E7FE0},
                        null, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(r, barW / 2f, barW / 2f, wifiPaint);
            }

            if (sel) {
                chip.set(cx - barW / 2f - Ui.dpf(5), baseY - totalH - Ui.dpf(16),
                        cx + barW / 2f + Ui.dpf(5), baseY - totalH - Ui.dpf(2));
                if (chip.top > 0) {
                    Paint p = trackPaint;
                    p.setColor(0x1F22E1FF);
                    canvas.drawRoundRect(chip, Ui.dpf(7), Ui.dpf(7), p);
                }
            }

            labelPaint.setColor(sel ? Ui.TEXT : Ui.FAINT);
            canvas.drawText(b.label, cx, h - Ui.dpf(7), labelPaint);
        }
    }

    private static float niceCeil(long v) {
        if (v <= 0) return 1;
        double exp = Math.floor(Math.log10(v));
        double base = Math.pow(10, exp);
        double n = v / base;
        double step = n <= 1 ? 1 : n <= 2 ? 2 : n <= 2.5 ? 2.5 : n <= 5 ? 5 : 10;
        return (float) (step * base);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN && !bars.isEmpty()) {
            int i = (int) (e.getX() / (getWidth() / (float) bars.size()));
            i = Math.max(0, Math.min(bars.size() - 1, i));
            selected = i;
            invalidate();
            if (listener != null) listener.onSelect(i);
            return true;
        }
        return super.onTouchEvent(e);
    }
}
