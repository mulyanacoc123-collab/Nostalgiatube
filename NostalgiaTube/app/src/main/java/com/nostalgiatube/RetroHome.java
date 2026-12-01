package com.nostalgiatube;

import android.graphics.Color;
import android.graphics.Paint;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/** Beranda YouTube 2009: "Videos Being Watched Now", "Featured Videos" (carousel), "Most Popular" per kategori. */
final class RetroHome {
    private static final int WRAP = -2, MATCH = -1;
    private final MainActivity m;
    private final LinearLayout root;
    private LinearLayout[] cells = new LinearLayout[6];
    private int gen;

    RetroHome(MainActivity m) {
        this.m = m;
        root = new LinearLayout(m);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(4), dp(4), dp(8), dp(12));
    }

    View view() { return root; }

    private int dp(float v) { return U.dp(m, v); }

    private LinearLayout vbox() {
        LinearLayout l = new LinearLayout(m);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** Kotak bagian: bingkai abu-abu dengan batang judul. Mengembalikan wadah isi (sudah ditambahkan ke root). */
    private LinearLayout section(String title, String link, int hdrColor, final Runnable onLink) {
        LinearLayout box = vbox();
        box.setBackground(U.stroke(Color.WHITE, 0xFFCCCCCC, 0, m));
        LinearLayout hdr = new LinearLayout(m);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.setBackgroundColor(hdrColor);
        hdr.setPadding(dp(10), dp(6), dp(10), dp(6));
        hdr.addView(U.tv(m, title, 13, Color.BLACK, true));
        if (link != null) {
            TextView l = U.tv(m, "(" + link + ")", 10, 0xFF0033CC, false);
            l.setPadding(dp(6), 0, 0, 0);
            l.setFocusable(true);
            l.setOnClickListener(v -> onLink.run());
            hdr.addView(l);
        }
        box.addView(hdr);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.setMargins(0, 0, 0, dp(10));
        root.addView(box, lp);
        return box;
    }

    private FrameLayout thumb(final Video v, int w, int h) {
        FrameLayout f = new FrameLayout(m);
        f.setBackgroundColor(0xFFBDBDBD);
        f.setPadding(dp(1), dp(1), dp(1), dp(1));
        RImageView iv = new RImageView(m);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        f.addView(iv, new FrameLayout.LayoutParams(w, h));
        ImageLoader.load(iv, Img.thumb(v), Img.fallback(v));
        String d = Fmt.dur2008(v.duration);
        if (d.length() > 0) {
            TextView t = U.tv(m, d, 10, Color.WHITE, true);
            t.setBackgroundColor(0xCC000000);
            t.setPadding(dp(3), 0, dp(3), 0);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM | Gravity.END);
            lp.setMargins(0, 0, dp(2), dp(2));
            f.addView(t, lp);
        }
        f.setFocusable(true);
        f.setOnClickListener(x -> m.openVideo(v));
        return f;
    }

    private TextView titleLink(final Video v, float sp, int lines) {
        TextView t = U.tv(m, v.title, sp, 0xFF0033CC, true);
        t.setMaxLines(lines);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setFocusable(true);
        t.setOnClickListener(x -> m.openVideo(v));
        return t;
    }

    private TextView meta(String s, int color) {
        TextView t = U.tv(m, s, 10, color, false);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private View bigCard(Video v) {
        LinearLayout c = vbox();
        c.addView(thumb(v, dp(150), dp(112)));
        TextView t = titleLink(v, 12, 2);
        t.setPadding(0, dp(4), 0, 0);
        c.addView(t);
        c.addView(meta(Fmt.full(v.views) + " views", 0xFF666666));
        c.addView(meta(v.channel, 0xFF0033CC));
        return c;
    }

    private View rowCard(Video v, int w, int h) {
        LinearLayout row = new LinearLayout(m);
        row.setPadding(0, dp(3), 0, dp(3));
        row.addView(thumb(v, w, h));
        LinearLayout col = vbox();
        col.setPadding(dp(6), 0, 0, 0);
        col.addView(titleLink(v, 11, 2));
        col.addView(meta(Fmt.full(v.views) + " views", 0xFF666666));
        col.addView(meta(v.channel, 0xFF0033CC));
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP, 1f));
        return row;
    }

    private View colCard(Video v, int w) {
        LinearLayout c = vbox();
        c.setPadding(dp(4), 0, dp(4), 0);
        c.addView(thumb(v, w, w * 3 / 4));
        TextView t = titleLink(v, 11, 2);
        t.setPadding(0, dp(3), 0, 0);
        c.addView(t);
        c.addView(meta(Fmt.full(v.views) + " views", 0xFF666666));
        c.addView(meta(v.channel, 0xFF0033CC));
        return c;
    }

    /** Carousel dengan tombol panah kiri/kanan dan bilah geser yang terlihat. */
    private View carousel(List<Video> list) {
        LinearLayout wrap = new LinearLayout(m);
        wrap.setGravity(Gravity.CENTER_VERTICAL);
        wrap.setPadding(dp(4), dp(8), dp(4), dp(8));
        final HorizontalScrollView hs = new HorizontalScrollView(m);
        hs.setHorizontalScrollBarEnabled(true);
        hs.setScrollbarFadingEnabled(false);
        LinearLayout row = new LinearLayout(m);
        for (Video v : list) row.addView(colCard(v, dp(112)), new LinearLayout.LayoutParams(dp(124), WRAP));
        hs.addView(row);
        wrap.addView(arrow(IconView.TRIL, () -> hs.smoothScrollBy(-hs.getWidth() * 3 / 4, 0)));
        wrap.addView(hs, new LinearLayout.LayoutParams(0, WRAP, 1f));
        wrap.addView(arrow(IconView.TRIR, () -> hs.smoothScrollBy(hs.getWidth() * 3 / 4, 0)));
        return wrap;
    }

    private View arrow(int type, final Runnable r) {
        IconView iv = new IconView(m, type, 0xFF555555);
        iv.setBackground(new Gloss(0xFFF6F6F6, 0xFFE4E4E4, 0xFFD8D8D8, 0xFFC8C8C8, 0xFFB0B0B0, Gloss.all(dp(4))));
        iv.setOnClickListener(x -> r.run());
        return wrapSized(iv, dp(26), dp(64));
    }

    private View wrapSized(View v, int w, int h) {
        FrameLayout f = new FrameLayout(m);
        f.addView(v, new FrameLayout.LayoutParams(w, h));
        return f;
    }

    void fill(List<Video> vids) {
        gen++;
        root.removeAllViews();
        for (int i = 0; i < cells.length; i++) cells[i] = null;
        if (vids.isEmpty()) return;

        LinearLayout s1 = section("Videos Being Watched Now", "view all", 0xFFE6E6E6, () -> m.goList(0));
        LinearLayout body = new LinearLayout(m);
        body.setPadding(dp(8), dp(8), dp(8), dp(8));
        body.addView(bigCard(vids.get(0)), new LinearLayout.LayoutParams(0, WRAP, 1f));
        LinearLayout rows = vbox();
        rows.setPadding(dp(8), 0, 0, 0);
        for (int i = 1; i <= 3 && i < vids.size(); i++) rows.addView(rowCard(vids.get(i), dp(80), dp(60)));
        body.addView(rows, new LinearLayout.LayoutParams(0, WRAP, 1.4f));
        s1.addView(body);

        if (vids.size() > 4) {
            LinearLayout s2 = section("Featured Videos", null, 0xFFCFE0F7, null);
            s2.addView(carousel(vids.subList(4, Math.min(vids.size(), 24))));
        }

        LinearLayout s3 = section("Most Popular", "view all", 0xFFE6E6E6, () -> m.goList(0));
        String[] names = {"Most Popular", "Music", "Gaming", "News & Politics", "Sports", "Entertainment"};
        int[][] order = {{5, 1}, {3, 4}, {2, 0}};
        LinearLayout grid = vbox();
        grid.setPadding(dp(8), dp(4), dp(8), dp(8));
        final int g = gen;
        for (int[] pair : order) {
            LinearLayout line = new LinearLayout(m);
            for (int k = 0; k < 2; k++) {
                final int cat = pair[k];
                LinearLayout cell = vbox();
                cell.setPadding(0, dp(6), dp(6), dp(6));
                TextView hd = U.tv(m, cat == 0 ? "Top Favorited" : names[cat], 14, 0xFF0033CC, true);
                hd.setFocusable(true);
                hd.setOnClickListener(x -> m.goList(cat));
                cell.addView(hd);
                cells[cat] = cell;
                line.addView(cell, new LinearLayout.LayoutParams(0, WRAP, 1f));
                if (cat == 0) {
                    Video v = vids.get(Math.min(4, vids.size() - 1));
                    cell.addView(rowCard(v, dp(96), dp(72)));
                } else {
                    m.fetchTop(cat, (v, e) -> {
                        if (g == gen && v != null && cells[cat] != null) cells[cat].addView(rowCard(v, dp(96), dp(72)));
                    });
                }
            }
            grid.addView(line);
        }
        s3.addView(grid);
    }
}
