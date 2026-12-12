package com.netspeed.pro.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import com.netspeed.pro.core.Fmt;

/**
 * Live throughput chart: filled download curve, dashed upload curve, and
 * touch-to-scrub with a value bubble. All samples are measured values.
 */
public class SparkChartView extends View {

    private static final int N = 60;

    private final float[] down = new float[N];
    private final float[] up = new float[N];
    private int count;

    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint area = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint upLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubble = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bubbleRect = new RectF();

    private final Path areaPath = new Path();
    private final Path linePath = new Path();
    private final Path upPath = new Path();

    private float padL, padR, padT, padB;
    private int selected = -1;
    private LinearGradient areaShader, lineShader;
    private float maxScale = 1024f * 1024f;

    public SparkChartView(Context c) {
        super(c);
        padL = Ui.dpf(2);
        padR = Ui.dpf(2);
        padT = Ui.dpf(10);
        padB = Ui.dpf(6);

        grid.setStyle(Paint.Style.STROKE);
        grid.setStrokeWidth(Ui.dpf(1));
        grid.setColor(0x14FFFFFF);
        grid.setPathEffect(new DashPathEffect(new float[]{Ui.dpf(3), Ui.dpf(5)}, 0));

        area.setStyle(Paint.Style.FILL);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(Ui.dpf(2.2f));
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);

        upLine.setStyle(Paint.Style.STROKE);
        upLine.setStrokeWidth(Ui.dpf(1.5f));
        upLine.setStrokeCap(Paint.Cap.ROUND);
        upLine.setColor(0xB39A6BFF);
        upLine.setPathEffect(new DashPathEffect(new float[]{Ui.dpf(5), Ui.dpf(4)}, 0));

        dot.setStyle(Paint.Style.FILL);
        text.setTypeface(Ui.medium());
        text.setTextSize(Ui.sp(10.5f));
        text.setLetterSpacing(0.02f);
        bubble.setStyle(Paint.Style.FILL);
    }

    public void push(double d, double u) {
        down[count % N] = (float) Math.max(0, d);
        up[count % N] = (float) Math.max(0, u);
        count++;
        invalidate();
    }

    public void clear() {
        count = 0;
        selected = -1;
        invalidate();
    }

    public int length() {
        return Math.min(count, N);
    }

    public float valueAt(int indexFromOldest) {
        int len = length();
        int ring = (count - len + indexFromOldest) % N;
        return down[ring];
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        areaShader = new LinearGradient(0, padT, 0, h - padB,
                new int[]{0x6622E1FF, 0x1F3B6BFF, 0x00000000},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        lineShader = new LinearGradient(0, 0, w, 0,
                new int[]{Ui.CYAN, Ui.ROYAL, Ui.PURPLE},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        area.setShader(areaShader);
        line.setShader(lineShader);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        float baseY = h - padB;
        for (int i = 0; i <= 2; i++) {
            float y = padT + (baseY - padT) * i / 2f;
            canvas.drawLine(padL, y, w - padR, y, grid);
        }

        int len = length();
        if (len < 2) {
            return;
        }

        float max = 64f * 1024f;
        for (int i = 0; i < len; i++) {
            int ring = (count - len + i) % N;
            if (down[ring] > max) max = down[ring];
            if (up[ring] > max) max = up[ring];
        }
        maxScale = niceCeil(max * 1.12f);

        float step = (w - padL - padR) / (float) (N - 1);
        float right = w - padR;
        float[] xs = new float[len];
        float[] ys = new float[len];
        float[] uys = new float[len];
        for (int i = 0; i < len; i++) {
            int ring = (count - len + i) % N;
            xs[i] = right - (len - 1 - i) * step;
            ys[i] = padT + (baseY - padT) * (1f - Math.min(1f, down[ring] / maxScale));
            uys[i] = padT + (baseY - padT) * (1f - Math.min(1f, up[ring] / maxScale));
        }

        buildCurve(linePath, xs, ys, len, false);
        buildCurve(upPath, xs, uys, len, false);

        areaPath.reset();
        areaPath.moveTo(xs[0], baseY);
        areaPath.lineTo(xs[0], ys[0]);
        smoothInto(areaPath, xs, ys, len);
        areaPath.lineTo(xs[len - 1], baseY);
        areaPath.close();

        canvas.drawPath(areaPath, area);
        canvas.drawPath(upPath, upLine);
        canvas.drawPath(linePath, line);

        // live head
        float hx = xs[len - 1], hy = ys[len - 1];
        dot.setColor(0x4422E1FF);
        canvas.drawCircle(hx, hy, Ui.dpf(8), dot);
        dot.setColor(Ui.CYAN);
        canvas.drawCircle(hx, hy, Ui.dpf(3.4f), dot);
        dot.setColor(Ui.WHITE);
        canvas.drawCircle(hx, hy, Ui.dpf(1.7f), dot);

        if (selected >= 0 && selected < len) {
            float sx = xs[selected], sy = ys[selected];
            grid.setColor(0x40FFFFFF);
            canvas.drawLine(sx, padT, sx, baseY, grid);
            grid.setColor(0x14FFFFFF);
            dot.setColor(Ui.WHITE);
            canvas.drawCircle(sx, sy, Ui.dpf(3.2f), dot);

            String label = Fmt.speed(down[(count - len + selected) % N]);
            float tw = text.measureText(label);
            float bw = tw + Ui.dpf(16);
            float bh = Ui.dpf(22);
            float bx = Math.max(padL, Math.min(w - padR - bw, sx - bw / 2f));
            float by = Math.max(0, sy - bh - Ui.dpf(8));
            bubbleRect.set(bx, by, bx + bw, by + bh);
            bubble.setColor(0xF20A1224);
            canvas.drawRoundRect(bubbleRect, Ui.dpf(11), Ui.dpf(11), bubble);
            bubble.setStyle(Paint.Style.STROKE);
            bubble.setStrokeWidth(Ui.dpf(1));
            bubble.setColor(0x3322E1FF);
            canvas.drawRoundRect(bubbleRect, Ui.dpf(11), Ui.dpf(11), bubble);
            bubble.setStyle(Paint.Style.FILL);
            text.setColor(Ui.TEXT);
            canvas.drawText(label, bx + Ui.dpf(8), by + bh / 2f + Ui.dpf(3.6f), text);
        }
    }

    private void buildCurve(Path p, float[] xs, float[] ys, int len, boolean close) {
        p.reset();
        p.moveTo(xs[0], ys[0]);
        smoothInto(p, xs, ys, len);
    }

    private void smoothInto(Path p, float[] xs, float[] ys, int len) {
        for (int i = 1; i < len; i++) {
            float midX = (xs[i - 1] + xs[i]) / 2f;
            float midY = (ys[i - 1] + ys[i]) / 2f;
            p.quadTo(xs[i - 1], ys[i - 1], midX, midY);
            if (i == len - 1) p.lineTo(xs[i], ys[i]);
        }
    }

    private static float niceCeil(float v) {
        if (v <= 0) return 1024f;
        double exp = Math.floor(Math.log10(v));
        double base = Math.pow(10, exp);
        double n = v / base;
        double step = n <= 1 ? 1 : n <= 2 ? 2 : n <= 2.5 ? 2.5 : n <= 5 ? 5 : 10;
        return (float) (step * base);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int len = length();
        if (len < 2) return super.onTouchEvent(e);
        float w = getWidth();
        float step = (w - padL - padR) / (float) (N - 1);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE: {
                float right = w - padR;
                int idx = Math.round((e.getX() - right) / step) + (len - 1);
                selected = Math.max(0, Math.min(len - 1, idx));
                getParent().requestDisallowInterceptTouchEvent(true);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                postDelayed(() -> {
                    selected = -1;
                    invalidate();
                }, 900);
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }
}
