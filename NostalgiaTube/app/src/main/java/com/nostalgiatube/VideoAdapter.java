package com.nostalgiatube;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.text.Html;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

class VideoAdapter extends BaseAdapter {
    static final int CARD = 0, FEED2008 = 1, ROW2010 = 2, ROW2008 = 3, ROWMOD = 4;
    private static final int[] PALETTE = {0xFFE53935, 0xFF8E24AA, 0xFF3949AB, 0xFF00897B, 0xFFF4511E, 0xFF546E7A};
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private final Context c;
    private final List<Video> data;
    private final int kind, itemW, padH;
    private final String source;

    private static class H {
        RImageView thumb, avImg;
        TextView dur, title, l1, l2, l3, l4, l5, stars, avatar;
        IconView more;
    }

    VideoAdapter(Context c, List<Video> data, int kind, int itemW, int padH, String source) {
        this.c = c; this.data = data; this.kind = kind; this.itemW = itemW; this.padH = padH; this.source = source;
    }

    @Override public int getCount() { return data.size(); }
    @Override public Object getItem(int i) { return data.get(i); }
    @Override public long getItemId(int i) { return i; }

    @Override public View getView(int i, View cv, ViewGroup parent) {
        H h;
        if (cv == null) {
            h = new H();
            cv = build(h);
            cv.setTag(h);
        } else {
            h = (H) cv.getTag();
        }
        bind(h, data.get(i));
        return cv;
    }

    private int dp(float v) { return U.dp(c, v); }

    private TextView text(float sp, int color, boolean bold, int maxLines) {
        TextView t = U.tv(c, "", sp, color, bold);
        if (maxLines > 0) {
            t.setMaxLines(maxLines);
            t.setEllipsize(TextUtils.TruncateAt.END);
        }
        return t;
    }

    private LinearLayout vbox() {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** durStyle: 0 = tanpa durasi, 1 = kotak hitam (modern), 2 = teks polos bergaris bayangan (2010). */
    private FrameLayout thumbFrame(H h, int w, int ht, float radius, int durStyle) {
        FrameLayout f = new FrameLayout(c);
        RImageView iv = new RImageView(c);
        iv.setRadius(dp(radius));
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        h.thumb = iv;
        f.addView(iv, new FrameLayout.LayoutParams(w, ht));
        if (durStyle != 0) {
            float s = U.s2010(c);
            TextView d = U.tv(c, "", durStyle == 1 ? 11 : 13 * s, Color.WHITE, durStyle == 1);
            if (durStyle == 1) {
                d.setPadding(dp(4), dp(1), dp(4), dp(1));
                d.setBackground(U.rect(0xCC000000, radius > 0 ? 4 : 0, c));
            } else {
                d.setBackgroundColor(0xE6000000);
                d.setPadding(dp(3 * s), 0, dp(3 * s), 0);
            }
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM | Gravity.END);
            lp.setMargins(0, 0, dp(durStyle == 1 ? 6 : 2), dp(durStyle == 1 ? 6 : 2));
            f.addView(d, lp);
            h.dur = d;
        }
        return f;
    }

    private void border(FrameLayout f, int color) {
        f.setBackgroundColor(color);
        f.setPadding(dp(1), dp(1), dp(1), dp(1));
    }

    private View build(H h) {
        switch (kind) {
            case FEED2008: return buildFeed2008(h);
            case ROW2010: return buildRow2010(h);
            case ROW2008: return buildRow2008(h);
            case ROWMOD: return buildRowMod(h);
            default: return buildCard(h);
        }
    }

    // ---- Modern: kartu seperti beranda YouTube sekarang ----
    private View buildCard(H h) {
        LinearLayout root = vbox();
        root.setPadding(padH, 0, padH, dp(16));
        int tw = itemW - 2 * padH;
        root.addView(thumbFrame(h, tw, tw * 9 / 16, 12, 1));

        LinearLayout row = new LinearLayout(c);
        row.setPadding(dp(8), dp(12), 0, 0);
        FrameLayout af = new FrameLayout(c);
        h.avatar = U.tv(c, "", 15, Color.WHITE, true);
        h.avatar.setGravity(Gravity.CENTER);
        af.addView(h.avatar, new FrameLayout.LayoutParams(dp(36), dp(36)));
        h.avImg = new RImageView(c);
        h.avImg.setRadius(dp(18));
        h.avImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        af.addView(h.avImg, new FrameLayout.LayoutParams(dp(36), dp(36)));
        row.addView(af, new LinearLayout.LayoutParams(dp(36), dp(36)));

        LinearLayout col = vbox();
        col.setPadding(dp(12), 0, dp(4), 0);
        h.title = text(15, 0xFF0F0F0F, false, 2);
        h.l1 = text(12, 0xFF606060, false, 2);
        h.l1.setPadding(0, dp(2), 0, 0);
        col.addView(h.title);
        col.addView(h.l1);
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP, 1f));

        h.more = new IconView(c, IconView.MORE, 0xFF0F0F0F);
        h.more.setFocusable(false);
        row.addView(h.more, new LinearLayout.LayoutParams(dp(40), dp(40)));
        root.addView(row);
        return root;
    }

    private View buildRowMod(H h) {
        LinearLayout row = new LinearLayout(c);
        row.setPadding(dp(12), dp(6), dp(12), dp(6));
        row.addView(thumbFrame(h, dp(168), dp(94), 10, 1));
        LinearLayout col = vbox();
        col.setPadding(dp(10), 0, 0, 0);
        h.title = text(14, 0xFF0F0F0F, false, 3);
        h.l1 = text(12, 0xFF606060, false, 3);
        col.addView(h.title);
        col.addView(h.l1);
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP, 1f));
        return row;
    }

    // ---- YouTube 2008: daftar "Featured Videos" (thumbnail, judul + deskripsi, info kanan) ----
    private View buildFeed2008(H h) {
        LinearLayout root = vbox();
        LinearLayout row = new LinearLayout(c);
        row.setPadding(dp(4), dp(10), dp(4), dp(10));
        FrameLayout f = thumbFrame(h, dp(120), dp(90), 0, 0);
        border(f, 0xFFBDBDBD);
        row.addView(f, new LinearLayout.LayoutParams(WRAP, WRAP));

        LinearLayout mid = vbox();
        mid.setPadding(dp(12), 0, dp(8), 0);
        h.title = text(16, 0xFF0033CC, true, 2);
        h.title.setPaintFlags(h.title.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        h.l1 = text(13, 0xFF000000, false, 3);
        h.l1.setPadding(0, dp(4), 0, 0);
        mid.addView(h.title);
        mid.addView(h.l1);
        row.addView(mid, new LinearLayout.LayoutParams(0, WRAP, 1f));

        LinearLayout right = vbox();
        h.l2 = text(11, 0xFF666666, false, 1);
        h.l3 = text(11, 0xFF333333, false, 1);
        h.stars = text(11, 0xFF666666, false, 1);
        h.l4 = text(11, 0xFF000000, true, 1);
        h.l5 = text(11, 0xFF666666, false, 1);
        right.addView(h.l2);
        right.addView(h.l3);
        right.addView(h.stars);
        right.addView(h.l4);
        right.addView(h.l5);
        row.addView(right, new LinearLayout.LayoutParams(dp(150), WRAP));
        root.addView(row);
        View line = new View(c);
        line.setBackgroundColor(0xFFDDDDDD);
        root.addView(line, new LinearLayout.LayoutParams(MATCH, 1));
        return root;
    }

    // ---- YouTube mobile 2010 (Android 2.x): baris gelap, ukuran mengikuti desain 320dp ----
    private View buildRow2010(H h) {
        float s = U.s2010(c);
        LinearLayout row = new LinearLayout(c);
        row.setPadding(dp(3 * s), dp(7 * s), dp(8 * s), dp(7 * s));
        FrameLayout f = thumbFrame(h, dp(84 * s), dp(62 * s), 0, 2);
        f.setBackgroundColor(0xFF777777);
        f.setPadding(dp(1.5f), dp(1.5f), dp(1.5f), dp(1.5f));
        row.addView(f, new LinearLayout.LayoutParams(WRAP, WRAP));
        LinearLayout col = vbox();
        col.setPadding(dp(6 * s), 0, 0, 0);
        h.title = text(14.5f * s, Color.WHITE, true, 2);
        h.l1 = text(14 * s, 0xFFBDBDBD, false, 1);
        h.l2 = text(14 * s, 0xFFBDBDBD, false, 1);
        col.addView(h.title);
        col.addView(h.l1);
        col.addView(h.l2);
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP, 1f));
        return row;
    }

    // ---- YouTube 2008: baris kecil (video terkait) ----
    private View buildRow2008(H h) {
        LinearLayout root = vbox();
        LinearLayout row = new LinearLayout(c);
        row.setPadding(dp(6), dp(5), dp(6), dp(5));
        FrameLayout f = thumbFrame(h, dp(62), dp(46), 0, 0);
        border(f, 0xFFBDBDBD);
        row.addView(f);
        LinearLayout col = vbox();
        col.setPadding(dp(8), 0, 0, 0);
        h.title = text(12, 0xFF0033CC, true, 2);
        h.title.setPaintFlags(h.title.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        h.l1 = text(11, 0xFF666666, false, 1);
        h.l2 = text(11, 0xFF666666, false, 1);
        col.addView(h.title);
        col.addView(h.l1);
        col.addView(h.l2);
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP, 1f));
        root.addView(row);
        View line = new View(c);
        line.setBackgroundColor(0xFFEEEEEE);
        root.addView(line, new LinearLayout.LayoutParams(MATCH, 1));
        return root;
    }

    private void share(Video v) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, v.title + "\nhttps://youtu.be/" + v.id);
        c.startActivity(Intent.createChooser(i, null));
    }

    private void bind(H h, final Video v) {
        ImageLoader.load(h.thumb, Img.thumb(v), Img.fallback(v));
        if (h.dur != null) {
            if (v.duration == null || v.duration.length() == 0) {
                h.dur.setVisibility(View.GONE);
            } else {
                h.dur.setVisibility(View.VISIBLE);
                h.dur.setText(v.duration);
            }
        }
        h.title.setText(v.title);
        String ch = TextUtils.htmlEncode(v.channel);
        switch (kind) {
            case FEED2008: {
                String d = v.desc.replace('\n', ' ').trim();
                h.l1.setText(d.length() > 160 ? d.substring(0, 160) + "..." : d);
                h.l2.setText(Html.fromHtml("<font color='#666666'>From:</font> <font color='#0033CC'>" + ch + "</font>"));
                h.l3.setText(Html.fromHtml("<font color='#666666'>Views:</font> " + Fmt.full(v.views)));
                h.stars.setText(Html.fromHtml("<font color='#CC3333'>\u2605\u2605\u2605\u2605\u2605</font>"));
                h.l4.setText(Fmt.dur2008(v.duration));
                h.l5.setText(Html.fromHtml("<font color='#666666'>More in</font> <font color='#0033CC'>"
                        + TextUtils.htmlEncode(Fmt.category(v.category)) + "</font>"));
                break;
            }
            case ROW2010:
                h.l1.setText("by " + v.channel);
                h.l2.setText(Fmt.full(v.views) + " views");
                break;
            case ROW2008:
                h.l1.setText(Html.fromHtml("<b><font color='#000000'>" + Fmt.dur2008(v.duration) + "</font></b> <font color='#666666'>From:</font> <font color='#0033CC'>" + ch + "</font>"));
                h.l2.setText("Views: " + Fmt.full(v.views));
                break;
            case ROWMOD:
                h.l1.setText(v.channel + "\n" + Fmt.compact(v.views) + " x ditonton \u00B7 " + Fmt.when(v, false));
                break;
            default: {
                h.l1.setText(v.channel + " \u00B7 " + Fmt.compact(v.views) + " x ditonton \u00B7 " + Fmt.when(v, false));
                h.avatar.setText(v.channel.length() > 0 ? v.channel.substring(0, 1).toUpperCase() : "?");
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(PALETTE[Math.abs(v.channel.hashCode() % PALETTE.length)]);
                h.avatar.setBackground(g);
                if (v.avatar.length() > 0) {
                    h.avImg.setVisibility(View.VISIBLE);
                    ImageLoader.load(h.avImg, v.avatar);
                } else {
                    h.avImg.setVisibility(View.GONE);
                }
                h.more.setOnClickListener(x -> share(v));
                break;
            }
        }
    }
}
