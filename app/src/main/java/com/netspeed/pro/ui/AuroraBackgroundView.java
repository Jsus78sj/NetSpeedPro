package com.netspeed.pro.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/**
 * Deep-navy canvas with three slowly drifting aurora clouds
 * (royal blue, soft purple, electric cyan) plus a bottom vignette.
 * ~24 fps, paused whenever the view is not visible.
 */
public class AuroraBackgroundView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vignette = new Paint(Paint.ANTI_ALIAS_FLAG);
    private RadialGradient blue, purple, cyan;
    private float radius;
    private boolean animating;

    private final Runnable frame = new Runnable() {
        @Override
        public void run() {
            if (!animating) return;
            invalidate();
            postInvalidateDelayed(42);
        }
    };

    public AuroraBackgroundView(Context c) {
        super(c);
        setWillNotDraw(false);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        radius = Math.max(w, h) * 0.78f;
        blue = new RadialGradient(0, 0, radius,
                new int[]{0xCC2F5BFF, 0x552F5BFF, 0x002F5BFF},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        purple = new RadialGradient(0, 0, radius,
                new int[]{0xCC8B3DFF, 0x448B3DFF, 0x008B3DFF},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
        cyan = new RadialGradient(0, 0, radius,
                new int[]{0x9922E1FF, 0x3322E1FF, 0x0022E1FF},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        vignette.setShader(new LinearGradient(0, h * 0.45f, 0, h,
                new int[]{0x0005070F, 0x9905070F, 0xEE05070F},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        canvas.drawColor(Ui.BG);
        if (blue == null) return;

        double t = (SystemClock.elapsedRealtime() % 240000L) / 240000.0 * Math.PI * 2;

        paint.setShader(blue);
        canvas.save();
        canvas.translate(w * 0.12f + (float) Math.sin(t) * w * 0.06f,
                h * 0.02f + (float) Math.cos(t * 0.8) * h * 0.02f);
        canvas.drawCircle(0, 0, radius, paint);
        canvas.restore();

        paint.setShader(purple);
        canvas.save();
        canvas.translate(w * 1.02f + (float) Math.cos(t * 0.7) * w * 0.05f,
                h * 0.30f + (float) Math.sin(t * 0.9) * h * 0.03f);
        canvas.drawCircle(0, 0, radius * 0.9f, paint);
        canvas.restore();

        paint.setShader(cyan);
        canvas.save();
        canvas.translate(w * 0.18f + (float) Math.cos(t * 1.1) * w * 0.05f,
                h * 0.92f + (float) Math.sin(t * 0.6) * h * 0.02f);
        canvas.drawCircle(0, 0, radius * 0.8f, paint);
        canvas.restore();

        paint.setShader(null);
        canvas.drawRect(0, h * 0.45f, w, h, vignette);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animating = true;
        removeCallbacks(frame);
        postDelayed(frame, 60);
    }

    @Override
    protected void onDetachedFromWindow() {
        animating = false;
        removeCallbacks(frame);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        animating = visibility == VISIBLE;
        if (animating) postDelayed(frame, 40);
        else removeCallbacks(frame);
    }
}
