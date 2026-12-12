package com.netspeed.pro.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Slim animated capacity bar used for the Wi-Fi / mobile split. */
public class MeterBar extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float fraction;
    private float shown;
    private int c1 = Ui.CYAN;
    private int c2 = Ui.ROYAL;
    private ValueAnimator anim;

    public MeterBar(Context c) {
        super(c);
        track.setColor(0x14FFFFFF);
    }

    public void setColors(int a, int b) {
        c1 = a;
        c2 = b;
        invalidate();
    }

    public void setFraction(float f, boolean animate) {
        fraction = Math.max(0f, Math.min(1f, f));
        if (anim != null) anim.cancel();
        if (!animate) {
            shown = fraction;
            invalidate();
            return;
        }
        anim = ValueAnimator.ofFloat(shown, fraction);
        anim.setDuration(620);
        anim.setInterpolator(new DecelerateInterpolator(1.4f));
        anim.addUpdateListener(a -> {
            shown = (Float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float h = getHeight(), w = getWidth();
        float rad = h / 2f;
        r.set(0, 0, w, h);
        canvas.drawRoundRect(r, rad, rad, track);
        if (shown <= 0.001f) return;
        r.set(0, 0, Math.max(h, w * shown), h);
        fill.setShader(new LinearGradient(0, 0, Math.max(1, w * shown), 0,
                new int[]{c1, c2}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(r, rad, rad, fill);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int h = Ui.dp(7);
        super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
    }
}
