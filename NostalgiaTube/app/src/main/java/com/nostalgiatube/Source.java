package com.nostalgiatube;

import java.util.List;

/** Penghubung: memilih API resmi (API key) atau mode tanpa API key (seperti NewPipe). */
final class Source {
    private Source() {}

    static final String[] CODES = {null, "10", "20", "25", "17", "24"};
    private static final String[] Q_EN = {"trending", "music", "gaming", "news", "sports", "entertainment"};
    private static final String[] Q_ID = {"trending hari ini", "musik terbaru", "game", "berita terbaru", "olahraga", "hiburan"};

    static boolean useKey(Prefs p) { return !p.noKey() && p.apiKey().length() > 0; }

    static boolean ready(Prefs p) { return p.noKey() || p.apiKey().length() > 0; }

    /** Daftar populer. Mode tanpa API key memakai pencarian per kategori (bukan chart resmi). */
    static Api.Page popular(Prefs p, String hl, int cat, String token) throws Exception {
        if (useKey(p)) return Api.popularPage(p.apiKey(), p.region(), CODES[cat], token);
        return InnerTube.search(("id".equals(hl) ? Q_ID : Q_EN)[cat], token, hl, p.region());
    }

    static Api.Page search(Prefs p, String hl, String q, String token) throws Exception {
        if (useKey(p)) return Api.searchPage(p.apiKey(), q, p.region(), token);
        return InnerTube.search(q, token, hl, p.region());
    }

    static List<Video> related(Prefs p, String hl, Video v) throws Exception {
        if (useKey(p)) return Api.searchPage(p.apiKey(), v.title, p.region(), "").items;
        return InnerTube.related(v.id, hl, p.region());
    }

    static final class ChanPage {
        Api.Channel info = new Api.Channel();
        Api.Page page = new Api.Page();
    }

    /** token kosong = halaman pertama (sekaligus info kanal); uploadsId dipakai API resmi untuk halaman berikutnya. */
    static ChanPage channel(Prefs p, String hl, String id, String uploadsId, String token) throws Exception {
        ChanPage r = new ChanPage();
        if (useKey(p)) {
            if (token.length() == 0) {
                r.info = Api.channelFull(p.apiKey(), id);
                uploadsId = r.info.uploads;
            } else {
                r.info.uploads = uploadsId;
            }
            if (uploadsId.length() > 0) r.page = Api.uploadsPage(p.apiKey(), uploadsId, token);
            return r;
        }
        InnerTube.Chan c = InnerTube.channel(id, token, hl, p.region());
        r.info = c.info;
        r.page = c.page;
        return r;
    }
}
