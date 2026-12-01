package com.nostalgiatube;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Mode "tanpa API key" seperti NewPipe: memakai endpoint internal situs YouTube (youtubei/v1).
 * Tidak resmi: format respons bisa berubah sewaktu-waktu, dan penguraiannya bersifat "sebisanya"
 * (mencari renderer video di mana pun di dalam JSON).
 */
final class InnerTube {
    private InnerTube() {}

    private static String version = "2.20250101.00.00";
    private static String apiKey = "";
    private static boolean inited;
    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    private static final String COOKIE = "CONSENT=YES+1; SOCS=CAI";

    /** Mengambil versi klien dan kunci web publik terbaru dari halaman depan (sekali per proses). */
    private static synchronized void init() {
        if (inited) return;
        inited = true;
        try {
            String h = Http.getWith("https://www.youtube.com/", new String[][]{{"Cookie", COOKIE}, {"User-Agent", UA}, {"Accept-Language", "en-US,en;q=0.9"}});
            Matcher m = Pattern.compile("\"INNERTUBE_CONTEXT_CLIENT_VERSION\":\"([0-9.]+)\"").matcher(h);
            if (m.find()) version = m.group(1);
            m = Pattern.compile("\"INNERTUBE_API_KEY\":\"([^\"]+)\"").matcher(h);
            if (m.find()) apiKey = m.group(1);
        } catch (Exception ignored) {
        }
    }

    private static JSONObject call(String endpoint, JSONObject body, String hl, String gl) throws Exception {
        init();
        JSONObject client = new JSONObject();
        client.put("clientName", "WEB");
        client.put("clientVersion", version);
        client.put("hl", hl);
        client.put("gl", gl);
        JSONObject ctx = new JSONObject();
        ctx.put("client", client);
        body.put("context", ctx);
        String url = "https://www.youtube.com/youtubei/v1/" + endpoint + "?prettyPrint=false"
                + (apiKey.length() > 0 ? "&key=" + apiKey : "");
        String[][] h = {{"Content-Type", "application/json"}, {"X-YouTube-Client-Name", "1"},
                {"X-YouTube-Client-Version", version}, {"Origin", "https://www.youtube.com"},
                {"Cookie", COOKIE}, {"User-Agent", UA}, {"Accept-Language", hl + ",en;q=0.8"}};
        return new JSONObject(Http.post(url, body.toString(), h));
    }

    // ---------- API ----------

    static Api.Page search(String q, String token, String hl, String gl) throws Exception {
        JSONObject b = new JSONObject();
        if (token != null && token.length() > 0) {
            b.put("continuation", token);
        } else {
            b.put("query", q);
            b.put("params", "EgIQAQ%3D%3D"); // hanya video
        }
        return page(call("search", b, hl, gl));
    }

    static List<Video> related(String videoId, String hl, String gl) throws Exception {
        JSONObject b = new JSONObject();
        b.put("videoId", videoId);
        JSONObject r = call("next", b, hl, gl);
        Object sec = findKey(r, "secondaryResults");
        Api.Page p = new Api.Page();
        collect(sec != null ? sec : r, p.items, new HashSet<String>(), new String[1]);
        return p.items;
    }

    static final class Chan {
        Api.Channel info = new Api.Channel();
        Api.Page page = new Api.Page();
    }

    /** Halaman kanal: tab Video + info kanal (sebisanya). */
    static Chan channel(String id, String token, String hl, String gl) throws Exception {
        JSONObject b = new JSONObject();
        if (token != null && token.length() > 0) {
            b.put("continuation", token);
        } else {
            b.put("browseId", id);
            b.put("params", "EgZ2aWRlb3PyBgQKAjoA"); // tab Video
        }
        JSONObject r = call("browse", b, hl, gl);
        Chan c = new Chan();
        c.page = page(r);
        c.info.id = id;
        Object meta = findKey(r, "channelMetadataRenderer");
        if (meta instanceof JSONObject) {
            JSONObject m = (JSONObject) meta;
            c.info.title = m.optString("title", "");
            c.info.desc = m.optString("description", "");
            JSONObject av = m.optJSONObject("avatar");
            if (av != null) c.info.avatar = firstThumb(av);
        }
        Object hdr = findKey(r, "c4TabbedHeaderRenderer");
        if (hdr instanceof JSONObject) {
            JSONObject h = (JSONObject) hdr;
            c.info.banner = lastThumb(h.optJSONObject("banner"));
            String subs = text(h.optJSONObject("subscriberCountText"));
            if (subs.length() > 0) c.info.handle = subs;
        }
        return c;
    }

    // ---------- penguraian ----------

    private static Api.Page page(JSONObject root) {
        Api.Page p = new Api.Page();
        String[] token = new String[1];
        collect(root, p.items, new HashSet<String>(), token);
        p.next = token[0] == null ? "" : token[0];
        return p;
    }

    private static Object findKey(Object n, String key) {
        if (n instanceof JSONObject) {
            JSONObject o = (JSONObject) n;
            if (o.has(key)) return o.opt(key);
            Iterator<String> it = o.keys();
            while (it.hasNext()) {
                Object r = findKey(o.opt(it.next()), key);
                if (r != null) return r;
            }
        } else if (n instanceof JSONArray) {
            JSONArray a = (JSONArray) n;
            for (int i = 0; i < a.length(); i++) {
                Object r = findKey(a.opt(i), key);
                if (r != null) return r;
            }
        }
        return null;
    }

    /** Menelusuri JSON mencari renderer video dan token lanjutan. */
    private static void collect(Object n, List<Video> out, Set<String> seen, String[] token) {
        if (n instanceof JSONObject) {
            JSONObject o = (JSONObject) n;
            JSONObject r = null;
            String[] names = {"videoRenderer", "compactVideoRenderer", "gridVideoRenderer", "videoWithContextRenderer", "playlistVideoRenderer"};
            for (String nm : names) {
                r = o.optJSONObject(nm);
                if (r != null) break;
            }
            if (r != null) {
                Video v = renderer(r);
                if (v != null && seen.add(v.id)) out.add(v);
                return;
            }
            JSONObject l = o.optJSONObject("lockupViewModel");
            if (l != null) {
                Video v = lockup(l);
                if (v != null && seen.add(v.id)) out.add(v);
                return;
            }
            JSONObject cc = o.optJSONObject("continuationCommand");
            if (cc != null && token[0] == null) token[0] = cc.optString("token", "");
            Iterator<String> it = o.keys();
            while (it.hasNext()) collect(o.opt(it.next()), out, seen, token);
        } else if (n instanceof JSONArray) {
            JSONArray a = (JSONArray) n;
            for (int i = 0; i < a.length(); i++) collect(a.opt(i), out, seen, token);
        }
    }

    private static String text(JSONObject o) {
        if (o == null) return "";
        String s = o.optString("simpleText", "");
        if (s.length() > 0) return s;
        JSONArray runs = o.optJSONArray("runs");
        if (runs == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < runs.length(); i++) {
            JSONObject r = runs.optJSONObject(i);
            if (r != null) b.append(r.optString("text", ""));
        }
        return b.toString();
    }

    private static String fix(String u) { return u.startsWith("//") ? "https:" + u : u; }

    private static String firstThumb(JSONObject th) {
        if (th == null) return "";
        JSONArray a = th.optJSONArray("thumbnails");
        if (a == null || a.length() == 0) return "";
        JSONObject t = a.optJSONObject(0);
        return t == null ? "" : fix(t.optString("url", ""));
    }

    private static String lastThumb(JSONObject th) {
        if (th == null) return "";
        JSONArray a = th.optJSONArray("thumbnails");
        if (a == null || a.length() == 0) return "";
        JSONObject t = a.optJSONObject(a.length() - 1);
        return t == null ? "" : fix(t.optString("url", ""));
    }

    private static long digits(String s) {
        String d = s.replaceAll("[^0-9]", "");
        if (d.length() == 0 || d.length() > 18) return 0;
        return Long.parseLong(d);
    }

    private static Video renderer(JSONObject r) {
        String id = r.optString("videoId", "");
        if (id.length() == 0) return null;
        Video v = new Video();
        v.id = id;
        v.title = text(r.optJSONObject("title"));
        JSONObject own = r.optJSONObject("ownerText");
        if (own == null) own = r.optJSONObject("shortBylineText");
        if (own == null) own = r.optJSONObject("longBylineText");
        v.channel = text(own);
        JSONArray runs = own == null ? null : own.optJSONArray("runs");
        if (runs != null && runs.length() > 0) {
            JSONObject ne = runs.optJSONObject(0).optJSONObject("navigationEndpoint");
            JSONObject be = ne == null ? null : ne.optJSONObject("browseEndpoint");
            if (be != null) v.channelId = be.optString("browseId", "");
        }
        JSONObject ct = r.optJSONObject("channelThumbnailSupportedRenderers");
        if (ct != null) {
            JSONObject w = ct.optJSONObject("channelThumbnailWithLinkRenderer");
            if (w != null) v.avatar = firstThumb(w.optJSONObject("thumbnail"));
        } else {
            v.avatar = firstThumb(r.optJSONObject("channelThumbnail"));
        }
        v.duration = text(r.optJSONObject("lengthText"));
        if (v.duration.length() == 0) {
            JSONArray ov = r.optJSONArray("thumbnailOverlays");
            if (ov != null) {
                for (int i = 0; i < ov.length(); i++) {
                    JSONObject ts = ov.optJSONObject(i).optJSONObject("thumbnailOverlayTimeStatusRenderer");
                    if (ts != null) { v.duration = text(ts.optJSONObject("text")); break; }
                }
            }
        }
        v.views = digits(text(r.optJSONObject("viewCountText")));
        v.publishedText = text(r.optJSONObject("publishedTimeText"));
        String d = text(r.optJSONObject("descriptionSnippet"));
        if (d.length() == 0) {
            JSONArray dm = r.optJSONArray("detailedMetadataSnippets");
            if (dm != null && dm.length() > 0) d = text(dm.optJSONObject(0).optJSONObject("snippetText"));
        }
        v.desc = d;
        return v;
    }

    private static final Pattern CLOCK = Pattern.compile("^\\d{1,2}(:\\d\\d){1,2}$");

    private static String findClock(Object n) {
        if (n instanceof JSONObject) {
            JSONObject o = (JSONObject) n;
            Iterator<String> it = o.keys();
            while (it.hasNext()) {
                Object c = o.opt(it.next());
                if (c instanceof String && CLOCK.matcher((String) c).matches()) return (String) c;
                String r = findClock(c);
                if (r != null) return r;
            }
        } else if (n instanceof JSONArray) {
            JSONArray a = (JSONArray) n;
            for (int i = 0; i < a.length(); i++) {
                String r = findClock(a.opt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    /** Format lockupViewModel (tata letak YouTube terbaru), sebisanya. */
    private static Video lockup(JSONObject l) {
        if (!"LOCKUP_CONTENT_TYPE_VIDEO".equals(l.optString("contentType", ""))) return null;
        Video v = new Video();
        v.id = l.optString("contentId", "");
        if (v.id.length() == 0) return null;
        JSONObject md = l.optJSONObject("metadata");
        JSONObject lm = md == null ? null : md.optJSONObject("lockupMetadataViewModel");
        if (lm != null) {
            JSONObject t = lm.optJSONObject("title");
            if (t != null) v.title = t.optString("content", "");
            JSONObject cm = lm.optJSONObject("metadata");
            JSONObject ccm = cm == null ? null : cm.optJSONObject("contentMetadataViewModel");
            JSONArray rows = ccm == null ? null : ccm.optJSONArray("metadataRows");
            if (rows != null) {
                for (int i = 0; i < rows.length(); i++) {
                    JSONArray parts = rows.optJSONObject(i).optJSONArray("metadataParts");
                    if (parts == null) continue;
                    for (int k = 0; k < parts.length(); k++) {
                        JSONObject tx = parts.optJSONObject(k).optJSONObject("text");
                        String s = tx == null ? "" : tx.optString("content", "");
                        String low = s.toLowerCase();
                        boolean hasDigit = s.matches(".*\\d.*");
                        if (hasDigit && (low.contains("view") || low.contains("ditonton") || low.contains("tonton"))) v.views = digits(s);
                        else if (low.contains("ago") || low.contains("lalu")) v.publishedText = s;
                        else if (v.channel.length() == 0 && s.length() > 0) v.channel = s;
                    }
                }
            }
        }
        String clock = findClock(l.optJSONObject("contentImage"));
        if (clock != null) v.duration = clock;
        return v;
    }
}
