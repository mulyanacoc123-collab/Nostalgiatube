package com.nostalgiatube;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Kepala situs YouTube 2008, dipakai beranda dan halaman tonton. */
final class RetroUi {
    private RetroUi() {}

    interface Search { void go(String q); }

    static final class Header {
        LinearLayout view;
        EditText box;
    }

    private static TextView link(Context c, String s, float sp, boolean bold) {
        TextView t = U.tv(c, s, sp, 0xFF0033CC, bold);
        t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        t.setFocusable(true);
        t.setPadding(U.dp(c, 4), U.dp(c, 2), U.dp(c, 4), U.dp(c, 2));
        return t;
    }

    /** sel = tab terpilih (1 = Videos). Susunan mengikuti situs 2008: logo di kiri, tautan + tab di kanan, bar abu-abu berisi pencarian. */
    static Header header(final Context c, int sel, U.Idx tabs, final Search search, final Runnable settings) {
        final Header out = new Header();
        LinearLayout h = new LinearLayout(c);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setBackgroundColor(Color.WHITE);
        h.setPadding(U.dp(c, 12), U.dp(c, 6), U.dp(c, 12), 0);

        LinearLayout top = new LinearLayout(c);
        LinearLayout logo = new LinearLayout(c);
        logo.setOrientation(LinearLayout.VERTICAL);
        logo.setGravity(Gravity.CENTER_VERTICAL);
        logo.addView(U.logoText(c, Color.BLACK, 32));
        logo.addView(U.tv(c, "Broadcast Yourself\u2122", 11, 0xFF666666, false));
        top.addView(logo, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout right = new LinearLayout(c);
        right.setOrientation(LinearLayout.VERTICAL);
        LinearLayout links = new LinearLayout(c);
        links.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        String[] ln = {"Settings", "Sign Up", "Log In", "Viewing History", "Help"};
        for (int i = 0; i < ln.length; i++) {
            final int idx = i;
            TextView l = link(c, ln[i], 11, false);
            l.setOnClickListener(v -> {
                if (idx == 0) settings.run();
                else Toast.makeText(c, "Belum tersedia di mode nostalgia", Toast.LENGTH_SHORT).show();
            });
            links.addView(l);
            if (i < ln.length - 1) links.addView(U.tv(c, "|", 11, 0xFF888888, false));
        }
        right.addView(links, new LinearLayout.LayoutParams(-1, -2));
        View fill = new View(c);
        right.addView(fill, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout tabRow = U.retroTabs(c, new String[]{"Home", "Videos", "Channels", "Community"}, sel, tabs);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.setMargins(U.dp(c, 14), 0, 0, 0);
        right.addView(tabRow, tl);
        top.addView(right, new LinearLayout.LayoutParams(0, -1, 1f));
        h.addView(top, new LinearLayout.LayoutParams(-1, -2));

        // bar abu-abu: pencarian di kiri, tombol Upload kuning di kanan
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(U.stroke(0xFFE6E6E6, 0xFFC4C4C4, 0, c));
        bar.setPadding(U.dp(c, 8), U.dp(c, 5), U.dp(c, 8), U.dp(c, 5));
        EditText box = new EditText(c);
        box.setSingleLine(true);
        box.setTypeface(U.font(false));
        box.setTextSize(13);
        box.setTextColor(Color.BLACK);
        box.setBackground(U.stroke(Color.WHITE, 0xFF8E8E8E, 0, c));
        box.setPadding(U.dp(c, 6), 0, U.dp(c, 6), 0);
        box.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        box.setOnEditorActionListener((v, a, e) -> { search.go(v.getText().toString()); return true; });
        out.box = box;
        bar.addView(box, new LinearLayout.LayoutParams(U.dp(c, 220), U.dp(c, 28)));
        TextView scope = U.tv(c, "Videos", 12, Color.BLACK, false);
        scope.setGravity(Gravity.CENTER_VERTICAL);
        scope.setPadding(U.dp(c, 8), 0, U.dp(c, 8), 0);
        scope.setBackground(U.stroke(Color.WHITE, 0xFF8E8E8E, 0, c));
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(U.dp(c, 70), U.dp(c, 28));
        sl.setMargins(U.dp(c, 5), 0, U.dp(c, 5), 0);
        bar.addView(scope, sl);
        TextView go = U.tv(c, "Search", 12, Color.BLACK, false);
        go.setGravity(Gravity.CENTER);
        go.setFocusable(true);
        go.setBackground(new Gloss(0xFFF6F6F6, 0xFFE2E2E2, 0xFFD8D8D8, 0xFFC4C4C4, 0xFF7A7A7A, Gloss.all(U.dp(c, 3))));
        go.setOnClickListener(v -> search.go(box.getText().toString()));
        bar.addView(go, new LinearLayout.LayoutParams(U.dp(c, 62), U.dp(c, 28)));
        LinearLayout extra = new LinearLayout(c);
        extra.setOrientation(LinearLayout.VERTICAL);
        extra.setPadding(U.dp(c, 8), 0, 0, 0);
        TextView s1 = link(c, "settings", 10, false);
        s1.setOnClickListener(v -> settings.run());
        TextView s2 = link(c, "advanced search", 10, false);
        s2.setOnClickListener(v -> Toast.makeText(c, "Belum tersedia", Toast.LENGTH_SHORT).show());
        extra.addView(s1);
        extra.addView(s2);
        bar.addView(extra);
        View sp = new View(c);
        bar.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView up = U.tv(c, "Upload", 12, Color.BLACK, true);
        up.setGravity(Gravity.CENTER);
        up.setFocusable(true);
        up.setBackground(new Gloss(0xFFFCE48A, 0xFFF6C940, 0xFFF1B92A, 0xFFE9A90E, 0xFFC99A00, Gloss.all(U.dp(c, 3))));
        up.setOnClickListener(v -> Toast.makeText(c, "Upload belum tersedia", Toast.LENGTH_SHORT).show());
        bar.addView(up, new LinearLayout.LayoutParams(U.dp(c, 74), U.dp(c, 28)));
        h.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        out.view = h;
        return out;
    }
}
