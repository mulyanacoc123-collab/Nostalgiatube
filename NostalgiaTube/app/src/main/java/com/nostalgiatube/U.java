package com.nostalgiatube;

import android.app.UiModeManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.view.View;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

final class U {
    private U() {}

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    static GradientDrawable rect(int color, float radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    static GradientDrawable stroke(int fill, int line, float radiusDp, Context c) {
        GradientDrawable g = rect(fill, radiusDp, c);
        g.setStroke(Math.max(1, dp(c, 1)), line);
        return g;
    }

    static Drawable focusBg(Context c) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, rect(0x44888888, 24, c));
        s.addState(new int[]{}, new ColorDrawable(0));
        return s;
    }

    static Typeface tfReg, tfBold, tfLogo;

    static void setFonts(Context c, int mode) {
        Img.init(c);
        try {
            if (mode == Prefs.MOBILE2010) {
                tfReg = Typeface.createFromAsset(c.getAssets(), "fonts/droid_regular.ttf");
                tfBold = Typeface.createFromAsset(c.getAssets(), "fonts/droid_bold.ttf");
            } else if (mode == Prefs.RETRO2008) {
                tfReg = Typeface.createFromAsset(c.getAssets(), "fonts/arial_regular.ttf");
                tfBold = Typeface.createFromAsset(c.getAssets(), "fonts/arial_bold.ttf");
            } else {
                tfReg = Typeface.DEFAULT;
                tfBold = Typeface.DEFAULT_BOLD;
            }
            tfLogo = Typeface.createFromAsset(c.getAssets(), "fonts/logo_bold.ttf");
        } catch (Exception e) {
            tfReg = Typeface.DEFAULT;
            tfBold = Typeface.DEFAULT_BOLD;
            tfLogo = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        }
    }

    static Typeface font(boolean bold) {
        if (bold) return tfBold != null ? tfBold : Typeface.DEFAULT_BOLD;
        return tfReg != null ? tfReg : Typeface.DEFAULT;
    }

    /** Skala ukuran untuk tema 2010: desain referensi lebar 320dp. */
    static float s2010(Context c) {
        return Math.min(1.3f, Math.max(1f, screenDp(c) / 320f));
    }

    static TextView tv(Context c, String t, float sp, int color, boolean bold) {
        TextView v = new TextView(c);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(font(bold));
        return v;
    }

    static int screenDp(Context c) { return c.getResources().getConfiguration().screenWidthDp; }

    static int widthPx(Context c) { return c.getResources().getDisplayMetrics().widthPixels; }

    static int heightPx(Context c) { return c.getResources().getDisplayMetrics().heightPixels; }

    static boolean isTv(Context c) {
        UiModeManager m = (UiModeManager) c.getSystemService(Context.UI_MODE_SERVICE);
        return m != null && m.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION;
    }

    static boolean retroAllowed(Context c) {
        return isTv(c) || c.getResources().getConfiguration().smallestScreenWidthDp >= 600;
    }

    interface Idx { void on(int i); }

    /** Logo teks gaya 2008/2010: "You" + kotak merah "Tube" (font kondensed tebal). */
    static LinearLayout logoText(Context c, int color, float sp) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        TextView a = tv(c, "You", sp, color, true);
        TextView t = tv(c, "Tube", sp, 0xFFFFFFFF, true);
        if (tfLogo != null) { a.setTypeface(tfLogo); t.setTypeface(tfLogo); }
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFEA463F, 0xFFB5120D});
        g.setCornerRadius(dp(c, 5));
        g.setStroke(Math.max(1, dp(c, 1)), 0xFF8A0E0A);
        t.setBackground(g);
        t.setPadding(dp(c, 4), 0, dp(c, 4), 0);
        l.addView(a);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(c, 2), 0, 0, 0);
        l.addView(t, lp);
        return l;
    }

    /** Latar header Android 2.x: abu-abu tua mengkilap dengan garis tepi abu-abu terang. */
    static Drawable header2010Bg(Context c) {
        return new Gloss(0xFF5C5C5C, 0xFF303030, 0xFF1A1A1A, 0xFF090909, 0xFF9C9C9C, Gloss.all(dp(c, 6)));
    }

    /** Baris judul header 2010: logo | kamera | cari. */
    static LinearLayout titleBar2010(Context c, View.OnClickListener onCam, View.OnClickListener onSearch) {
        float s = s2010(c);
        LinearLayout t = new LinearLayout(c);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(c, 8 * s), 0, 0, 0);
        t.addView(logoText(c, 0xFFFFFFFF, 24 * s));
        View sp = new View(c);
        t.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        int[] types = {IconView.CAMERA, IconView.SEARCH};
        View.OnClickListener[] cl = {onCam, onSearch};
        for (int i = 0; i < 2; i++) {
            View line = new View(c);
            line.setBackgroundColor(0xFF050505);
            t.addView(line, new LinearLayout.LayoutParams(Math.max(1, dp(c, 1)), dp(c, 34 * s)));
            IconView iv = new IconView(c, types[i], 0xFFB4B4B4).thick();
            iv.setOnClickListener(cl[i]);
            t.addView(iv, new LinearLayout.LayoutParams(dp(c, 52 * s), dp(c, 50 * s)));
        }
        return t;
    }

    /** Tab biru ala 2008; sel = indeks tab terpilih. */
    static LinearLayout retroTabs(Context c, String[] names, int sel, final Idx cb) {
        LinearLayout tabs = new LinearLayout(c);
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            boolean s = i == sel;
            TextView t = tv(c, names[i], 13, s ? 0xFF000000 : 0xFF0033CC, true);
            t.setGravity(Gravity.CENTER);
            t.setFocusable(true);
            t.setPadding(dp(c, 16), dp(c, 6), dp(c, 16), dp(c, 6));
            float r = dp(c, 6);
            GradientDrawable g = s ? new GradientDrawable()
                    : new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFD9E6FA, 0xFFA9C1EA});
            if (s) g.setColor(0xFFE6E6E6);
            g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
            t.setBackground(g);
            t.setOnClickListener(v -> cb.on(idx));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, 0, dp(c, 3), 0);
            tabs.addView(t, lp);
        }
        return tabs;
    }
}
