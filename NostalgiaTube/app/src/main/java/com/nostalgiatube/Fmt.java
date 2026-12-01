package com.nostalgiatube;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Fmt {
    private Fmt() {}

    private static final Pattern DUR = Pattern.compile("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?");

    static String duration(String iso) {
        if (iso == null) return "";
        Matcher x = DUR.matcher(iso);
        if (!x.matches()) return "";
        int h = x.group(1) != null ? Integer.parseInt(x.group(1)) : 0;
        int m = x.group(2) != null ? Integer.parseInt(x.group(2)) : 0;
        int s = x.group(3) != null ? Integer.parseInt(x.group(3)) : 0;
        if (h == 0 && m == 0 && s == 0) return "";
        return h > 0 ? String.format(Locale.US, "%d:%02d:%02d", h, m, s)
                     : String.format(Locale.US, "%d:%02d", m, s);
    }

    static String full(long n) { return String.format(Locale.US, "%,d", n); }

    private static String one(double d) {
        String s = String.format(Locale.US, "%.1f", d);
        if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
        return s.replace('.', ',');
    }

    static String compact(long n) {
        if (n >= 1000000000L) return one(n / 1e9) + " M";
        if (n >= 1000000L) return one(n / 1e6) + " jt";
        if (n >= 1000L) return one(n / 1e3) + " rb";
        return String.valueOf(n);
    }

    static String ago(long t, boolean en) {
        long d = (System.currentTimeMillis() - t) / 1000;
        if (d < 0) d = 0;
        long[] sec = {31536000L, 2592000L, 604800L, 86400L, 3600L, 60L};
        String[] enU = {"year", "month", "week", "day", "hour", "minute"};
        String[] idU = {"tahun", "bulan", "minggu", "hari", "jam", "menit"};
        for (int i = 0; i < sec.length; i++) {
            long n = d / sec[i];
            if (n >= 1) {
                return en ? n + " " + enU[i] + (n > 1 ? "s" : "") + " ago" : n + " " + idU[i] + " yang lalu";
            }
        }
        return en ? "just now" : "baru saja";
    }

    /** Format pendek seperti di halaman tonton YouTube sekarang: "2 h lalu". */
    static String agoShort(long t) {
        long d = (System.currentTimeMillis() - t) / 1000;
        if (d < 0) d = 0;
        long[] sec = {31536000L, 2592000L, 604800L, 86400L, 3600L, 60L};
        String[] u = {"th", "bln", "mgg", "h", "j", "mnt"};
        for (int i = 0; i < sec.length; i++) {
            long n = d / sec[i];
            if (n >= 1) return n + " " + u[i] + " lalu";
        }
        return "baru saja";
    }

    /** 2008: menit selalu dua digit, mis. 03:25. */
    static String dur2008(String d) {
        if (d == null || d.length() == 0) return "";
        int c = d.indexOf(':');
        if (c == 1 && d.indexOf(':', c + 1) < 0) return "0" + d;
        return d;
    }

    static String dateEn(long t) {
        return new SimpleDateFormat("MMMM d, yyyy", Locale.US).format(new java.util.Date(t));
    }

    static long parseDate(String iso) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            return f.parse(iso).getTime();
        } catch (Exception e) {
            return 0;
        }
    }

    static String category(String id) {
        switch (id == null ? "" : id) {
            case "1": return "Film & Animation";
            case "2": return "Autos & Vehicles";
            case "10": return "Music";
            case "15": return "Pets & Animals";
            case "17": return "Sports";
            case "19": return "Travel & Events";
            case "20": return "Gaming";
            case "22": return "People & Blogs";
            case "23": return "Comedy";
            case "24": return "Entertainment";
            case "25": return "News & Politics";
            case "26": return "Howto & Style";
            case "27": return "Education";
            case "28": return "Science & Technology";
            default: return "Entertainment";
        }
    }

    static String clock(double sec) {
        if (Double.isNaN(sec) || Double.isInfinite(sec) || sec < 0) sec = 0;
        long t = (long) sec;
        long h = t / 3600, m = (t % 3600) / 60, s = t % 60;
        return h > 0 ? String.format(Locale.US, "%d:%02d:%02d", h, m, s) : String.format(Locale.US, "%d:%02d", m, s);
    }

    /** Gaya 2008: 00:33 */
    static String clock2008(double sec) {
        if (Double.isNaN(sec) || Double.isInfinite(sec) || sec < 0) sec = 0;
        long t = (long) sec;
        long h = t / 3600, m = (t % 3600) / 60, s = t % 60;
        return h > 0 ? String.format(Locale.US, "%d:%02d:%02d", h, m, s) : String.format(Locale.US, "%02d:%02d", m, s);
    }

    /** Teks waktu unggah: dari sumber tanpa API key berupa teks jadi, selain itu dihitung dari tanggal. */
    static String when(Video v, boolean en) {
        return v.publishedText.length() > 0 ? v.publishedText : ago(v.published, en);
    }
}
