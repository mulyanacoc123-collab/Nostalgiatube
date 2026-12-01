package com.nostalgiatube;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Halaman kanal: banner, kepala (avatar, nama, Subscribe), profil, dan daftar unggahan yang terus bertambah. */
public class ChannelActivity extends Activity {
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private int mode;
    private String id, name, avatar, uploadsId = "", next = "";
    private boolean loading, first = true;
    private final List<Video> vids = new ArrayList<Video>();
    private VideoAdapter ad;
    private Prefs p;
    private TextView nameTv, subsTv, descTv;
    private RImageView avImg, bannerImg;
    private int fg, sub, panel;

    static void open(Context c, String id, String name, String avatar) {
        Intent i = new Intent(c, ChannelActivity.class);
        i.putExtra("id", id);
        i.putExtra("name", name);
        i.putExtra("avatar", avatar);
        c.startActivity(i);
    }

    private int dp(float v) { return U.dp(this, v); }

    private LinearLayout vbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = new Prefs(this);
        mode = Prefs.effectiveMode(this);
        U.setFonts(this, mode);
        id = getIntent().getStringExtra("id");
        name = getIntent().getStringExtra("name");
        avatar = getIntent().getStringExtra("avatar");
        if (id == null) id = "";
        if (name == null) name = "";
        if (avatar == null) avatar = "";

        int bg;
        if (mode == Prefs.RETRO2008) { bg = 0xFF3A24C9; fg = Color.WHITE; sub = 0xFFD2CCFF; panel = 0xFF2B1AA8; }
        else if (mode == Prefs.MOBILE2010) { bg = Color.BLACK; fg = Color.WHITE; sub = 0xFFBDBDBD; panel = 0xFF1E1E1E; }
        else { bg = Color.WHITE; fg = 0xFF0F0F0F; sub = 0xFF606060; panel = 0xFFF2F2F2; }

        int sw = U.widthPx(this);
        boolean modern = mode == Prefs.MODERN;
        ad = new VideoAdapter(this, vids, modern ? VideoAdapter.CARD : VideoAdapter.ROW2010, sw, modern ? dp(8) : 0, "Uploads");

        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setDividerHeight(0);
        lv.setCacheColorHint(0);
        lv.setBackgroundColor(bg);
        lv.addHeaderView(header(sw), null, false);
        lv.setAdapter(ad);
        lv.setOnItemClickListener((a, v, pos, rid) -> {
            Object o = a.getItemAtPosition(pos);
            if (o instanceof Video) PlayerActivity.open(ChannelActivity.this, (Video) o);
        });
        lv.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int st) {}

            @Override public void onScroll(AbsListView v, int firstV, int vis, int total) {
                if (total > 0 && firstV + vis >= total - 3) load(next);
            }
        });
        setContentView(lv);
        load("");
    }

    private View header(int sw) {
        LinearLayout h = vbox();
        bannerImg = new RImageView(this);
        bannerImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bannerImg.setVisibility(View.GONE);
        h.addView(bannerImg, new LinearLayout.LayoutParams(MATCH, sw / 4));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(12), dp(12), dp(8));
        boolean modern = mode == Prefs.MODERN;
        int av = dp(modern ? 64 : 46);
        avImg = new RImageView(this);
        avImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (modern) avImg.setRadius(av / 2f);
        row.addView(avImg, new LinearLayout.LayoutParams(av, av));
        if (avatar.length() > 0) ImageLoader.load(avImg, avatar);
        LinearLayout col = vbox();
        col.setPadding(dp(12), 0, dp(8), 0);
        nameTv = U.tv(this, name, modern ? 20 : 17, fg, true);
        nameTv.setSingleLine(true);
        nameTv.setEllipsize(TextUtils.TruncateAt.END);
        subsTv = U.tv(this, "", 12, sub, false);
        col.addView(nameTv);
        col.addView(subsTv);
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView sb = U.tv(this, modern ? "Berlangganan" : "Subscribe", 13, modern ? Color.WHITE : Color.BLACK, true);
        sb.setGravity(Gravity.CENTER);
        sb.setFocusable(true);
        if (modern) {
            sb.setBackground(U.rect(0xFF0F0F0F, 18, this));
            sb.setPadding(dp(14), 0, dp(14), 0);
        } else {
            sb.setBackground(new Gloss(0xFFFCE48A, 0xFFF6C940, 0xFFF1B92A, 0xFFE9A90E, 0xFFC99A00, Gloss.all(dp(3))));
            sb.setPadding(dp(10), 0, dp(10), 0);
        }
        sb.setOnClickListener(v -> Toast.makeText(this, "Berlangganan memerlukan login (belum didukung)", Toast.LENGTH_SHORT).show());
        row.addView(sb, new LinearLayout.LayoutParams(WRAP, dp(34)));
        h.addView(row);

        if (mode == Prefs.RETRO2008) {
            LinearLayout chips = new LinearLayout(this);
            chips.setPadding(dp(12), 0, dp(12), dp(8));
            String[] cn = {"All", "Uploads", "Live", "Playlists"};
            for (int i = 0; i < cn.length; i++) {
                TextView c = U.tv(this, cn[i], 12, i == 1 ? Color.WHITE : Color.BLACK, true);
                c.setPadding(dp(10), dp(3), dp(10), dp(3));
                c.setBackground(U.rect(i == 1 ? 0xFF000000 : 0xFFE6E6E6, 3, this));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP, WRAP);
                lp.setMargins(0, 0, dp(6), 0);
                chips.addView(c, lp);
            }
            h.addView(chips);
        }

        LinearLayout prof = vbox();
        prof.setBackgroundColor(panel);
        prof.setPadding(dp(12), dp(10), dp(12), dp(10));
        prof.addView(U.tv(this, mode == Prefs.MODERN ? "Tentang" : "Profile", 15, fg, true));
        descTv = U.tv(this, "", 12, sub, false);
        descTv.setMaxLines(5);
        descTv.setEllipsize(TextUtils.TruncateAt.END);
        descTv.setPadding(0, dp(4), 0, 0);
        prof.addView(descTv);
        h.addView(prof, new LinearLayout.LayoutParams(MATCH, WRAP));

        TextView up = U.tv(this, mode == Prefs.MODERN ? "Video" : "Uploads", 15, fg, true);
        up.setPadding(dp(12), dp(12), dp(12), dp(6));
        h.addView(up);
        return h;
    }

    private void load(final String token) {
        if (loading) return;
        if (!first && token.length() == 0) return;
        loading = true;
        final String up = uploadsId;
        final String hl = mode == Prefs.MODERN ? "id" : "en";
        Http.<Source.ChanPage>async(() -> Source.channel(p, hl, id, up, token), (r, e) -> {
            loading = false;
            if (isFinishing()) return;
            if (e != null || r == null) {
                if (first) {
                    first = false;
                    subsTv.setText("Gagal memuat: " + (e == null ? "" : e.getMessage()));
                }
                return;
            }
            if (first) {
                first = false;
                Api.Channel c = r.info;
                if (c.title.length() > 0) nameTv.setText(c.title);
                if (c.subs >= 0) subsTv.setText(Fmt.compact(c.subs) + " subscribers");
                else if (c.handle.length() > 0) subsTv.setText(c.handle);
                if (c.desc.length() > 0) descTv.setText(c.desc);
                if (c.avatar.length() > 0) { avatar = c.avatar; ImageLoader.load(avImg, avatar); }
                if (c.banner.length() > 0) {
                    bannerImg.setVisibility(View.VISIBLE);
                    ImageLoader.load(bannerImg, c.banner);
                }
                if (c.uploads.length() > 0) uploadsId = c.uploads;
            }
            Set<String> have = new HashSet<String>();
            for (Video v : vids) have.add(v.id);
            for (Video v : r.page.items) {
                if (!have.add(v.id)) continue;
                if (v.avatar.length() == 0) v.avatar = avatar;
                vids.add(v);
            }
            next = r.page.next;
            ad.notifyDataSetChanged();
        });
    }
}
