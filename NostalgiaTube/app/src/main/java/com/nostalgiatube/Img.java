package com.nostalgiatube;

import android.content.Context;

/** Kualitas thumbnail: 0 hemat (120x90), 1 sedang (320x180), 2 tinggi (480x360), 3 HD (hingga 1280x720). */
final class Img {
    private Img() {}

    static int q = 1;
    private static final String[] NAMES = {"default", "mqdefault", "hqdefault", "maxresdefault"};

    static void init(Context c) { q = new Prefs(c).imgQuality(); }

    static String thumb(Video v) {
        if (v.id.length() == 0) return v.thumb;
        return "https://i.ytimg.com/vi/" + v.id + "/" + NAMES[Math.max(0, Math.min(3, q))] + ".jpg";
    }

    static String fallback(Video v) {
        return (q == 3 && v.id.length() > 0) ? "https://i.ytimg.com/vi/" + v.id + "/hqdefault.jpg" : null;
    }
}
