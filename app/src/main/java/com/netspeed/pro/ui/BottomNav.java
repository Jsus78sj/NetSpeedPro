package com.netspeed.pro.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Floating glass tab bar with a sliding gradient indicator. */
public class BottomNav extends View {

    public interface OnTab {
        void onTab(int index);
    }

    private static final int COUNT = 3;
    private static final String[] TITLES = {"Dashboard", "Statistics", "Settings"};

    private final Paint glass = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicator = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();

    private int selected;
    private float pos;
    private OnTab listener;
    private ValueAnimator anim;

    public BottomNav(Context c) {
        super(c);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(Math.max(1f, Ui.dpf(0.9f)));
        border.setColor(0x26FFFFFF);
        icon.setStyle(Paint.Style.STROKE);
        icon.setStrokeWidth(Ui.dpf(1.7f));
        icon.setStrokeCap(Paint.Cap.ROUND);
        icon.setStrokeJoin(Paint.Join.ROUND);
        label.setTypeface(Ui.medium());
        label.setTextSize(Ui.sp(9.5f));
        label.setTextAlign(Paint.Align.CENTER);
        label.setLetterSpacing(0.06f);
    }

    public void setOnTab(OnTab l) {
        listener = l;
    }

    public void setSelected(int index, boolean animate) {
        selected = index;
        if (anim != null) anim.cancel();
        if (!animate) {
            pos = index;
            invalidate();
            return;
        }
        anim = ValueAnimator.ofFloat(pos, index);
        anim.setDuration(300);
        anim.setInterpolator(new DecelerateInterpolator(1.7f));
        anim.addUpdateListener(a -> {
            pos = (Float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
    }

    @Override
    protected void onMeasure(int w, int h) {
        super.onMeasure(w, MeasureSpec.makeMeasureSpec(Ui.dp(64), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float rad = h / 2f;
        r.set(0, 0, w, h);
        glass.setColor(0xE60A1224);
        canvas.drawRoundRect(r, rad, rad, glass);
        Paint sheen = glass;
        sheen.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0x1FFFFFFF, 0x08FFFFFF}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(r, rad, rad, sheen);
        sheen.setShader(null);
        canvas.drawRoundRect(r, rad, rad, border);

        float slot = w / (float) COUNT;
        float pillW = slot - Ui.dpf(10);
        float left = slot * pos + Ui.dpf(5);
        r.set(left, Ui.dpf(5), left + pillW, h - Ui.dpf(5));
        indicator.setShader(new LinearGradient(0, 0, w, 0,
                new int[]{0x333B6BFF, 0x3D9A6BFF}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(r, Ui.dpf(24), Ui.dpf(24), indicator);
        indicator.setShader(null);

        for (int i = 0; i < COUNT; i++) {
            float cx = slot * i + slot / 2f;
            boolean active = i == selected;
            icon.setColor(active ? Ui.WHITE : 0xFF6B80A6);
            drawIcon(canvas, i, cx, h * 0.40f);
            label.setColor(active ? Ui.TEXT : Ui.FAINT);
            canvas.drawText(TITLES[i], cx, h - Ui.dpf(13), label);
        }
    }

    private void drawIcon(Canvas c, int which, float cx, float cy) {
        float s = Ui.dpf(9);
        if (which == 0) {
            path.reset();
            path.moveTo(cx - s, cy + Ui.dpf(1));
            path.lineTo(cx, cy - s);
            path.lineTo(cx + s, cy + Ui.dpf(1));
            path.moveTo(cx - s * 0.66f, cy);
            path.lineTo(cx - s * 0.66f, cy + s * 0.85f);
            path.lineTo(cx + s * 0.66f, cy + s * 0.85f);
            path.lineTo(cx + s * 0.66f, cy);
            c.drawPath(path, icon);
        } else if (which == 1) {
            float bw = Ui.dpf(3.4f);
            float[] hs = {s * 0.9f, s * 1.5f, s * 1.15f};
            for (int i = 0; i < 3; i++) {
                float x = cx + (i - 1) * Ui.dpf(6.4f);
                r.set(x - bw / 2f, cy + s - hs[i], x + bw / 2f, cy + s);
                c.drawRoundRect(r, bw / 2f, bw / 2f, icon);
            }
        } else {
            for (int i = 0; i < 3; i++) {
                float y = cy - s * 0.8f + i * s * 0.8f;
                c.drawLine(cx - s, y, cx + s, y, icon);
                float kx = cx + (i == 0 ? -s * 0.35f : i == 1 ? s * 0.4f : -s * 0.1f);
                icon.setStyle(Paint.Style.FILL);
                c.drawCircle(kx, y, Ui.dpf(2.1f), icon);
                icon.setStyle(Paint.Style.STROKE);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            int i = (int) (e.getX() / (getWidth() / (float) COUNT));
            i = Math.max(0, Math.min(COUNT - 1, i));
            if (i != selected) {
                setSelected(i, true);
                if (listener != null) listener.onTab(i);
            }
            return true;
        }
        return e.getActionMasked() == MotionEvent.ACTION_DOWN || super.onTouchEvent(e);
    }
}
