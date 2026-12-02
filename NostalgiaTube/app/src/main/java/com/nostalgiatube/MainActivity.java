package com.nostalgiatube;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.Html;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Locale;

public class MainActivity extends Activity {
    static final String[] CAT_EN = {"Most Popular", "Music", "Gaming", "News", "Sports", "Entertainment"};
    static final String[] CAT_2010 = {"Most viewed", "Music", "Gaming", "News", "Sports", "Entertainment"};
    static final String[] CAT_ID = {"Semua", "Musik", "Game", "Berita", "Olahraga", "Hiburan"};
    static final String[] CAT_CODE = {null, "10", "20", "25", "17", "24"};
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    /** Diisi halaman tonton 2010 saat ikon cari ditekan. */
    static boolean pendingSearch;
    /** Diisi halaman tonton 2008 saat pencarian dijalankan di sana. */
    static String pendingQuery;

    private static String cacheKey, cacheToken = "";
    private static List<Video> cacheList;
    private static final Video[] topCache = new Video[6];
    private static String topKey = "";

    Prefs p;
    int mode, kind, itemW, padH;
    GridView grid;
    TextView msg, panelTitle, heading;
    ProgressBar bar;
    EditText searchBox;
    View titleGroup, searchGroup;
    LinearLayout catRow, featured, historyBox;
    int catIndex = 0, loadId = 0;
    String query = null;
    List<Video> videos = new ArrayList<Video>();
    String nextToken = "";
    boolean loadingMore, retroList;
    VideoAdapter adapter;
    RetroHome home;
    ScrollView dash;
    View listHead;
    FrameLayout content;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = new Prefs(this);
        mode = Prefs.effectiveMode(this);
        U.setFonts(this, mode);
        if (b != null) {
            catIndex = b.getInt("cat", 0);
            query = b.getString("query");
        }
        buildUi();
        if (p.apiKey().length() == 0) showSettings();
        load();
        showCrash();
    }

    /** Memadatkan baris beruntun yang sama (mis. StackOverflowError) dan membatasi panjang agar aman dibagikan (batas Binder ~1MB). */
    private static String compactTrace(String s) {
        if (s == null || s.length() == 0) return "";
        StringBuilder b = new StringBuilder();
        String[] lines = s.split("\n");
        String prev = null;
        int n = 0;
        for (String l : lines) {
            if (l.equals(prev)) { n++; continue; }
            if (n > 0) b.append("  ... baris di atas diulang ").append(n).append(" kali lagi\n");
            n = 0;
            prev = l;
            b.append(l).append('\n');
            if (b.length() > 20000) break;
        }
        if (n > 0) b.append("  ... baris di atas diulang ").append(n).append(" kali lagi\n");
        return b.length() > 20000 ? b.substring(0, 20000) + "\n...(dipotong)" : b.toString();
    }

    /** Menampilkan laporan error dari sesi sebelumnya (jika aplikasi sempat berhenti mendadak). */
    private void showCrash() {
        final String cr = compactTrace(p.crash());
        if (cr.length() == 0) return;
        p.clearCrash();
        ScrollView sv = new ScrollView(this);
        TextView t = new TextView(this);
        t.setTextIsSelectable(true);
        t.setTypeface(android.graphics.Typeface.MONOSPACE);
        t.setTextSize(10);
        t.setPadding(dp(12), dp(8), dp(12), dp(8));
        t.setText(cr.length() > 3500 ? cr.substring(0, 3500) : cr);
        sv.addView(t);
        new AlertDialog.Builder(this)
                .setTitle("Aplikasi sempat berhenti")
                .setView(sv)
                .setPositiveButton("Tutup", null)
                .setNegativeButton("Bagikan", (d, w) -> {
                    android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(android.content.Intent.EXTRA_TEXT, cr);
                    startActivity(android.content.Intent.createChooser(i, null));
                })
                .show();
    }

    @Override protected void onResume() {
        super.onResume();
        if (pendingSearch) {
            pendingSearch = false;
            openSearch(true);
        }
        if (pendingQuery != null) {
            String q = pendingQuery;
            pendingQuery = null;
            if (searchBox != null) searchBox.setText(q);
            doSearch(q);
        }
    }

    @Override protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        o.putInt("cat", catIndex);
        o.putString("query", query);
    }

    private int dp(float v) { return U.dp(this, v); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private LinearLayout vbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    // ================= UI =================

    private void buildUi() {
        LinearLayout root = vbox();
        root.setBackgroundColor(mode == Prefs.MOBILE2010 ? Color.BLACK : Color.WHITE);

        if (mode == Prefs.RETRO2008) root.addView(headerRetro());
        else if (mode == Prefs.MOBILE2010) root.addView(header2010());
        else root.addView(headerModern());

        int wdp = U.screenDp(this);
        int cols;
        int totalW = U.widthPx(this);
        if (mode == Prefs.RETRO2008) {
            kind = VideoAdapter.FEED2008;
            cols = 1;
            totalW = totalW * 2 / 3 - dp(16);
            padH = 0;
        } else if (mode == Prefs.MOBILE2010) {
            kind = VideoAdapter.ROW2010;
            cols = Math.max(1, wdp / 480);
            padH = 0;
        } else {
            kind = VideoAdapter.CARD;
            cols = Math.max(1, wdp / 340);
            padH = dp(8);
        }
        itemW = totalW / cols;

        content = new FrameLayout(this);
        grid = new GridView(this);
        grid.setNumColumns(cols);
        grid.setVerticalSpacing(0);
        grid.setHorizontalSpacing(0);
        grid.setCacheColorHint(0);
        grid.setOnItemClickListener((a, v, pos, id) -> {
            Object o = a.getItemAtPosition(pos);
            if (o instanceof Video) PlayerActivity.open(MainActivity.this, (Video) o);
        });
        grid.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int st) {}

            @Override public void onScroll(AbsListView v, int first, int vis, int total) {
                if (total > 0 && first + vis >= total - 4) loadMore();
            }
        });
        content.addView(grid, new FrameLayout.LayoutParams(MATCH, MATCH));

        msg = U.tv(this, "", 14, mode == Prefs.MOBILE2010 ? 0xFFBBBBBB : 0xFF606060, false);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(dp(24), dp(24), dp(24), dp(24));
        msg.setVisibility(View.GONE);
        content.addView(msg, new FrameLayout.LayoutParams(MATCH, MATCH));

        bar = new ProgressBar(this);
        bar.setVisibility(View.GONE);
        content.addView(bar, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER));

        // riwayat pencarian (modern): menutupi daftar saat kolom cari terbuka
        historyBox = vbox();
        historyBox.setBackgroundColor(Color.WHITE);
        ScrollView hsv = new ScrollView(this);
        hsv.setBackgroundColor(Color.WHITE);
        hsv.addView(historyBox);
        hsv.setVisibility(View.GONE);
        content.addView(hsv, new FrameLayout.LayoutParams(MATCH, MATCH));

        if (mode == Prefs.RETRO2008) {
            LinearLayout body = new LinearLayout(this);
            LinearLayout left = vbox();
            left.setPadding(dp(12), dp(8), dp(4), 0);
            LinearLayout head = vbox();
            LinearLayout tr = new LinearLayout(this);
            tr.setGravity(Gravity.CENTER_VERTICAL);
            panelTitle = U.tv(this, "Featured Videos", 22, Color.BLACK, true);
            tr.addView(panelTitle, new LinearLayout.LayoutParams(0, WRAP, 1f));
            TextView more = rlink("Back to Home", 12, true);
            more.setOnClickListener(v -> goHome());
            tr.addView(more);
            head.addView(tr);
            HorizontalScrollView sn = (HorizontalScrollView) retroSubnav();
            head.addView(sn);
            View rule = new View(this);
            rule.setBackgroundColor(0xFFDDDDDD);
            head.addView(rule, new LinearLayout.LayoutParams(MATCH, 1));
            listHead = head;
            left.addView(head);
            home = new RetroHome(this);
            dash = new ScrollView(this);
            dash.addView(home.view());
            left.addView(dash, new LinearLayout.LayoutParams(MATCH, 0, 1f));
            left.addView(content, new LinearLayout.LayoutParams(MATCH, 0, 1f));
            body.addView(left, new LinearLayout.LayoutParams(0, MATCH, 2f));
            body.addView(buildSide(), new LinearLayout.LayoutParams(0, MATCH, 1f));
            root.addView(body, new LinearLayout.LayoutParams(MATCH, 0, 1f));
            styleChips();
        } else {
            if (mode == Prefs.MOBILE2010) root.addView(headingRow2010());
            root.addView(content, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        }
        if (mode == Prefs.MODERN && !U.isTv(this)) root.addView(bottomNav());
        setContentView(root);
        styleChips();
    }

    private View spacer() {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return v;
    }

    /** Bar atas dengan dua keadaan: judul (titleRow) dan kolom cari. old = gaya Android 2010. */
    private View headerBar(LinearLayout titleRow, int fg, int hint, boolean old) {
        FrameLayout f = new FrameLayout(this);
        float s = U.s2010(this);
        int h = old ? dp(50 * s) : dp(56);
        titleGroup = titleRow;
        f.addView(titleRow, new FrameLayout.LayoutParams(MATCH, h));

        LinearLayout sg = new LinearLayout(this);
        sg.setGravity(Gravity.CENTER_VERTICAL);
        sg.setVisibility(View.GONE);
        searchGroup = sg;
        searchBox = new EditText(this);
        searchBox.setSingleLine(true);
        searchBox.setTypeface(U.font(false));
        searchBox.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchBox.setOnEditorActionListener((v, a, e) -> { doSearch(v.getText().toString()); return true; });
        if (old) {
            IconView lg = new IconView(this, IconView.LOGO, 0);
            lg.setFocusable(true);
            lg.setOnClickListener(v -> openSearch(false));
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(dp(32), dp(24));
            ll.setMargins(dp(8), 0, dp(6), 0);
            sg.addView(lg, ll);
            searchBox.setTextColor(Color.BLACK);
            searchBox.setHintTextColor(0xFF777777);
            searchBox.setHint("Search YouTube");
            searchBox.setTextSize(15 * s);
            searchBox.setBackground(U.stroke(0xFFF2F2F2, 0xFF9A9A9A, 3, this));
            searchBox.setPadding(dp(8), 0, dp(8), 0);
            sg.addView(searchBox, new LinearLayout.LayoutParams(0, dp(36 * s), 1f));
            IconView go = new IconView(this, IconView.SEARCH, 0xFF333333).thick();
            go.setBackground(U.stroke(0xFFDDDDDD, 0xFF888888, 3, this));
            go.setOnClickListener(v -> doSearch(searchBox.getText().toString()));
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(dp(42 * s), dp(36 * s));
            gl.setMargins(dp(4), 0, dp(6), 0);
            sg.addView(go, gl);
        } else {
            IconView back = new IconView(this, IconView.BACK, fg);
            back.setOnClickListener(v -> openSearch(false));
            sg.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
            searchBox.setTextColor(fg);
            searchBox.setHintTextColor(hint);
            searchBox.setHint("Telusuri YouTube");
            searchBox.setTextSize(16);
            searchBox.setBackground(U.rect(0xFFF2F2F2, 20, this));
            searchBox.setPadding(dp(16), 0, dp(16), 0);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, dp(40), 1f);
            sg.addView(searchBox, sl);
            IconView mic = new IconView(this, IconView.MIC, fg);
            mic.setBackground(U.rect(0xFFF2F2F2, 20, this));
            mic.setOnClickListener(v -> toast("Pencarian suara belum tersedia"));
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(dp(40), dp(40));
            ml.setMargins(dp(8), 0, dp(10), 0);
            sg.addView(mic, ml);
            searchBox.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void afterTextChanged(Editable e) {
                    if (searchGroup.getVisibility() == View.VISIBLE) showHistory(e.toString());
                }
            });
        }
        f.addView(sg, new FrameLayout.LayoutParams(MATCH, h));
        return f;
    }

    // ---------- Modern ----------

    private View headerModern() {
        LinearLayout t = new LinearLayout(this);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(14), 0, dp(6), 0);
        t.addView(new IconView(this, IconView.LOGO, 0), new LinearLayout.LayoutParams(dp(30), dp(22)));
        TextView name = U.tv(this, "NostalgiaTube", 20, 0xFF0F0F0F, true);
        name.setPadding(dp(6), 0, 0, 0);
        t.addView(name);
        t.addView(spacer());
        IconView bell = new IconView(this, IconView.BELL, 0xFF0F0F0F);
        bell.setOnClickListener(v -> toast("Notifikasi memerlukan login (belum didukung)"));
        t.addView(bell, new LinearLayout.LayoutParams(dp(48), dp(48)));
        IconView s = new IconView(this, IconView.SEARCH, 0xFF0F0F0F);
        s.setOnClickListener(v -> openSearch(true));
        t.addView(s, new LinearLayout.LayoutParams(dp(48), dp(48)));
        if (U.isTv(this)) {
            IconView m = new IconView(this, IconView.MORE, 0xFF0F0F0F);
            m.setOnClickListener(v -> showSettings());
            t.addView(m, new LinearLayout.LayoutParams(dp(48), dp(48)));
        }

        LinearLayout box = vbox();
        box.setBackgroundColor(Color.WHITE);
        box.addView(headerBar(t, 0xFF0F0F0F, 0xFF707070, false));

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        catRow = new LinearLayout(this);
        catRow.setPadding(dp(10), dp(4), dp(10), dp(10));
        for (int i = 0; i < CAT_ID.length; i++) {
            final int idx = i;
            TextView c = U.tv(this, CAT_ID[i], 15, 0xFF0F0F0F, false);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(14), 0, dp(14), 0);
            c.setFocusable(true);
            c.setTag(Integer.valueOf(i));
            c.setOnClickListener(v -> selectCat(idx));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP, dp(34));
            lp.setMargins(dp(4), 0, dp(4), 0);
            catRow.addView(c, lp);
        }
        hs.addView(catRow);
        box.addView(hs);
        return box;
    }

    /** Navigasi bawah: tinggi tetap, ikon dan label sejajar di semua sel (tombol + tanpa label di tengah). */
    private View bottomNav() {
        LinearLayout wrap = vbox();
        wrap.setBackgroundColor(Color.WHITE);
        View line = new View(this);
        line.setBackgroundColor(0xFFE5E5E5);
        wrap.addView(line, new LinearLayout.LayoutParams(MATCH, 1));
        LinearLayout n = new LinearLayout(this);
        int[] ic = {IconView.HOME, IconView.SHORTS, IconView.PLUS, IconView.SUBS, IconView.YOU};
        String[] lb = {"Beranda", "Shorts", "", "Langganan", "Anda"};
        for (int i = 0; i < ic.length; i++) {
            final int idx = i;
            FrameLayout cell = new FrameLayout(this);
            cell.setFocusable(true);
            if (i == 2) {
                IconView pl = new IconView(this, IconView.PLUS, 0xFF0F0F0F);
                pl.setFocusable(false);
                pl.setBackground(U.rect(0xFFF2F2F2, 22, this));
                cell.addView(pl, new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER));
            } else {
                FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                ip.topMargin = dp(9);
                if (i == 4) {
                    TextView av = U.tv(this, "", 10, Color.WHITE, true);
                    av.setBackground(U.rect(0xFFC9CCF5, 13, this));
                    cell.addView(av, ip);
                } else {
                    IconView iv = new IconView(this, ic[i], 0xFF0F0F0F).big();
                    iv.setFocusable(false);
                    iv.setFilled(i == 0);
                    cell.addView(iv, ip);
                }
                TextView lt = U.tv(this, lb[i], 11, 0xFF0F0F0F, i == 0);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                lp.bottomMargin = dp(7);
                cell.addView(lt, lp);
            }
            cell.setOnClickListener(v -> {
                if (idx == 0) selectCat(0);
                else if (idx == 4) showSettings();
                else toast("Belum tersedia (perlu login)");
            });
            n.addView(cell, new LinearLayout.LayoutParams(0, dp(58), 1f));
        }
        wrap.addView(n);
        return wrap;
    }

    private void showHistory(String filter) {
        View sv = (View) historyBox.getParent();
        if (mode != Prefs.MODERN) return;
        historyBox.removeAllViews();
        final String f = filter == null ? "" : filter.trim().toLowerCase(Locale.US);
        int count = 0;
        for (final String q : p.history()) {
            if (f.length() > 0 && !q.toLowerCase(Locale.US).contains(f)) continue;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setFocusable(true);
            row.setPadding(dp(12), 0, dp(4), 0);
            IconView ck = new IconView(this, IconView.CLOCK, 0xFF0F0F0F);
            ck.setFocusable(false);
            row.addView(ck, new LinearLayout.LayoutParams(dp(48), dp(52)));
            TextView t = U.tv(this, q, 16, 0xFF0F0F0F, false);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setPadding(dp(8), 0, dp(4), 0);
            row.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1f));
            IconView ar = new IconView(this, IconView.ARROWUL, 0xFF0F0F0F);
            ar.setOnClickListener(v -> { searchBox.setText(q); searchBox.setSelection(q.length()); });
            row.addView(ar, new LinearLayout.LayoutParams(dp(48), dp(52)));
            row.setOnClickListener(v -> { searchBox.setText(q); doSearch(q); });
            historyBox.addView(row, new LinearLayout.LayoutParams(MATCH, dp(52)));
            count++;
        }
        sv.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    }

    private void hideHistory() {
        if (historyBox != null && historyBox.getParent() != null) ((View) historyBox.getParent()).setVisibility(View.GONE);
    }

    // ---------- 2010 mobile (Android 2.x) ----------

    private View header2010() {
        float s = U.s2010(this);
        LinearLayout t = U.titleBar2010(this,
                v -> toast("Upload belum tersedia"),
                v -> openSearch(true));
        View top = headerBar(t, Color.WHITE, 0xFF9A9A9A, true);
        top.setBackground(U.header2010Bg(this));
        LinearLayout box = vbox();
        box.setBackgroundColor(Color.BLACK);
        box.setPadding(dp(2), dp(3), dp(2), 0);
        box.addView(top);
        return box;
    }

    /** Judul daftar ("Most viewed") yang bisa diketuk untuk ganti kategori, plus tautan Settings. */
    private View headingRow2010() {
        float s = U.s2010(this);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8 * s), dp(10 * s), dp(8 * s), dp(6 * s));
        heading = U.tv(this, CAT_2010[catIndex], 20 * s, Color.WHITE, true);
        heading.setFocusable(true);
        heading.setSingleLine(true);
        heading.setEllipsize(TextUtils.TruncateAt.END);
        heading.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setItems(CAT_2010, (d, w) -> selectCat(w)).show());
        row.addView(heading, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView st = U.tv(this, "Settings", 13 * s, 0xFF9A9A9A, false);
        st.setFocusable(true);
        st.setPadding(dp(8), dp(4), dp(4), dp(4));
        st.setOnClickListener(v -> showSettings());
        row.addView(st);
        return row;
    }

    // ---------- 2008 desktop ----------

    private TextView rlink(String s, float sp, boolean bold) {
        TextView t = U.tv(this, s, sp, 0xFF0033CC, bold);
        t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        t.setFocusable(true);
        t.setPadding(dp(4), dp(3), dp(4), dp(3));
        return t;
    }

    private View headerRetro() {
        RetroUi.Header hd = RetroUi.header(this, 0, i -> {
            if (i == 0) goHome();
            else if (i == 1) goList(0);
            else toast("Belum tersedia di mode nostalgia");
        }, q -> doSearch(q), () -> showSettings());
        searchBox = hd.box;
        return hd.view;
    }

    private View retroSubnav() {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(true);
        hs.setScrollbarFadingEnabled(false);
        catRow = new LinearLayout(this);
        catRow.setGravity(Gravity.CENTER_VERTICAL);
        catRow.setPadding(0, dp(4), 0, dp(4));
        String[] names = {"Featured", "Music", "Gaming", "News", "Sports", "Entertainment"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView c = U.tv(this, names[i], 12, 0xFF0033CC, false);
            c.setPadding(dp(8), dp(4), dp(8), dp(4));
            c.setFocusable(true);
            c.setTag(Integer.valueOf(i));
            c.setOnClickListener(v -> goList(idx));
            catRow.addView(c);
            if (i < names.length - 1) catRow.addView(U.tv(this, "|", 12, 0xFFAAAAAA, false));
        }
        hs.addView(catRow);
        return hs;
    }

    private View buildSide() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = vbox();
        l.setPadding(dp(8), dp(8), dp(12), dp(8));
        sv.addView(l);

        LinearLayout cust = vbox();
        cust.setGravity(Gravity.CENTER_HORIZONTAL);
        cust.setBackground(U.stroke(0xFFF4F4F4, 0xFFBBBBBB, 0, this));
        cust.setPadding(dp(10), dp(8), dp(10), dp(8));
        TextView c1 = U.tv(this, "Want to customize this homepage?", 11, Color.BLACK, true);
        c1.setGravity(Gravity.CENTER);
        cust.addView(c1);
        TextView c2 = U.tv(this, "", 11, 0xFF0033CC, false);
        c2.setGravity(Gravity.CENTER);
        c2.setText(Html.fromHtml("<u>Sign In</u> or <u>Sign Up</u> now!"));
        c2.setFocusable(true);
        c2.setOnClickListener(v -> toast("Memerlukan login (belum didukung)"));
        cust.addView(c2);
        l.addView(cust, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout wn = vbox();
        wn.setBackground(U.stroke(0xFFFFF7D6, 0xFFE8D9A8, 0, this));
        wn.setPadding(dp(10), dp(8), dp(10), dp(10));
        wn.addView(U.tv(this, "What's New", 15, 0xFFCC6600, true));
        String[][] news = {{"Pengaturan", "Pilih tampilan, kualitas gambar, dan sumber data di Settings."},
                {"Tanpa API key", "Mode seperti NewPipe tersedia (eksperimental)."}};
        for (final String[] n : news) {
            TextView h = rlink(n[0], 12, true);
            h.setOnClickListener(v -> showSettings());
            wn.addView(h);
            TextView t = U.tv(this, n[1], 11, 0xFF333333, false);
            t.setPadding(dp(4), 0, 0, dp(6));
            wn.addView(t);
        }
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(MATCH, WRAP);
        wl.setMargins(0, dp(12), 0, 0);
        l.addView(wn, wl);
        return sv;
    }

    private void styleChips() {
        if (heading != null) {
            heading.setText(query == null ? CAT_2010[catIndex] : "Results for: \"" + query + "\"");
        }
        if (catRow == null) return;
        for (int i = 0; i < catRow.getChildCount(); i++) {
            View child = catRow.getChildAt(i);
            if (!(child.getTag() instanceof Integer)) continue;
            TextView t = (TextView) child;
            boolean sel = ((Integer) child.getTag()) == catIndex && query == null;
            if (mode == Prefs.RETRO2008) {
                t.setTextColor(sel ? Color.BLACK : 0xFF0033CC);
                t.setTypeface(U.font(sel));
            } else {
                t.setBackground(U.rect(sel ? 0xFF0F0F0F : 0xFFF2F2F2, 8, this));
                t.setTextColor(sel ? Color.WHITE : 0xFF0F0F0F);
            }
        }
    }

    // ================= Aksi =================

    private void selectCat(int idx) {
        catIndex = idx;
        query = null;
        if (searchBox != null) searchBox.setText("");
        styleChips();
        load();
    }

    /** Beranda 2008: kembali ke dashboard. */
    void goHome() {
        retroList = false;
        selectCat(0);
    }

    /** Beranda 2008: tampilan daftar (semua video) untuk satu kategori. */
    void goList(int cat) {
        retroList = true;
        selectCat(cat);
    }

    void openVideo(Video v) { PlayerActivity.open(this, v); }

    private String hl() { return mode == Prefs.MODERN ? "id" : "en"; }

    private String srcKey() { return (Source.useKey(p) ? "k" : "n") + p.region() + hl(); }

    /** Video teratas satu kategori, untuk kotak "Most Popular" beranda 2008. */
    void fetchTop(final int cat, final Http.Callback<Video> cb) {
        String k = srcKey();
        if (!k.equals(topKey)) {
            for (int i = 0; i < topCache.length; i++) topCache[i] = null;
            topKey = k;
        }
        if (topCache[cat] != null) {
            cb.onResult(topCache[cat], null);
            return;
        }
        Http.<Video>async(() -> {
            Api.Page pg = Source.popular(p, hl(), cat, "");
            return pg.items.isEmpty() ? null : pg.items.get(0);
        }, (r, e) -> {
            if (r != null) topCache[cat] = r;
            cb.onResult(r, e);
        });
    }

    private void openSearch(boolean open) {
        if (titleGroup == null || searchGroup == null) return;
        titleGroup.setVisibility(open ? View.GONE : View.VISIBLE);
        searchGroup.setVisibility(open ? View.VISIBLE : View.GONE);
        if (open) {
            searchBox.requestFocus();
            InputMethodManager m = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (m != null) m.showSoftInput(searchBox, InputMethodManager.SHOW_IMPLICIT);
            showHistory(searchBox.getText().toString());
        } else {
            hideKb();
            hideHistory();
        }
    }

    private void hideKb() {
        InputMethodManager m = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        View f = getCurrentFocus();
        if (m != null && f != null) m.hideSoftInputFromWindow(f.getWindowToken(), 0);
    }

    private void doSearch(String q) {
        q = q.trim();
        if (q.length() == 0) return;
        query = q;
        p.addHistory(q);
        hideKb();
        hideHistory();
        styleChips();
        load();
    }

    private void showMsg(String s) {
        bar.setVisibility(View.GONE);
        msg.setText(s);
        msg.setVisibility(View.VISIBLE);
    }

    private Api.Page fetch(String q, int cat, String token) throws Exception {
        return q == null ? Source.popular(p, hl(), cat, token) : Source.search(p, hl(), q, token);
    }

    private void load() {
        if (!Source.ready(p)) {
            showMsg("Masukkan API key di Pengaturan, atau aktifkan mode tanpa API key.");
            return;
        }
        final String q = query;
        final int cat = catIndex;
        final String ck = srcKey() + "|" + q + "|" + cat;
        if (ck.equals(cacheKey) && cacheList != null) {
            videos = cacheList;
            nextToken = cacheToken;
            show();
            return;
        }
        final int id = ++loadId;
        loadingMore = false;
        bar.setVisibility(View.VISIBLE);
        msg.setVisibility(View.GONE);
        grid.setAdapter(null);
        Http.<Api.Page>async(() -> fetch(q, cat, ""), (r, e) -> {
            if (id != loadId) return;
            bar.setVisibility(View.GONE);
            if (e != null) {
                showMsg("Gagal memuat.\n" + e.getMessage());
                return;
            }
            videos = new ArrayList<Video>(r.items);
            nextToken = r.next;
            cacheKey = ck;
            cacheList = videos;
            cacheToken = nextToken;
            show();
        });
    }

    /** Memuat halaman berikutnya saat daftar digulir mendekati akhir. */
    private void loadMore() {
        if (loadingMore || nextToken.length() == 0 || adapter == null) return;
        loadingMore = true;
        final String tk = nextToken;
        final String q = query;
        final int cat = catIndex;
        final int id = loadId;
        Http.<Api.Page>async(() -> fetch(q, cat, tk), (r, e) -> {
            loadingMore = false;
            if (id != loadId || e != null || r == null) return;
            Set<String> have = new HashSet<String>();
            for (Video v : videos) have.add(v.id);
            List<Video> added = new ArrayList<Video>();
            for (Video v : r.items) if (have.add(v.id)) added.add(v);
            videos.addAll(added);
            nextToken = r.next;
            cacheToken = nextToken;
            Avatars.apply(added);
            adapter.notifyDataSetChanged();
            if (kind == VideoAdapter.CARD && Source.useKey(p)) {
                Avatars.fill(p.apiKey(), added, () -> adapter.notifyDataSetChanged());
            }
        });
    }

    private void show() {
        bar.setVisibility(View.GONE);
        Avatars.apply(videos);
        adapter = new VideoAdapter(this, videos, kind, itemW, padH, query == null ? CAT_EN[catIndex] : "Search results");
        grid.setAdapter(adapter);
        if (kind == VideoAdapter.CARD && Source.useKey(p)) {
            Avatars.fill(p.apiKey(), videos, () -> adapter.notifyDataSetChanged());
        }
        if (videos.isEmpty()) showMsg("Tidak ada video ditemukan.");
        else msg.setVisibility(View.GONE);
        if (mode == Prefs.RETRO2008) updateRetro();
        styleChips();
    }

    private void updateRetro() {
        boolean homeState = query == null && catIndex == 0 && !retroList;
        listHead.setVisibility(homeState ? View.GONE : View.VISIBLE);
        dash.setVisibility(homeState ? View.VISIBLE : View.GONE);
        content.setVisibility(homeState ? View.GONE : View.VISIBLE);
        panelTitle.setText(query != null ? "Search Results" : (catIndex == 0 ? "Most Popular" : CAT_EN[catIndex] + " Videos"));
        if (homeState) home.fill(videos);
    }

    private void showSettings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = vbox();
        l.setPadding(dp(20), dp(12), dp(20), dp(8));
        sv.addView(l);

        l.addView(U.tv(this, "API key (YouTube Data API v3)", 14, 0xFF000000, true));
        final EditText key = new EditText(this);
        key.setSingleLine(true);
        key.setHint("AIza...");
        key.setText(p.apiKey());
        l.addView(key);
        l.addView(U.tv(this, "Buat di console.cloud.google.com: aktifkan YouTube Data API v3, lalu Credentials > Create API key.",
                12, 0xFF666666, false));

        TextView rl = U.tv(this, "Kode negara (contoh: ID, US, JP)", 14, 0xFF000000, true);
        rl.setPadding(0, dp(14), 0, 0);
        l.addView(rl);
        final EditText reg = new EditText(this);
        reg.setSingleLine(true);
        reg.setText(p.region());
        l.addView(reg);

        TextView ml = U.tv(this, "Tampilan", 14, 0xFF000000, true);
        ml.setPadding(0, dp(14), 0, 0);
        l.addView(ml);
        final RadioGroup rg = new RadioGroup(this);
        String[] names = {"Modern (mirip YouTube sekarang)", "Nostalgia 2008 desktop (tablet & Android TV)", "Nostalgia 2010 mobile (abu-abu hitam)"};
        for (int m = 0; m < 3; m++) {
            if (m == Prefs.RETRO2008 && !U.retroAllowed(this)) continue;
            RadioButton rb = new RadioButton(this);
            rb.setId(1000 + m);
            rb.setText(names[m]);
            rg.addView(rb);
            if (m == mode) rg.check(1000 + m);
        }
        l.addView(rg);

        TextView sl = U.tv(this, "Sumber data", 14, 0xFF000000, true);
        sl.setPadding(0, dp(14), 0, 0);
        l.addView(sl);
        final RadioGroup src = new RadioGroup(this);
        String[] sn = {"API key resmi (stabil, kuota harian)", "Tanpa API key, seperti NewPipe (eksperimental)"};
        for (int i = 0; i < 2; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(2000 + i);
            rb.setText(sn[i]);
            src.addView(rb);
        }
        src.check(p.noKey() ? 2001 : 2000);
        l.addView(src);

        TextView ql = U.tv(this, "Kualitas gambar (thumbnail)", 14, 0xFF000000, true);
        ql.setPadding(0, dp(14), 0, 0);
        l.addView(ql);
        final RadioGroup qg = new RadioGroup(this);
        String[] qn = {"Hemat data (120x90)", "Sedang (320x180)", "Tinggi (480x360)", "HD (hingga 1280x720)"};
        for (int i = 0; i < 4; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(3000 + i);
            rb.setText(qn[i]);
            qg.addView(rb);
        }
        qg.check(3000 + p.imgQuality());
        l.addView(qg);

        TextView vl = U.tv(this, "Kualitas video (batasi bila tersendat)", 14, 0xFF000000, true);
        vl.setPadding(0, dp(14), 0, 0);
        l.addView(vl);
        final RadioGroup vq = new RadioGroup(this);
        String[] vn = {"Otomatis", "144p", "240p", "360p", "480p", "720p"};
        for (int i = 0; i < 6; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(4000 + i);
            rb.setText(vn[i]);
            vq.addView(rb);
        }
        vq.check(4000 + p.videoQuality());
        l.addView(vq);
        final CheckBox h264 = new CheckBox(this);
        h264.setText("Paksa H.264 (dekode perangkat keras, lebih lancar di HP lama)");
        h264.setChecked(p.h264());
        l.addView(h264);
        final CheckBox diag = new CheckBox(this);
        diag.setText("Tampilkan info diagnosa pemutar (untuk melaporkan masalah)");
        diag.setChecked(p.diag());
        l.addView(diag);

        final CheckBox emb = new CheckBox(this);
        emb.setText("Pemutar embed (ringan, disarankan). Matikan untuk memakai halaman web YouTube.");
        emb.setChecked(p.embedFirst());
        l.addView(emb);

        final TextView clr = U.tv(this, "Hapus riwayat pencarian", 13, 0xFF065FD4, false);
        clr.setPadding(0, dp(12), 0, 0);
        clr.setOnClickListener(v -> { p.clearHistory(); toast("Riwayat dihapus"); });
        l.addView(clr);

        new AlertDialog.Builder(this)
                .setTitle("Pengaturan")
                .setView(sv)
                .setPositiveButton("Simpan", (d, w) -> {
                    p.setApiKey(key.getText().toString());
                    String r = reg.getText().toString().trim().toUpperCase(Locale.US);
                    p.setRegion(r.length() == 2 ? r : "ID");
                    p.setEmbedFirst(emb.isChecked());
                    int vqi = vq.getCheckedRadioButtonId() - 4000;
                    if (vqi < 0 || vqi > 5) vqi = p.videoQuality();
                    p.setVideoQuality(vqi);
                    p.setH264(h264.isChecked());
                    p.setDiag(diag.isChecked());
                    int cid = rg.getCheckedRadioButtonId();
                    int nm = cid >= 1000 ? cid - 1000 : mode;
                    boolean changed = nm != mode;
                    p.setMode(nm);
                    boolean nk = src.getCheckedRadioButtonId() == 2001;
                    int qi = qg.getCheckedRadioButtonId() - 3000;
                    if (qi < 0 || qi > 3) qi = p.imgQuality();
                    if (qi != p.imgQuality()) changed = true;
                    p.setNoKey(nk);
                    p.setImgQuality(qi);
                    cacheKey = null;
                    for (int i = 0; i < topCache.length; i++) topCache[i] = null;
                    if (changed) recreate();
                    else load();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    @Override public boolean onKeyUp(int keyCode, KeyEvent e) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showSettings();
            return true;
        }
        return super.onKeyUp(keyCode, e);
    }

    @Override public void onBackPressed() {
        if (mode == Prefs.RETRO2008 && (retroList || query != null || catIndex != 0)) {
            if (searchBox != null) searchBox.setText("");
            query = null;
            retroList = false;
            catIndex = 0;
            styleChips();
            load();
            return;
        }
        if (query != null) {
            query = null;
            if (searchBox != null) searchBox.setText("");
            if (searchGroup != null && searchGroup.getVisibility() == View.VISIBLE) openSearch(false);
            styleChips();
            load();
            return;
        }
        if (searchGroup != null && searchGroup.getVisibility() == View.VISIBLE) {
            openSearch(false);
            return;
        }
        super.onBackPressed();
    }
}
