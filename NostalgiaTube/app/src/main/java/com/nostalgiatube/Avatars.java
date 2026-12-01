package com.nostalgiatube;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Mengisi avatar kanal pada daftar video (1 panggilan API untuk semua kanal). */
final class Avatars {
    private Avatars() {}

    private static final Map<String, Api.Channel> CACHE = new HashMap<String, Api.Channel>();

    static void apply(List<Video> list) {
        for (Video v : list) {
            Api.Channel c = CACHE.get(v.channelId);
            if (c != null) v.avatar = c.avatar;
        }
    }

    static void fill(final String key, final List<Video> list, final Runnable done) {
        Set<String> missing = new HashSet<String>();
        for (Video v : list) if (v.channelId.length() > 0 && !CACHE.containsKey(v.channelId)) missing.add(v.channelId);
        if (missing.isEmpty() || key.length() == 0) return;
        final List<String> ids = new ArrayList<String>(missing);
        if (ids.size() > 50) ids.subList(50, ids.size()).clear();
        Http.<Map<String, Api.Channel>>async(() -> Api.channels(key, ids), (r, e) -> {
            if (e != null || r == null) return;
            CACHE.putAll(r);
            apply(list);
            done.run();
        });
    }
}
