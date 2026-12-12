package com.netspeed.pro.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

/** Frosted panel: dark glass fill, gradient hairline, corner accent bloom. */
public class GlassCard extends FrameLayout {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bloom = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float radius;
    private int accent = Ui.CYAN;

    public GlassCard(Context c) {
        this(c, 26f);
    }

    public GlassCard(Context c, float radiusDp) {
        super(c);
        radius = Ui.dpf(radiusDp);
        setWillNotDraw(false);
        setPadding(Ui.dp(18), Ui.dp(18), Ui.dp(18), Ui.dp(18));
        setElevation(Ui.dpf(6));
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        setClipToOutline(false);
    }

    public void setAccent(int color) {
        accent = color;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        rect.set(0, 0, w, h);
        sheen.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0x1FFFFFFF, 0x0BFFFFFF, 0x05FFFFFF},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        border.setShader(new LinearGradient(0, 0, w, h,
                new int[]{0x33FFFFFF, 0x14FFFFFF, 0x08FFFFFF},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        bloom.setShader(new RadialGradient(w * 0.1f, -h * 0.25f, Math.max(w, h) * 0.75f,
                new int[]{Ui.alpha(accent, 0x3A), Ui.alpha(accent, 0x10), 0x00000000},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float r = radius;
        fill.setColor(0xCC0A1224);
        canvas.drawRoundRect(rect, r, r, fill);
        canvas.drawRoundRect(rect, r, r, sheen);
        canvas.drawRoundRect(rect, r, r, bloom);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(Math.max(1f, Ui.dpf(0.9f)));
        canvas.drawRoundRect(rect.left + 0.5f, rect.top + 0.5f, rect.right - 0.5f, rect.bottom - 0.5f, r, r, border);
    }
}
