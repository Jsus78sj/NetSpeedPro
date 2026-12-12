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

/** Gradient pill switch with a gliding thumb. */
public class PremiumSwitch extends View {

    public interface OnChange {
        void onChanged(boolean checked);
    }

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint onPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private boolean checked;
    private float pos;
    private OnChange listener;
    private ValueAnimator anim;

    public PremiumSwitch(Context c) {
        super(c);
        setClickable(true);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Ui.dpf(1));
        ring.setColor(0x33FFFFFF);
        thumb.setColor(Ui.WHITE);
    }

    public void setOnChange(OnChange l) {
        listener = l;
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean v, boolean animate) {
        checked = v;
        if (anim != null) anim.cancel();
        float target = v ? 1f : 0f;
        if (!animate) {
            pos = target;
            invalidate();
            return;
        }
        anim = ValueAnimator.ofFloat(pos, target);
        anim.setDuration(240);
        anim.setInterpolator(new DecelerateInterpolator(1.8f));
        anim.addUpdateListener(a -> {
            pos = (Float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
    }

    @Override
    protected void onMeasure(int w, int h) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(Ui.dp(52), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(Ui.dp(30), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), rad = h / 2f;
        r.set(0, 0, w, h);
        track.setColor(0x1FFFFFFF);
        canvas.drawRoundRect(r, rad, rad, track);

        if (pos > 0.01f) {
            onPaint.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{Ui.alpha(Ui.CYAN, (int) (0xFF * pos)), Ui.alpha(Ui.ROYAL, (int) (0xFF * pos))},
                    null, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(r, rad, rad, onPaint);
        }
        canvas.drawRoundRect(r, rad, rad, ring);

        float margin = Ui.dpf(3);
        float radius = rad - margin;
        float x = radius + margin + (w - 2 * (radius + margin)) * pos;
        thumb.setColor(0x3322E1FF);
        canvas.drawCircle(x, h / 2f, radius + Ui.dpf(2) * pos, thumb);
        thumb.setColor(Ui.WHITE);
        canvas.drawCircle(x, h / 2f, radius, thumb);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            if (e.getX() >= 0 && e.getX() <= getWidth() && e.getY() >= 0 && e.getY() <= getHeight()) {
                checked = !checked;
                setChecked(checked, true);
                if (listener != null) listener.onChanged(checked);
                performClick();
            }
            return true;
        }
        return e.getActionMasked() == MotionEvent.ACTION_DOWN || super.onTouchEvent(e);
    }
}
