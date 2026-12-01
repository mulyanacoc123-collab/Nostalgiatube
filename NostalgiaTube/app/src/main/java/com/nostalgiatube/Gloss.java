package com.nostalgiatube;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Latar mengkilap ala Android 2.x: separuh atas terang, separuh bawah gelap, dengan patahan tegas di tengah. */
final class Gloss extends Drawable {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int topA, topB, botA, botB, line;
    private final float[] radii;

    /** radii: 8 nilai (px) searah jarum jam mulai kiri-atas, atau null untuk sudut siku. */
    Gloss(int topA, int topB, int botA, int botB, int line, float[] radii) {
        this.topA = topA; this.topB = topB; this.botA = botA; this.botB = botB; this.line = line; this.radii = radii;
    }

    static float[] all(float r) { return new float[]{r, r, r, r, r, r, r, r}; }
    static float[] top(float r) { return new float[]{r, r, r, r, 0, 0, 0, 0}; }

    @Override public void draw(Canvas c) {
        RectF b = new RectF(getBounds());
        float mid = b.top + b.height() * 0.5f;
        Path clip = new Path();
        if (radii != null) clip.addRoundRect(b, radii, Path.Direction.CW);
        else clip.addRect(b, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, b.top, 0, mid, topA, topB, Shader.TileMode.CLAMP));
        c.drawRect(b.left, b.top, b.right, mid, p);
        p.setShader(new LinearGradient(0, mid, 0, b.bottom, botA, botB, Shader.TileMode.CLAMP));
        c.drawRect(b.left, mid, b.right, b.bottom, p);
        c.restore();
        p.setShader(null);
        if (line != 0) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f);
            p.setColor(line);
            RectF in = new RectF(b.left + 1, b.top + 1, b.right - 1, b.bottom - 1);
            Path o = new Path();
            if (radii != null) o.addRoundRect(in, radii, Path.Direction.CW);
            else o.addRect(in, Path.Direction.CW);
            c.drawPath(o, p);
        }
    }

    @Override public void setAlpha(int a) { p.setAlpha(a); }
    @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
