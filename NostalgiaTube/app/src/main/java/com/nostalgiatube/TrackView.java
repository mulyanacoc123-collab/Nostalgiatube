package com.nostalgiatube;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Seekbar sederhana: jalur + bagian terisi + (opsional) kenop. Mengirim posisi 0..1 saat jari dilepas. */
class TrackView extends View {
    interface Listener { void onSeek(float frac); }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int bg, fg, knobColor;
    private final float trackPx;
    private final boolean knob;
    private float frac;
    private boolean dragging;
    private Listener l;

    TrackView(Context c, int bg, int fg, float trackDp, boolean knob, int knobColor) {
        super(c);
        this.bg = bg; this.fg = fg; this.knob = knob; this.knobColor = knobColor;
        this.trackPx = U.dp(c, trackDp);
        setFocusable(true);
    }

    void setListener(Listener l) { this.l = l; }

    void setFrac(float f) {
        if (dragging) return;
        frac = Math.max(0f, Math.min(1f, f));
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cy = h / 2f;
        float pad = knob ? h * 0.35f : 0f;
        float left = pad, right = w - pad;
        p.setStyle(Paint.Style.FILL);
        p.setColor(bg);
        c.drawRoundRect(new RectF(left, cy - trackPx / 2, right, cy + trackPx / 2), trackPx / 2, trackPx / 2, p);
        float x = left + (right - left) * frac;
        p.setColor(fg);
        c.drawRoundRect(new RectF(left, cy - trackPx / 2, x, cy + trackPx / 2), trackPx / 2, trackPx / 2, p);
        if (knob) {
            p.setColor(knobColor);
            c.drawCircle(x, cy, h * 0.3f, p);
        }
    }

    private void update(float x) {
        float pad = knob ? getHeight() * 0.35f : 0f;
        float span = Math.max(1f, getWidth() - 2 * pad);
        frac = Math.max(0f, Math.min(1f, (x - pad) / span));
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                dragging = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                update(e.getX());
                return true;
            case MotionEvent.ACTION_MOVE:
                update(e.getX());
                return true;
            case MotionEvent.ACTION_UP:
                update(e.getX());
                dragging = false;
                if (l != null) l.onSeek(frac);
                return true;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }
}
