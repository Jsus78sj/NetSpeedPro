package com.netspeed.pro.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.netspeed.pro.core.Fmt;

/**
 * The hero instrument: a 270 degree gauge with a gradient arc, bloom, tick ring
 * and a live digital readout in the middle. Values animate, they are never
 * generated - the input is always the measured download rate.
 */
public class GaugeView extends FrameLayout {

    private static final float START = 135f;
    private static final float SWEEP = 270f;

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bloomPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint head = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final Matrix shaderMatrix = new Matrix();

    private final TextView value;
    private final TextView unit;
    private final TextView caption;

    private float target;      // bytes/s
    private float shown;       // animated bytes/s
    private float scale = 1024f * 1024f;   // full-scale bytes/s
    private float shownScale = scale;
    private boolean connected = true;
    private ValueAnimator valueAnim;
    private ValueAnimator scaleAnim;
    private SweepGradient sweep;

    public GaugeView(Context c) {
        super(c);
        setWillNotDraw(false);

        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        caption = Ui.label(c, "DOWNLOAD", 10.5f, Ui.DIM);
        caption.setLetterSpacing(0.3f);
        value = Ui.number(c, "0", 62f, Ui.WHITE, Ui.thin());
        value.setGravity(Gravity.CENTER);
        unit = Ui.label(c, "KB/s", 12.5f, Ui.CYAN);
        unit.setLetterSpacing(0.2f);

        box.addView(caption, Ui.lp(-2, -2));
        LinearLayout.LayoutParams vlp = Ui.lp(-2, -2);
        vlp.topMargin = Ui.dp(2);
        box.addView(value, vlp);
        LinearLayout.LayoutParams ulp = Ui.lp(-2, -2);
        ulp.topMargin = Ui.dp(1);
        box.addView(unit, ulp);

        LayoutParams blp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        blp.gravity = Gravity.CENTER;
        addView(box, blp);
    }

    public void setSpeed(double bps) {
        target = (float) Math.max(0, bps);
        if (valueAnim != null) valueAnim.cancel();
        valueAnim = ValueAnimator.ofFloat(shown, target);
        valueAnim.setDuration(280);
        valueAnim.setInterpolator(new DecelerateInterpolator(1.6f));
        valueAnim.addUpdateListener(a -> {
            shown = (Float) a.getAnimatedValue();
            render();
        });
        valueAnim.start();

        float wanted = niceScale(target);
        if (wanted > shownScale) {
            animateScale(wanted);
        } else if (wanted < shownScale * 0.45f) {
            animateScale(wanted);
        }
    }

    public void setConnected(boolean on) {
        if (connected != on) {
            connected = on;
            invalidate();
        }
    }

    private void animateScale(float wanted) {
        if (scaleAnim != null) scaleAnim.cancel();
        scaleAnim = ValueAnimator.ofFloat(shownScale, wanted);
        scaleAnim.setDuration(520);
        scaleAnim.setInterpolator(new DecelerateInterpolator(1.4f));
        scaleAnim.addUpdateListener(a -> {
            shownScale = (Float) a.getAnimatedValue();
            invalidate();
        });
        scaleAnim.start();
    }

    private static float niceScale(float bps) {
        float floor = 512f * 1024f;
        float v = Math.max(floor, bps * 1.35f);
        double exp = Math.floor(Math.log10(v));
        double base = Math.pow(10, exp);
        double n = v / base;
        double step;
        if (n <= 1) step = 1;
        else if (n <= 2) step = 2;
        else if (n <= 2.5) step = 2.5;
        else if (n <= 5) step = 5;
        else step = 10;
        return (float) (step * base);
    }

    private void render() {
        value.setText(Fmt.speedValue(shown));
        unit.setText(Fmt.speedUnit(shown));
        unit.setTextColor(shown / 1024f >= 1024f ? Ui.PURPLE : Ui.CYAN);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        if (w <= 0) w = Ui.dp(300);
        int size = Math.min(w, MeasureSpec.getSize(heightSpec) > 0
                ? Math.min(w, MeasureSpec.getSize(heightSpec)) : w);
        super.onMeasure(MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        float stroke = Ui.dpf(13);
        float pad = Ui.dpf(14) + stroke / 2f;
        oval.set(pad, pad, w - pad, h - pad);
        sweep = new SweepGradient(w / 2f, h / 2f,
                new int[]{Ui.CYAN, Ui.ROYAL, Ui.PURPLE, Ui.PURPLE},
                new float[]{0f, 0.34f, 0.72f, 1f});
        shaderMatrix.setRotate(START, w / 2f, h / 2f);
        sweep.setLocalMatrix(shaderMatrix);
        innerGlow.setShader(new RadialGradient(w / 2f, h / 2f, w * 0.40f,
                new int[]{0x332F5BFF, 0x110A1122, 0x00000000},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (oval.isEmpty()) return;
        float stroke = Ui.dpf(13);
        float progress = Math.min(1f, Math.max(0f, shown / Math.max(1f, shownScale)));

        // inner glow behind the readout
        canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, getWidth() * 0.40f, innerGlow);

        // track
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(stroke);
        track.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(0x14FFFFFF);
        canvas.drawArc(oval, START, SWEEP, false, track);

        // tick ring
        tick.setStyle(Paint.Style.STROKE);
        tick.setStrokeWidth(Ui.dpf(1.6f));
        tick.setStrokeCap(Paint.Cap.ROUND);
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float rOut = oval.width() / 2f + stroke * 0.95f;
        float rIn = rOut - Ui.dpf(6);
        for (int i = 0; i <= 36; i++) {
            double a = Math.toRadians(START + SWEEP * i / 36f);
            boolean major = i % 6 == 0;
            tick.setColor(major ? 0x40FFFFFF : 0x1AFFFFFF);
            float inner = major ? rIn - Ui.dpf(2) : rIn;
            canvas.drawLine(cx + (float) Math.cos(a) * inner, cy + (float) Math.sin(a) * inner,
                    cx + (float) Math.cos(a) * rOut, cy + (float) Math.sin(a) * rOut, tick);
        }

        // bloom passes then the gradient arc
        if (progress > 0.004f) {
            float sweepDeg = SWEEP * progress;
            bloomPaint.setStyle(Paint.Style.STROKE);
            bloomPaint.setStrokeCap(Paint.Cap.ROUND);
            bloomPaint.setColor(0x1F22E1FF);
            bloomPaint.setStrokeWidth(stroke * 2.4f);
            canvas.drawArc(oval, START, sweepDeg, false, bloomPaint);
            bloomPaint.setColor(0x2E3B6BFF);
            bloomPaint.setStrokeWidth(stroke * 1.7f);
            canvas.drawArc(oval, START, sweepDeg, false, bloomPaint);

            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(stroke);
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setShader(sweep);
            canvas.drawArc(oval, START, sweepDeg, false, arc);
            arc.setShader(null);

            // head
            double end = Math.toRadians(START + sweepDeg);
            float hx = cx + (float) Math.cos(end) * (oval.width() / 2f);
            float hy = cy + (float) Math.sin(end) * (oval.width() / 2f);
            head.setStyle(Paint.Style.FILL);
            head.setColor(0x5522E1FF);
            canvas.drawCircle(hx, hy, Ui.dpf(9), head);
            head.setColor(0x99FFFFFF);
            canvas.drawCircle(hx, hy, Ui.dpf(5), head);
            head.setColor(Ui.WHITE);
            canvas.drawCircle(hx, hy, Ui.dpf(3), head);
        }

        if (!connected) {
            caption.setTextColor(Ui.FAINT);
        } else {
            caption.setTextColor(Ui.DIM);
        }
    }
}
