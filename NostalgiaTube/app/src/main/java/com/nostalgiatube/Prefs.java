package com.nostalgiatube;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final int MODERN = 0, RETRO2008 = 1, MOBILE2010 = 2;
    private final SharedPreferences sp;

    Prefs(Context c) { sp = c.getSharedPreferences("nt", Context.MODE_PRIVATE); }

    String apiKey() { return sp.getString("key", ""); }
    void setApiKey(String k) { sp.edit().putString("key", k.trim()).apply(); }
    String region() { return sp.getString("region", "ID"); }
    void setRegion(String r) { sp.edit().putString("region", r).apply(); }
    int mode() { return sp.getInt("mode", -1); }
    void setMode(int m) { sp.edit().putInt("mode", m).apply(); }

    /** Mode yang benar-benar dipakai (mode 2008 hanya untuk tablet / Android TV). */
    static int effectiveMode(Context c) {
        int m = new Prefs(c).mode();
        if (m < 0) m = U.isTv(c) ? RETRO2008 : MODERN;
        if (m == RETRO2008 && !U.retroAllowed(c)) m = MODERN;
        return m;
    }

    boolean noKey() { return sp.getBoolean("nokey", false); }
    void setNoKey(boolean b) { sp.edit().putBoolean("nokey", b).apply(); }
    int imgQuality() { return sp.getInt("imgq", 1); }
    void setImgQuality(int q) { sp.edit().putInt("imgq", q).apply(); }

    int videoQuality() { return sp.getInt("vq2", 0); }
    void setVideoQuality(int q) { sp.edit().putInt("vq2", q).apply(); }
    boolean diag() { return sp.getBoolean("diag", false); }
    void setDiag(boolean b) { sp.edit().putBoolean("diag", b).apply(); }
    String crash() { return sp.getString("crash", ""); }
    void clearCrash() { sp.edit().remove("crash").apply(); }

    boolean h264() { return sp.getBoolean("h264", true); }
    void setH264(boolean b) { sp.edit().putBoolean("h264", b).apply(); }

    boolean embedFirst() { return sp.getBoolean("embed2", true); }
    void setEmbedFirst(boolean b) { sp.edit().putBoolean("embed2", b).apply(); }

    java.util.List<String> history() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        String raw = sp.getString("hist", "");
        if (raw.length() == 0) return out;
        for (String s : raw.split("\n")) if (s.length() > 0) out.add(s);
        return out;
    }

    void addHistory(String q) {
        java.util.List<String> h = history();
        h.remove(q);
        h.add(0, q);
        while (h.size() > 15) h.remove(h.size() - 1);
        StringBuilder sb = new StringBuilder();
        for (String s : h) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(s);
        }
        sp.edit().putString("hist", sb.toString()).apply();
    }

    void clearHistory() { sp.edit().remove("hist").apply(); }
}
