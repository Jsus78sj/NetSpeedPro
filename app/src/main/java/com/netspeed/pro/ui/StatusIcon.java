package com.netspeed.pro.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;

/**
 * Renders the live download speed as a monochrome bitmap for the
 * notification small-icon slot, so the status bar shows the number
 * itself instead of the static arrow. White pixels on a transparent
 * background; the system applies its own tint and alpha.
 *
 * Bitmaps are cached by the rendered text, and callers already
 * throttle notification updates, so a steady connection costs no
 * extra drawing work.
 */
public final class StatusIcon {

    private static final int SIZE = 96;

    private static String lastKey;
    private static Icon lastIcon;

    private StatusIcon() {}

    /** Icon for a compact value like "125" with a unit like "K/s". */
    public static synchronized Icon iconFor(String value, String unit) {
        String key = value + "|" + unit;
        if (key.equals(lastKey) && lastIcon != null) return lastIcon;
        lastIcon = Icon.createWithBitmap(render(value, unit));
        lastKey = key;
        return lastIcon;
    }

    static Bitmap render(String value, String unit) {
        Bitmap bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setColor(Color.WHITE);
        p.setTextAlign(Paint.Align.CENTER);
        float cx = SIZE / 2f;

        // Number in the upper zone, bold, shrunk until it fits the width.
        float numSize = value.length() <= 2 ? 46f : value.length() == 3 ? 40f : 34f;
        p.setTypeface(Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD));
        p.setTextSize(numSize);
        while (p.measureText(value) > SIZE - 10 && numSize > 18f) {
            numSize -= 2f;
            p.setTextSize(numSize);
        }
        Paint.FontMetrics fm = p.getFontMetrics();
        float numBaseline = 8f - fm.ascent; // top edge of the digits at y=8
        canvas.drawText(value, cx, numBaseline, p);

        // Unit centered below the number.
        p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        p.setTextSize(24f);
        canvas.drawText(unit, cx, 88f, p);

        return bmp;
    }
}
