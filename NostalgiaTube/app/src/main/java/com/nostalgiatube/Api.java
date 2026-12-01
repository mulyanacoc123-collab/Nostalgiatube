package com.nostalgiatube;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** YouTube Data API v3 resmi (memakai API key). */
final class Api {
    private Api() {}

    private static final String BASE = "https://www.googleapis.com/youtube/v3/";
    private static final String PARTS = "snippet,contentDetails,statistics,status";

    static final class Channel {
        String id = "", title = "", handle = "", avatar = "", banner = "", desc = "", uploads = "";
        long subs = -1, published, videos;
    }

    static final class Comment {
        String author = "", text = "", avatar = "";
        long published;
    }

    /** Satu halaman hasil + token halaman berikutnya (kosong bila habis). */
    static final class Page {
        final List<Video> items = new ArrayList<Video>();
        String next = "";
    }

    private static String tok(String t) { return t == null || t.length() == 0 ? "" : "&pageToken=" + t; }

    /** Video terpopuler (kuota: 1 per halaman). */
    static Page popularPage(String key, String region, String categoryId, String token) throws Exception {
        String u = BASE + "videos?part=" + PARTS + "&chart=mostPopular&maxResults=50&regionCode=" + region
                + (categoryId != null ? "&videoCategoryId=" + categoryId : "") + tok(token) + "&key=" + key;
        JSONObject o = new JSONObject(Http.get(u));
        Page p = new Page();
        p.items.addAll(parse(o));
        p.next = o.optString("nextPageToken", "");
        return p;
    }

    /** Pencarian (kuota: 100 + 1 per halaman). */
    static Page searchPage(String key, String q, String region, String token) throws Exception {
        String u = BASE + "search?part=snippet&type=video&maxResults=25&regionCode=" + region
                + "&q=" + URLEncoder.encode(q, "UTF-8") + tok(token) + "&key=" + key;
        JSONObject o = new JSONObject(Http.get(u));
        Page p = new Page();
        p.next = o.optString("nextPageToken", "");
        JSONArray items = o.optJSONArray("items");
        StringBuilder ids = new StringBuilder();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject id = items.getJSONObject(i).optJSONObject("id");
                if (id == null) continue;
                String vid = id.optString("videoId", "");
                if (vid.length() == 0) continue;
                if (ids.length() > 0) ids.append(',');
                ids.append(vid);
            }
        }
        if (ids.length() == 0) return p;
        p.items.addAll(parse(new JSONObject(Http.get(BASE + "videos?part=" + PARTS + "&id=" + ids + "&key=" + key))));
        return p;
    }

    /** Daftar unggahan kanal lewat playlist "uploads" (kuota: 1 + 1 per halaman). */
    static Page uploadsPage(String key, String playlistId, String token) throws Exception {
        String u = BASE + "playlistItems?part=contentDetails&maxResults=50&playlistId=" + playlistId + tok(token) + "&key=" + key;
        JSONObject o = new JSONObject(Http.get(u));
        Page p = new Page();
        p.next = o.optString("nextPageToken", "");
        JSONArray items = o.optJSONArray("items");
        StringBuilder ids = new StringBuilder();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject cd = items.getJSONObject(i).optJSONObject("contentDetails");
                if (cd == null) continue;
                String vid = cd.optString("videoId", "");
                if (vid.length() == 0) continue;
                if (ids.length() > 0) ids.append(',');
                ids.append(vid);
            }
        }
        if (ids.length() == 0) return p;
        p.items.addAll(parse(new JSONObject(Http.get(BASE + "videos?part=" + PARTS + "&id=" + ids + "&key=" + key))));
        return p;
    }

    /** Avatar, handle, dan jumlah pelanggan (kuota: 1 untuk sampai 50 kanal). */
    static Map<String, Channel> channels(String key, Collection<String> ids) throws Exception {
        Map<String, Channel> out = new HashMap<String, Channel>();
        if (ids.isEmpty()) return out;
        StringBuilder sb = new StringBuilder();
        for (String i : ids) {
            if (sb.length() > 0) sb.append(',');
            sb.append(i);
        }
        String u = BASE + "channels?part=snippet,statistics&maxResults=50&id=" + sb + "&key=" + key;
        JSONArray a = new JSONObject(Http.get(u)).optJSONArray("items");
        if (a == null) return out;
        for (int i = 0; i < a.length(); i++) {
            Channel c = channelFrom(a.getJSONObject(i));
            if (c.id.length() > 0) out.put(c.id, c);
        }
        return out;
    }

    /** Info kanal lengkap untuk halaman kanal: banner, deskripsi, playlist unggahan (kuota: 1). */
    static Channel channelFull(String key, String id) throws Exception {
        String u = BASE + "channels?part=snippet,statistics,brandingSettings,contentDetails&id=" + id + "&key=" + key;
        JSONArray a = new JSONObject(Http.get(u)).optJSONArray("items");
        if (a == null || a.length() == 0) return new Channel();
        return channelFrom(a.getJSONObject(0));
    }

    private static Channel channelFrom(JSONObject it) {
        Channel c = new Channel();
        c.id = it.optString("id", "");
        JSONObject sn = it.optJSONObject("snippet");
        if (sn != null) {
            c.title = sn.optString("title", "");
            c.desc = sn.optString("description", "");
            c.handle = sn.optString("customUrl", "");
            if (c.handle.length() > 0 && !c.handle.startsWith("@")) c.handle = "@" + c.handle;
            c.avatar = pick(sn.optJSONObject("thumbnails"), "default", "medium", "high");
            c.published = Fmt.parseDate(sn.optString("publishedAt", ""));
        }
        JSONObject st = it.optJSONObject("statistics");
        if (st != null) {
            c.videos = st.optLong("videoCount", 0);
            if (!st.optBoolean("hiddenSubscriberCount", false)) c.subs = st.optLong("subscriberCount", -1);
        }
        JSONObject br = it.optJSONObject("brandingSettings");
        JSONObject im = br == null ? null : br.optJSONObject("image");
        if (im != null && im.optString("bannerExternalUrl", "").length() > 0) c.banner = im.optString("bannerExternalUrl") + "=w1060";
        JSONObject cd = it.optJSONObject("contentDetails");
        JSONObject rp = cd == null ? null : cd.optJSONObject("relatedPlaylists");
        if (rp != null) c.uploads = rp.optString("uploads", "");
        return c;
    }

    /** Komentar teratas (kuota: 1). Gagal bila komentar dimatikan. */
    static List<Comment> comments(String key, String videoId, int max) throws Exception {
        String u = BASE + "commentThreads?part=snippet&order=relevance&textFormat=plainText&maxResults=" + max
                + "&videoId=" + videoId + "&key=" + key;
        List<Comment> out = new ArrayList<Comment>();
        JSONArray a = new JSONObject(Http.get(u)).optJSONArray("items");
        if (a == null) return out;
        for (int i = 0; i < a.length(); i++) {
            JSONObject sn = a.getJSONObject(i).optJSONObject("snippet");
            if (sn == null) continue;
            JSONObject top = sn.optJSONObject("topLevelComment");
            JSONObject cs = top == null ? null : top.optJSONObject("snippet");
            if (cs == null) continue;
            Comment c = new Comment();
            c.author = cs.optString("authorDisplayName", "");
            c.text = cs.optString("textDisplay", "");
            c.avatar = cs.optString("authorProfileImageUrl", "");
            c.published = Fmt.parseDate(cs.optString("publishedAt", ""));
            out.add(c);
        }
        return out;
    }

    private static List<Video> parse(JSONObject o) throws JSONException {
        List<Video> out = new ArrayList<Video>();
        JSONArray a = o.optJSONArray("items");
        if (a == null) return out;
        for (int i = 0; i < a.length(); i++) {
            JSONObject it = a.getJSONObject(i);
            JSONObject sn = it.optJSONObject("snippet");
            if (sn == null) continue;
            Video v = new Video();
            v.id = it.optString("id", "");
            v.title = sn.optString("title", "");
            v.channel = sn.optString("channelTitle", "");
            v.channelId = sn.optString("channelId", "");
            v.category = sn.optString("categoryId", "");
            JSONArray tg = sn.optJSONArray("tags");
            if (tg != null) {
                StringBuilder tb = new StringBuilder();
                for (int k = 0; k < tg.length() && tb.length() < 200; k++) {
                    if (tb.length() > 0) tb.append(' ');
                    tb.append(tg.optString(k, ""));
                }
                v.tags = tb.toString();
            }
            v.desc = sn.optString("description", "");
            v.published = Fmt.parseDate(sn.optString("publishedAt", ""));
            v.thumb = pick(sn.optJSONObject("thumbnails"), "medium", "high", "default");
            JSONObject cd = it.optJSONObject("contentDetails");
            if (cd != null) v.duration = Fmt.duration(cd.optString("duration", ""));
            JSONObject st = it.optJSONObject("statistics");
            if (st != null) {
                v.views = st.optLong("viewCount", 0);
                v.likes = st.optLong("likeCount", 0);
                v.comments = st.optLong("commentCount", 0);
            }
            JSONObject ss = it.optJSONObject("status");
            if (ss != null) v.embeddable = ss.optBoolean("embeddable", true);
            if (v.id.length() > 0) out.add(v);
        }
        return out;
    }

    private static String pick(JSONObject th, String... order) {
        if (th == null) return "";
        for (String k : order) {
            JSONObject t = th.optJSONObject(k);
            if (t != null && t.optString("url", "").length() > 0) return t.optString("url");
        }
        return "";
    }
}
