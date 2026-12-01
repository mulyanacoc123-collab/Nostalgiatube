package com.nostalgiatube;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Ikon digambar lewat Canvas pada kisi 24x24 (tanpa vector drawable, aman untuk KitKat). */
class IconView extends View {
    static final int SEARCH = 0, MORE = 1, CLOSE = 2, BACK = 3, LOGO = 4, BELL = 5, LIKE = 6, DISLIKE = 7,
            SHARE = 8, SPARKLE = 9, CHEVRON = 10, HOME = 11, SHORTS = 12, PLUS = 13, SUBS = 14, YOU = 15,
            CAMERA = 16, MOREH = 17, HEART = 18, MAIL = 19, LISTADD = 20, FLAG = 21, CLOCK = 22, MIC = 23, ARROWUL = 24, PLAY = 25, PAUSE = 26, VOLUME = 27, FULLSCREEN = 28,
            TRIR = 29, TRID = 30, TRIL = 31;
    private int type;
    private int color;
    private boolean filled, big, thick;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    IconView(Context c, int type, int color) {
        super(c);
        this.type = type;
        this.color = color;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        if (type != LOGO) {
            setFocusable(true);
            setBackground(U.focusBg(c));
        }
    }

    void setType(int t) { type = t; invalidate(); }

    IconView thick() { thick = true; return this; }

    void setFilled(boolean f) { filled = f; invalidate(); }

    /** big = ikon memenuhi view (bukan setengahnya). */
    IconView big() { big = true; return this; }

    private void tri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3) {
        Path t = new Path();
        t.moveTo(x1, y1);
        t.lineTo(x2, y2);
        t.lineTo(x3, y3);
        t.close();
        c.drawPath(t, p);
    }

    private void stroke() { p.setStyle(Paint.Style.STROKE); }
    private void fill() { p.setStyle(Paint.Style.FILL); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        p.setColor(color);
        if (type == LOGO) {
            fill();
            p.setColor(0xFFCC0000);
            c.drawRoundRect(new RectF(0, h * 0.1f, w, h * 0.9f), h * 0.28f, h * 0.28f, p);
            p.setColor(0xFFFFFFFF);
            tri(c, w * 0.4f, h * 0.3f, w * 0.4f, h * 0.7f, w * 0.64f, h * 0.5f);
            return;
        }
        float sc = Math.min(w, h) / (big ? 24f : 48f);
        c.save();
        c.translate(w / 2 - 12 * sc, h / 2 - 12 * sc);
        c.scale(sc, sc);
        p.setStrokeWidth(thick ? 3.2f : 2f);
        stroke();
        switch (type) {
            case SEARCH:
                c.drawCircle(10, 10, 6.5f, p);
                c.drawLine(15, 15, 21, 21, p);
                break;
            case MORE:
                fill();
                for (int k = 0; k < 3; k++) c.drawCircle(12, 5 + 7 * k, 2f, p);
                break;
            case MOREH:
                fill();
                for (int k = 0; k < 3; k++) c.drawCircle(5 + 7 * k, 12, 2f, p);
                break;
            case CLOSE:
                c.drawLine(6, 6, 18, 18, p);
                c.drawLine(18, 6, 6, 18, p);
                break;
            case BACK: {
                c.drawLine(20, 12, 5, 12, p);
                Path a = new Path();
                a.moveTo(11, 6); a.lineTo(5, 12); a.lineTo(11, 18);
                c.drawPath(a, p);
                break;
            }
            case BELL: {
                Path b = new Path();
                b.moveTo(5, 18); b.lineTo(7, 18); b.lineTo(7, 11);
                b.arcTo(new RectF(7, 4, 17, 14), 180, 180, false);
                b.lineTo(17, 18); b.lineTo(19, 18);
                c.drawPath(b, p);
                fill();
                c.drawCircle(12, 21, 1.6f, p);
                break;
            }
            case LIKE:
            case DISLIKE: {
                if (type == DISLIKE) c.rotate(180, 12, 12);
                Path t = new Path();
                t.moveTo(7, 10); t.lineTo(11, 3); t.lineTo(13, 3); t.lineTo(14, 5); t.lineTo(13, 9);
                t.lineTo(19, 9); t.lineTo(21, 11); t.lineTo(20, 19); t.lineTo(18, 21); t.lineTo(7, 21);
                t.close();
                if (filled) fill();
                c.drawPath(t, p);
                c.drawRect(3, 10, 7, 21, p);
                break;
            }
            case SHARE: {
                Path s = new Path();
                s.moveTo(21, 11); s.lineTo(13, 11); s.quadTo(4, 12, 3, 20);
                c.drawPath(s, p);
                Path a = new Path();
                a.moveTo(15, 5); a.lineTo(21, 11); a.lineTo(15, 17);
                c.drawPath(a, p);
                break;
            }
            case SPARKLE: {
                fill();
                Path s = new Path();
                s.moveTo(12, 2); s.quadTo(13, 11, 22, 12); s.quadTo(13, 13, 12, 22);
                s.quadTo(11, 13, 2, 12); s.quadTo(11, 11, 12, 2); s.close();
                c.drawPath(s, p);
                break;
            }
            case CHEVRON: {
                Path a = new Path();
                a.moveTo(6, 9); a.lineTo(12, 15); a.lineTo(18, 9);
                c.drawPath(a, p);
                break;
            }
            case HOME: {
                Path hp = new Path();
                hp.moveTo(12, 3); hp.lineTo(21, 11); hp.lineTo(19, 11); hp.lineTo(19, 21); hp.lineTo(14, 21);
                hp.lineTo(14, 15); hp.lineTo(10, 15); hp.lineTo(10, 21); hp.lineTo(5, 21); hp.lineTo(5, 11);
                hp.lineTo(3, 11); hp.close();
                if (filled) fill();
                c.drawPath(hp, p);
                break;
            }
            case SHORTS:
                c.drawRoundRect(new RectF(6, 3, 18, 21), 4, 4, p);
                fill();
                tri(c, 10.5f, 9, 10.5f, 15, 15, 12);
                break;
            case PLUS:
                c.drawCircle(12, 12, 10, p);
                c.drawLine(12, 7, 12, 17, p);
                c.drawLine(7, 12, 17, 12, p);
                break;
            case SUBS:
                c.drawRoundRect(new RectF(4, 9, 20, 21), 2, 2, p);
                c.drawLine(6, 5.5f, 18, 5.5f, p);
                c.drawLine(8, 2.5f, 16, 2.5f, p);
                fill();
                tri(c, 10, 12, 10, 18, 15, 15);
                break;
            case YOU: {
                c.drawCircle(12, 8, 4.5f, p);
                Path a = new Path();
                a.moveTo(4, 21); a.quadTo(4, 14, 12, 14); a.quadTo(20, 14, 20, 21);
                c.drawPath(a, p);
                break;
            }
            case CAMERA: {
                fill();
                c.drawRoundRect(new RectF(2, 8, 15, 17), 1.5f, 1.5f, p);
                c.drawCircle(6.2f, 5.8f, 3f, p);
                c.drawCircle(12f, 5.8f, 3f, p);
                Path a = new Path();
                a.moveTo(15, 10); a.lineTo(22, 7); a.lineTo(22, 18); a.lineTo(15, 15); a.close();
                c.drawPath(a, p);
                stroke();
                p.setStrokeWidth(2.2f);
                c.drawLine(6, 17, 3.5f, 22, p);
                c.drawLine(11, 17, 13.5f, 22, p);
                break;
            }
            case HEART: {
                fill();
                c.drawCircle(8, 8.5f, 4.5f, p);
                c.drawCircle(16, 8.5f, 4.5f, p);
                tri(c, 3.9f, 10.8f, 20.1f, 10.8f, 12, 21);
                break;
            }
            case MAIL: {
                c.drawRoundRect(new RectF(3, 5, 21, 19), 2, 2, p);
                Path a = new Path();
                a.moveTo(3, 6); a.lineTo(12, 13); a.lineTo(21, 6);
                c.drawPath(a, p);
                break;
            }
            case LISTADD:
                c.drawLine(4, 6, 16, 6, p);
                c.drawLine(4, 11, 16, 11, p);
                c.drawLine(4, 16, 11, 16, p);
                c.drawLine(18, 14, 18, 20, p);
                c.drawLine(15, 17, 21, 17, p);
                break;
            case FLAG: {
                c.drawLine(5, 3, 5, 21, p);
                fill();
                Path f = new Path();
                f.moveTo(5, 4); f.lineTo(19, 4); f.lineTo(15, 8); f.lineTo(19, 12); f.lineTo(5, 12); f.close();
                c.drawPath(f, p);
                break;
            }
            case CLOCK:
                c.drawCircle(12, 12, 9, p);
                c.drawLine(12, 7, 12, 12, p);
                c.drawLine(12, 12, 15.5f, 14.5f, p);
                break;
            case MIC: {
                fill();
                c.drawRoundRect(new RectF(9, 3, 15, 14), 3, 3, p);
                stroke();
                Path m = new Path();
                m.moveTo(6, 11); m.quadTo(6, 18, 12, 18); m.quadTo(18, 18, 18, 11);
                c.drawPath(m, p);
                c.drawLine(12, 18, 12, 21, p);
                c.drawLine(9, 21, 15, 21, p);
                break;
            }
            case ARROWUL: {
                c.drawLine(17, 17, 7, 7, p);
                Path m = new Path();
                m.moveTo(7, 15); m.lineTo(7, 7); m.lineTo(15, 7);
                c.drawPath(m, p);
                break;
            }
            case PLAY:
                fill();
                tri(c, 7, 4, 7, 20, 20, 12);
                break;
            case PAUSE:
                fill();
                c.drawRect(6, 4, 10.5f, 20, p);
                c.drawRect(13.5f, 4, 18, 20, p);
                break;
            case VOLUME: {
                fill();
                Path sp = new Path();
                sp.moveTo(3, 9); sp.lineTo(8, 9); sp.lineTo(13, 4.5f); sp.lineTo(13, 19.5f); sp.lineTo(8, 15); sp.lineTo(3, 15);
                sp.close();
                c.drawPath(sp, p);
                stroke();
                c.drawArc(new RectF(10, 7.5f, 18, 16.5f), -50, 100, false, p);
                c.drawArc(new RectF(8, 4.5f, 21, 19.5f), -50, 100, false, p);
                break;
            }
            case FULLSCREEN: {
                Path a = new Path();
                a.moveTo(4, 9); a.lineTo(4, 4); a.lineTo(9, 4);
                a.moveTo(15, 4); a.lineTo(20, 4); a.lineTo(20, 9);
                a.moveTo(20, 15); a.lineTo(20, 20); a.lineTo(15, 20);
                a.moveTo(9, 20); a.lineTo(4, 20); a.lineTo(4, 15);
                c.drawPath(a, p);
                break;
            }
            case TRIR:
                fill();
                tri(c, 7, 3, 7, 21, 19, 12);
                break;
            case TRID:
                fill();
                tri(c, 3, 7, 21, 7, 12, 19);
                break;
            case TRIL:
                fill();
                tri(c, 17, 3, 17, 21, 5, 12);
                break;
            default:
                break;
        }
        c.restore();
    }
}
