package com.nostalgiatube;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.TextUtils;
import android.text.util.Linkify;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class PlayerActivity extends Activity {
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private int mode;
    private String id, title, channel, channelId, desc, category, tags, avatarUrl, pubText, handle = "";
    private long views, likes, commentCount, pub;
    private boolean embeddable;

    private WebView wv;
    private WebChromeClient chrome;
    private View customView;
    private WebChromeClient.CustomViewCallback customCb;
    private final List<Video> related = new ArrayList<Video>();
    private VideoAdapter relAdapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private volatile boolean ready;
    private boolean webMode, embedActive;

    // info diagnosa pemutar (opsional)
    private TextView diagTv;
    private boolean diagOn, lastPaused, lastPausedKnown;
    private final List<String> diagLines = new ArrayList<String>();
    private final long diagT0 = System.currentTimeMillis();
    private String curQ = "?";
    private int nPause, nBuf;
    private View errOverlay;
    private TextView errMsg;

    // view yang diisi belakangan setelah data API datang
    private TextView metaTv, commentCountTv, commentTv, subsTv, chLetter, joinedTv, videosTv;
    private RImageView chAvatar, cmAvatar;
    private View commentCard;
    private LinearLayout commentsList;
    private View topChrome, leftTop, relHeader, relHeader2;

    // pemutar + kontrol (seekbar) buatan sendiri
    private LinearLayout playerBox;
    private FrameLayout frame;
    private View controls;
    private int frameH;
    private TrackView seek;
    private TextView timeL, timeR, timeBox;
    private IconView playIc, muteIc;
    private boolean fullscreen;
    private ViewGroup boxParent;
    private int boxIndex;
    private ViewGroup.LayoutParams boxLp;

    static void open(Context c, Video v) {
        Intent i = new Intent(c, PlayerActivity.class);
        i.putExtra("id", v.id);
        i.putExtra("title", v.title);
        i.putExtra("channel", v.channel);
        i.putExtra("channelId", v.channelId);
        i.putExtra("desc", v.desc.length() > 3000 ? v.desc.substring(0, 3000) : v.desc);
        i.putExtra("views", v.views);
        i.putExtra("likes", v.likes);
        i.putExtra("comments", v.comments);
        i.putExtra("pub", v.published);
        i.putExtra("emb", v.embeddable);
        i.putExtra("cat", v.category);
        i.putExtra("tags", v.tags);
        i.putExtra("avatar", v.avatar);
        i.putExtra("pubt", v.publishedText);
        c.startActivity(i);
    }

    private int dp(float v) { return U.dp(this, v); }

    private String agoText() { return pub > 0 ? Fmt.ago(pub, true) : pubText; }
    private String addedText() {
        if (pub > 0) {
            long ms = pub < 100000000000L ? pub * 1000L : pub; // jaga-jaga jika detik
            return new java.text.SimpleDateFormat("MMMM d, yyyy", java.util.Locale.US).format(new java.util.Date(ms));
        }
        return pubText != null && pubText.length() > 0 ? pubText : "-";
    }

    private void openChannel() {
        if (channelId.length() > 0) ChannelActivity.open(this, channelId, channel, avatarUrl);
        else toast("Kanal tidak tersedia");
    }
    private void toast(String s) { SafeToast.show(this, s); }

    private LinearLayout vbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private static String ex(Intent in, String k) {
        String s = in.getStringExtra(k);
        return s == null ? "" : s;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        mode = Prefs.effectiveMode(this);
        U.setFonts(this, mode);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Intent in = getIntent();
        id = ex(in, "id"); title = ex(in, "title"); channel = ex(in, "channel");
        channelId = ex(in, "channelId"); desc = ex(in, "desc");
        views = in.getLongExtra("views", 0); likes = in.getLongExtra("likes", 0);
        commentCount = in.getLongExtra("comments", 0); pub = in.getLongExtra("pub", 0);
        embeddable = in.getBooleanExtra("emb", true);
        category = ex(in, "cat"); tags = ex(in, "tags");
        avatarUrl = ex(in, "avatar"); pubText = ex(in, "pubt");

        if (mode == Prefs.MOBILE2010) {
            build2010();
            loadExtras();
            return;
        }

        boolean wide = U.screenDp(this) >= 600;
        int sw = U.widthPx(this);
        int pw = wide ? sw * 3 / 5 : sw;
        if (mode == Prefs.RETRO2008) pw -= dp(16);
        int ph = pw * 9 / 16;

        View web = buildPlayer(ph);
        View info;
        TextView relLabel = null;
        int relKind;
        if (mode == Prefs.RETRO2008) {
            info = infoRetro();
            relLabel = null;
            relKind = VideoAdapter.ROW2008;
        } else {
            info = infoModern();
            relKind = wide ? VideoAdapter.ROWMOD : VideoAdapter.CARD;
        }

        relAdapter = new VideoAdapter(this, related, relKind, wide ? sw * 2 / 5 : sw, wide ? 0 : dp(8), "Related");
        final ListView lv = relatedList(Color.WHITE);
        if (!wide) lv.addHeaderView(info, null, false);
        else if (relHeader != null) lv.addHeaderView(relHeader, null, false);
        if (relLabel != null) lv.addHeaderView(relLabel, null, false);
        if (mode == Prefs.RETRO2008 && relHeader2 != null) lv.addHeaderView(relHeader2, null, false);
        lv.setAdapter(relAdapter);

        LinearLayout root = vbox();
        root.setBackgroundColor(Color.WHITE);
        if (topChrome != null) root.addView(topChrome);
        if (!wide) {
            root.addView(web, new LinearLayout.LayoutParams(MATCH, WRAP));
            root.addView(lv, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        } else {
            LinearLayout body = new LinearLayout(this);
            LinearLayout left = vbox();
            if (leftTop != null) left.addView(leftTop);
            left.addView(web, new LinearLayout.LayoutParams(MATCH, WRAP));
            ScrollView sc = new ScrollView(this);
            sc.addView(info);
            left.addView(sc, new LinearLayout.LayoutParams(MATCH, 0, 1f));
            body.addView(left, new LinearLayout.LayoutParams(0, MATCH, 3f));
            body.addView(lv, new LinearLayout.LayoutParams(0, MATCH, 2f));
            root.addView(body, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        }
        setContentView(root);
        loadExtras();
    }

    private ListView relatedList(int bg) {
        final ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setDividerHeight(0);
        lv.setCacheColorHint(0);
        lv.setBackgroundColor(bg);
        lv.setOnItemClickListener((a, v, pos, rid) -> {
            Object o = a.getItemAtPosition(pos);
            if (o instanceof Video) open(PlayerActivity.this, (Video) o);
        });
        return lv;
    }

    // ================= pemutar =================

    private class Bridge {
        @JavascriptInterface public void ready() { PlayerActivity.this.ready = true; }

        @JavascriptInterface public void state(final int s, final String q) {
            if (!diagOn) return;
            runOnUiThread(new Runnable() {
                @Override public void run() { diagState(s, q); }
            });
        }

        @JavascriptInterface public void log(final String t) {
            if (!diagOn) return;
            runOnUiThread(new Runnable() {
                @Override public void run() { diagEvent(t); }
            });
        }

        @JavascriptInterface public void quality(final String q) {
            if (!diagOn) return;
            runOnUiThread(new Runnable() {
                @Override public void run() { curQ = q; diagRender(); }
            });
        }

        @JavascriptInterface public void shown() {
            runOnUiThread(new Runnable() {
                @Override public void run() { if (wv != null) wv.setVisibility(View.VISIBLE); }
            });
        }

        @JavascriptInterface public void error(final int code) {
            runOnUiThread(new Runnable() {
                @Override public void run() { playerError(code); }
            });
        }
    }

    private FrameLayout playerFrame() {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(Color.BLACK);
        wv = new WebView(this);
        f.addView(wv, new FrameLayout.LayoutParams(MATCH, MATCH));

        LinearLayout o = vbox();
        o.setGravity(Gravity.CENTER);
        o.setBackgroundColor(0xFF111111);
        o.setPadding(dp(20), dp(10), dp(20), dp(10));
        errMsg = U.tv(this, "", 13, 0xFFDDDDDD, false);
        errMsg.setGravity(Gravity.CENTER);
        TextView btn = U.tv(this, "Buka di aplikasi lain", 14, Color.WHITE, true);
        btn.setBackground(U.rect(0xFFCC0000, 18, this));
        btn.setPadding(dp(18), dp(8), dp(18), dp(8));
        btn.setFocusable(true);
        btn.setOnClickListener(v -> {
            try {
                startActivity(Intent.createChooser(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.youtube.com/watch?v=" + id)), null));
            } catch (Exception ex) {
                toast("Tidak ada aplikasi yang bisa membuka tautan");
            }
        });
        o.addView(errMsg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP, WRAP);
        lp.setMargins(0, dp(10), 0, 0);
        o.addView(btn, lp);
        o.setVisibility(View.GONE);
        errOverlay = o;
        f.addView(o, new FrameLayout.LayoutParams(MATCH, MATCH));

        diagOn = new Prefs(this).diag();
        if (diagOn) {
            diagTv = U.tv(this, "", 10, Color.WHITE, false);
            diagTv.setTypeface(Typeface.MONOSPACE);
            diagTv.setBackgroundColor(0x99000000);
            diagTv.setPadding(dp(4), dp(2), dp(4), dp(2));
            f.addView(diagTv, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP | Gravity.START));
            String ua = wv.getSettings().getUserAgentString();
            java.util.regex.Matcher mm = java.util.regex.Pattern.compile("Chrome/\\S+").matcher(ua == null ? "" : ua);
            diagEvent("WebView " + (mm.find() ? mm.group() : "?"));
        }
        return f;
    }

    /** Embed ditolak / tidak merespons: pindah ke pemutar web di dalam bingkai yang sama. */
    private View buildPlayer(int ph) {
        frameH = ph;
        playerBox = vbox();
        frame = playerFrame();
        playerBox.addView(frame, new LinearLayout.LayoutParams(MATCH, ph));
        controls = mode == Prefs.RETRO2008 ? bar2008() : mode == Prefs.MOBILE2010 ? bar2010() : barModern();
        if (controls != null) playerBox.addView(controls, new LinearLayout.LayoutParams(MATCH, WRAP));
        setupWeb();
        return playerBox;
    }

    // ---- kontrol pemutar buatan sendiri (mengendalikan <video> lewat JavaScript) ----

    private final Runnable pollTask = new Runnable() {
        @Override public void run() {
            if (wv == null || (!webMode && !embedActive) || controls == null) return;
            wv.evaluateJavascript(embedActive ? POLL_EMBED_JS : POLL_JS, new ValueCallback<String>() {
                @Override public void onReceiveValue(String val) { onPoll(val); }
            });
            handler.postDelayed(this, 1000);
        }
    };

    private void onPoll(String val) {
        if (val == null || controls == null) return;
        val = val.replace("\"", "");
        if (val.length() == 0) return;
        String[] a = val.split(",");
        if (a.length < 4) return;
        double cur, dur;
        try {
            cur = Double.parseDouble(a[0]);
            dur = Double.parseDouble(a[1]);
        } catch (NumberFormatException e) {
            return;
        }
        boolean paused = a[2].equals("1"), muted = a[3].equals("1");
        if (diagOn && !embedActive && (!lastPausedKnown || paused != lastPaused)) {
            lastPausedKnown = true;
            lastPaused = paused;
            if (paused) nPause++;
            diagEvent(paused ? "PAUSED" : "PLAYING");
        }
        boolean ok = dur > 0 && !Double.isInfinite(dur) && !Double.isNaN(dur);
        seek.setFrac(ok ? (float) (cur / dur) : 0f);
        if (mode == Prefs.RETRO2008) {
            timeBox.setText(Html.fromHtml("<font color='#FF6B6B'>" + Fmt.clock2008(cur) + "</font> / "
                    + (ok ? Fmt.clock2008(dur) : "--:--")));
            muteIc.setAlpha(muted ? 0.4f : 1f);
        } else {
            timeL.setText(Fmt.clock(cur));
            timeR.setText(ok ? Fmt.clock(dur) : "--:--");
        }
        playIc.setType(paused ? IconView.PLAY : IconView.PAUSE);
    }

    private void js(String code) {
        if (wv == null) return;
        wv.evaluateJavascript("(function(){var v=document.querySelector('video');if(!v)return;window.__ntuser=1;"
                + code + "})()", null);
    }

    /** Mode embed: pemutar dikendalikan lewat objek YT.Player (video ada di iframe lintas-origin). */
    private void pl(String code) {
        if (wv == null) return;
        wv.evaluateJavascript("(function(){var p=window.__pl;if(!p||!p.getPlayerState)return;" + code + "})()", null);
    }

    private void togglePlay() {
        if (embedActive) pl("if(p.getPlayerState()===1)p.pauseVideo();else p.playVideo();");
        else js("var m=document.getElementById('movie_player');"
                + "if(m&&m.getPlayerState){if(m.getPlayerState()===1){window.__ntpause=1;window.__ntallow=1;m.pauseVideo();setTimeout(function(){window.__ntallow=0;},400);}"
                + "else{window.__ntpause=0;m.playVideo();}}"
                + "else if(v.paused){window.__ntpause=0;v.play();}else{window.__ntpause=1;window.__ntallow=1;v.pause();setTimeout(function(){window.__ntallow=0;},400);}");
    }

    private void seekTo(float f) {
        if (embedActive) pl("var d=p.getDuration();if(d>0)p.seekTo(" + f + "*d,true);");
        else js("var m=document.getElementById('movie_player');if(!isFinite(v.duration))return;"
                + "if(m&&m.seekTo)m.seekTo(" + f + "*v.duration,true);else v.currentTime=" + f + "*v.duration;");
    }

    private void toggleMute() {
        if (embedActive) pl("if(p.isMuted())p.unMute();else p.mute();");
        else js("var m=document.getElementById('movie_player');"
                + "if(m&&m.isMuted){if(m.isMuted())m.unMute();else m.mute();}else v.muted=!v.muted;");
    }

    private void toggleFull() {
        if (playerBox == null) return;
        ViewGroup decor = (ViewGroup) getWindow().getDecorView();
        if (!fullscreen) {
            boxParent = (ViewGroup) playerBox.getParent();
            boxIndex = boxParent.indexOfChild(playerBox);
            boxLp = playerBox.getLayoutParams();
            boxParent.removeView(playerBox);
            frame.setLayoutParams(new LinearLayout.LayoutParams(MATCH, 0, 1f));
            playerBox.setBackgroundColor(Color.BLACK);
            decor.addView(playerBox, new FrameLayout.LayoutParams(MATCH, MATCH));
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            fullscreen = true;
        } else {
            decor.removeView(playerBox);
            frame.setLayoutParams(new LinearLayout.LayoutParams(MATCH, frameH));
            playerBox.setBackgroundColor(Color.TRANSPARENT);
            boxParent.addView(playerBox, boxIndex, boxLp);
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            fullscreen = false;
        }
    }

    /** Bar kontrol gaya 2008: tombol putar, seekbar bulat merah, jam, volume, layar penuh. */
    private View bar2008() {
        LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackground(new Gloss(0xFF6A6A6A, 0xFF3C3C3C, 0xFF232323, 0xFF111111, 0, null));
        b.setPadding(dp(6), 0, dp(6), 0);
        playIc = new IconView(this, IconView.PLAY, Color.WHITE);
        playIc.setOnClickListener(v -> togglePlay());
        b.addView(playIc, new LinearLayout.LayoutParams(dp(40), dp(34)));
        seek = new TrackView(this, 0xFF8A8A8A, 0xFFCC1111, 5, true, 0xFFEFEFEF);
        seek.setListener(f -> seekTo(f));
        b.addView(seek, new LinearLayout.LayoutParams(0, dp(34), 1f));
        timeBox = U.tv(this, "00:00 / 00:00", 11, Color.WHITE, true);
        timeBox.setBackground(U.stroke(0xFF1A1A1A, 0xFF555555, 8, this));
        timeBox.setPadding(dp(8), dp(2), dp(8), dp(2));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tp.setMargins(dp(4), 0, dp(6), 0);
        b.addView(timeBox, tp);
        muteIc = new IconView(this, IconView.VOLUME, Color.WHITE);
        muteIc.setOnClickListener(v -> toggleMute());
        b.addView(muteIc, new LinearLayout.LayoutParams(dp(38), dp(34)));
        IconView fs = new IconView(this, IconView.FULLSCREEN, Color.WHITE);
        fs.setOnClickListener(v -> toggleFull());
        b.addView(fs, new LinearLayout.LayoutParams(dp(38), dp(34)));
        return b;
    }

    /** Bar kontrol gaya modern: jam, seekbar merah dengan kenop, putar/jeda dan layar penuh. */
    private View barModern() {
        LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackgroundColor(Color.WHITE);
        b.setPadding(dp(12), 0, dp(4), 0);
        timeL = U.tv(this, "0:00", 12, 0xFF606060, false);
        b.addView(timeL);
        seek = new TrackView(this, 0xFFD9D9D9, 0xFFFF0000, 3, true, 0xFFFF0000);
        seek.setListener(f -> seekTo(f));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        sp.setMargins(dp(4), 0, dp(4), 0);
        b.addView(seek, sp);
        timeR = U.tv(this, "0:00", 12, 0xFF606060, false);
        b.addView(timeR);
        playIc = new IconView(this, IconView.PLAY, 0xFF0F0F0F);
        playIc.setOnClickListener(v -> togglePlay());
        b.addView(playIc, new LinearLayout.LayoutParams(dp(44), dp(40)));
        IconView fs = new IconView(this, IconView.FULLSCREEN, 0xFF0F0F0F);
        fs.setOnClickListener(v -> toggleFull());
        b.addView(fs, new LinearLayout.LayoutParams(dp(44), dp(40)));
        return b;
    }

    /** Bar kontrol gaya 2010: jam kiri, jalur tipis dengan bagian merah, jam kanan. */
    private View bar2010() {
        LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackground(new Gloss(0xFF4A4A4A, 0xFF383838, 0xFF2C2C2C, 0xFF202020, 0, null));
        b.setPadding(sd(6), 0, sd(2), 0);
        timeL = U.tv(this, "0:00", sf(15), Color.WHITE, false);
        b.addView(timeL);
        seek = new TrackView(this, 0xFF6E6E6E, 0xFFD01010, 4, false, 0);
        seek.setListener(f -> seekTo(f));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, sd(34), 1f);
        sp.setMargins(sd(8), 0, sd(8), 0);
        b.addView(seek, sp);
        timeR = U.tv(this, "0:00", sf(15), Color.WHITE, false);
        b.addView(timeR);
        playIc = new IconView(this, IconView.PLAY, Color.WHITE);
        playIc.setOnClickListener(v -> togglePlay());
        b.addView(playIc, new LinearLayout.LayoutParams(sd(40), sd(34)));
        IconView fs = new IconView(this, IconView.FULLSCREEN, Color.WHITE);
        fs.setOnClickListener(v -> toggleFull());
        b.addView(fs, new LinearLayout.LayoutParams(sd(40), sd(34)));
        return b;
    }

    private void diagEvent(String s) {
        if (!diagOn) return;
        long t = (System.currentTimeMillis() - diagT0) / 1000;
        diagLines.add(t + "s " + s);
        while (diagLines.size() > 8) diagLines.remove(0);
        diagRender();
    }

    private void diagState(int s, String q) {
        if (q != null && q.length() > 0) curQ = q;
        String n = s == 1 ? "PLAY" : s == 2 ? "PAUSE" : s == 3 ? "BUFFER" : s == 0 ? "END" : s == 5 ? "CUED" : s == -1 ? "UNSTARTED" : "?" + s;
        if (s == 2) nPause++;
        if (s == 3) nBuf++;
        diagEvent(n);
    }

    private void diagRender() {
        if (diagTv == null) return;
        StringBuilder b = new StringBuilder();
        b.append("q=").append(curQ).append(" pause=").append(nPause).append(" buf=").append(nBuf)
                .append(embedActive ? " embed" : " web");
        for (String l : diagLines) b.append('\n').append(l);
        diagTv.setText(b.toString());
    }

    private void playerError(int code) {
        if (isFinishing() || webMode) return;
        loadWebPlayer();
    }

    /**
     * Mengisolasi pemutar di halaman mobile YouTube. Dibuat ringan: elemen lain disembunyikan dengan display:none
     * (bukan visibility), pemutaran otomatis hanya dilakukan sekali, dan pemeriksaan berjalan tiap 1 detik.
     */
    private static final String WEB_JS =
            "(function(){if(window.__nt)return;window.__nt=1;var shown=false,started=false,qset=false;"
            + "var base='html,body{margin:0!important;overflow:hidden!important;background:#000!important;height:100%!important}';"
            + "var ntp='.ntp{position:fixed!important;top:0!important;left:0!important;width:100vw!important;height:100vh!important;"
            + "max-width:none!important;max-height:none!important;margin:0!important;padding:0!important;"
            + "z-index:2147483647!important;background:#000!important}"
            + "ytm-mobile-topbar-renderer,ytm-pivot-bar-renderer,ytm-app-promo-bottom-sheet-renderer,.mobile-topbar-header,"
            + "ytm-consent-bump-v2-renderer{display:none!important}';"
            + "var hide='.ytp-chrome-bottom,.ytp-chrome-top,.ytp-gradient-bottom,.ytp-gradient-top,.player-controls-content,"
            + ".player-controls-bottom,.player-controls-top{display:none!important}';"
            + "function isolate(p){var n=p;while(n&&n!==document.body){var par=n.parentElement;if(!par)break;"
            + "for(var i=0;i<par.children.length;i++){var c=par.children[i];"
            + "if(c!==n&&c.style&&c.style.display!=='none'){c.style.setProperty('display','none','important');}}n=par;}}"
            + "function fix(){try{"
            + "var st=document.getElementById('ntst');"
            + "if(!st){st=document.createElement('style');st.id='ntst';st.textContent=base;document.head.appendChild(st);}"
            + "var p=document.querySelector('.html5-video-player');"
            + "if(p){"
            + "if(!p.classList.contains('ntp')){p.classList.add('ntp');st.textContent=base+ntp+(@HIDE@?hide:'');"
            + "for(var a=p.parentElement;a&&a!==document.documentElement;a=a.parentElement){"
            + "var s=a.style;s.setProperty('transform','none','important');s.setProperty('filter','none','important');"
            + "s.setProperty('contain','none','important');s.setProperty('perspective','none','important');"
            + "s.setProperty('will-change','auto','important');s.setProperty('overflow','visible','important');}"
            + "window.dispatchEvent(new Event('resize'));}"
            + "isolate(p);"
            + "if(!shown){shown=true;try{NT.shown();}catch(e){}}"
            + "var v=document.querySelector('video');"
            + "if(!window.__ntpw){window.__ntpw=1;var op=HTMLMediaElement.prototype.pause;"
            + "HTMLMediaElement.prototype.pause=function(){"
            + "if(window.__ntallow||this.ended||document.hidden){return op.apply(this,arguments);}"
            + "window.__ntblk=(window.__ntblk||0)+1;"
            + "if(@DIAG@&&window.__ntblk<=3){try{var st=((new Error()).stack||'').split('\\n').map(function(x){"
            + "return x.trim().replace(/^at /,'').replace(/ ?\\(.*$/,'');});"
            + "NT.log('BLOCK #'+window.__ntblk+' '+st.slice(6,10).join('<').slice(0,70));}catch(e){}}"
            + "};}"
            + "if(v&&!v.__ntl){v.__ntl=1;if(@DIAG@){var lg=function(t){try{NT.log(t);}catch(e){}};"
            + "var ev=['pause','waiting','stalled','seeking','playing'];"
            + "for(var k=0;k<ev.length;k++){(function(n){v.addEventListener(n,function(){"
            + "var mp=document.getElementById('movie_player');"
            + "lg(n+' rs='+v.readyState+' st='+(mp&&mp.getPlayerState?mp.getPlayerState():'?')+' f='+(document.hasFocus()?1:0)"
            + "+(document.hidden?' HIDDEN':'')+(window.__ntpause?' user':''));});})(ev[k]);}"
            + "}}"
            + "var p0=document.getElementById('movie_player');"
            + "if(v&&!started&&v.readyState>1){started=true;try{if(p0&&p0.playVideo){if(p0.getPlayerState&&p0.getPlayerState()!==1)p0.playVideo();}"
            + "else if(v.paused){v.play();}}catch(e){}}"
            + "var pl=document.getElementById('movie_player')||p;"
            + "try{if('@Q@'!==''&&pl.getPlaybackQuality&&pl.getPlaybackQuality()!=='@Q@'&&(window.__ntqn||0)<2&&Date.now()-(window.__ntqt||0)>6000){window.__ntqn=(window.__ntqn||0)+1;window.__ntqt=Date.now();"
            + "if(@DIAG@){try{NT.log('setQ #'+window.__ntqn+' now='+pl.getPlaybackQuality());}catch(e){}}"
            + "if(pl.setPlaybackQualityRange){pl.setPlaybackQualityRange('@Q@','@Q@');}"
            + "if(pl.setPlaybackQuality){pl.setPlaybackQuality('@Q@');}}"
            + "if(pl.getPlaybackQuality){NT.quality(pl.getPlaybackQuality());}}catch(e){}"
            + "}}catch(e){}}"
            + "fix();setInterval(fix,1000);})();";

    /** Menolak VP9/AV1 supaya YouTube memilih H.264 yang didekode perangkat keras (lebih lancar di HP lama). */
    private static final String H264_JS =
            "(function(){if(window.__h264)return;window.__h264=1;var re=/vp9|vp09|av01|av1/i;"
            + "var ms=window.MediaSource;if(ms&&ms.isTypeSupported){var o=ms.isTypeSupported.bind(ms);"
            + "ms.isTypeSupported=function(t){if(re.test(t))return false;return o(t);};}"
            + "var pr=HTMLMediaElement.prototype;var c=pr.canPlayType;"
            + "pr.canPlayType=function(t){if(re.test(t))return '';return c.call(this,t);};})();";

    private static final String[] QUALITY = {"", "tiny", "small", "medium", "large", "hd720"};
    private static final int[] QUALITY_PX = {0, 144, 240, 360, 480, 720};

    /** Menyimpan pilihan kualitas di penyimpanan pemutar YouTube agar dipakai sejak awal pemutaran. */
    private static String qualityPrefJs(int px) {
        if (px <= 0) return "";
        return "try{var n=Date.now();localStorage.setItem('yt-player-quality',JSON.stringify({data:JSON.stringify("
                + "{quality:" + px + ",previousQuality:" + px + "}),expiration:n+2592000000,creation:n}));}catch(e){}";
    }

    private static final String POLL_EMBED_JS =
            "(function(){var p=window.__pl;if(!p||!p.getPlayerState)return '';var s=p.getPlayerState();"
            + "return p.getCurrentTime()+','+(p.getDuration()||0)+','+((s===1||s===3)?0:1)+','+(p.isMuted()?1:0);})()";

    private static final String POLL_JS =
            "(function(){var v=document.querySelector('video');"
            + "return v?(v.currentTime+','+(v.duration||0)+','+(v.paused?1:0)+','+(v.muted?1:0)):'';})()";

    /** Memutar lewat situs mobile YouTube, dipangkas hanya menampilkan pemutarnya, tetap di dalam UI aplikasi. */
    private void loadWebPlayer() {
        if (wv == null) return;
        webMode = true;
        embedActive = false;
        Prefs pr = new Prefs(this);
        final boolean h264 = pr.h264();
        final String qpref = qualityPrefJs(QUALITY_PX[Math.max(0, Math.min(5, pr.videoQuality()))]);
        final String js = WEB_JS.replace("@HIDE@", controls != null ? "true" : "false")
                .replace("@Q@", QUALITY[Math.max(0, Math.min(5, pr.videoQuality()))])
                .replace("@DIAG@", diagOn ? "true" : "false");
        handler.removeCallbacksAndMessages(null);
        errOverlay.setVisibility(View.GONE);
        if (controls != null) controls.setVisibility(View.VISIBLE);
        wv.stopLoading();
        wv.setVisibility(View.INVISIBLE);
        handler.postDelayed(new Runnable() {
            @Override public void run() { if (wv != null) wv.setVisibility(View.VISIBLE); }
        }, 10000);
        handler.postDelayed(pollTask, 1000);
        wv.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !(url.startsWith("http://") || url.startsWith("https://"));
            }

            @Override public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if (h264) view.evaluateJavascript(H264_JS, null);
                if (qpref.length() > 0) view.evaluateJavascript(qpref, null);
            }

            @Override public void onPageFinished(WebView view, String url) {
                if (h264) view.evaluateJavascript(H264_JS, null);
                view.evaluateJavascript(js, null);
            }

            @Override public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                errMsg.setText("Pemutar gagal dimuat (" + description + ").");
                errOverlay.setVisibility(View.VISIBLE);
            }
        });
        wv.loadUrl("https://m.youtube.com/watch?v=" + id);
    }

    private void setupWeb() {
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        wv.setBackgroundColor(Color.BLACK);
        wv.addJavascriptInterface(new Bridge(), "NT");
        chrome = new WebChromeClient() {
            @Override public void onShowCustomView(View v, CustomViewCallback cb) {
                if (customView != null) { cb.onCustomViewHidden(); return; }
                customView = v;
                customCb = cb;
                v.setBackgroundColor(Color.BLACK);
                ((FrameLayout) getWindow().getDecorView()).addView(v, new FrameLayout.LayoutParams(MATCH, MATCH));
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }

            @Override public void onHideCustomView() {
                if (customView == null) return;
                ((FrameLayout) getWindow().getDecorView()).removeView(customView);
                customView = null;
                if (customCb != null) customCb.onCustomViewHidden();
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            }
        };
        wv.setWebChromeClient(chrome);
        if (!(new Prefs(this).embedFirst() && embeddable) || new Prefs(this).videoQuality() > 0) {
            // Pemutar embed mengabaikan pilihan kualitas; bila user memilih resolusi, pakai mode web.
            loadWebPlayer();
            return;
        }
        wv.setWebViewClient(new WebViewClient());
        embedActive = true;
        // IFrame Player API. YouTube mewajibkan identitas klien lewat Referer/origin (bukan pura-pura www.youtube.com,
        // yang menyebabkan error 152-4), jadi origin diisi identitas aplikasi.
        final String origin = "https://" + getPackageName();
        final int ctl = controls != null ? 0 : 1;
        Prefs ep = new Prefs(this);
        final String qv = QUALITY[Math.max(0, Math.min(5, ep.videoQuality()))];
        String html = "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<meta name='referrer' content='strict-origin-when-cross-origin'>"
                + "<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}"
                + "#p{position:absolute;top:0;left:0;width:100%;height:100%}</style></head><body><div id='p'></div>"
                + "<script src='https://www.youtube.com/iframe_api'></script>"
                + "<script>var Q='" + qv + "';function aq(p){if(!Q)return;try{if(p.setPlaybackQualityRange)p.setPlaybackQualityRange(Q,Q);}catch(e){}"
                + "try{p.setPlaybackQuality(Q);}catch(e){}}"
                + "function onYouTubeIframeAPIReady(){window.__pl=new YT.Player('p',{width:'100%',height:'100%',videoId:'" + id + "',"
                + "playerVars:{autoplay:1,playsinline:1,rel:0,fs:0,controls:" + ctl + ",modestbranding:1,iv_load_policy:3,"
                + "disablekb:1,origin:'" + origin + "',widget_referrer:'" + origin + "'},"
                + "events:{onReady:function(e){aq(e.target);NT.ready()},onError:function(e){NT.error(e.data)},"
                + "onStateChange:function(e){if(e.data===1){aq(e.target);}"
                + "try{NT.state(e.data,e.target.getPlaybackQuality());}catch(x){}},"
                + "onPlaybackQualityChange:function(e){try{NT.quality(e.data);}catch(x){}}}});}</script>"
                + "</body></html>";
        wv.loadDataWithBaseURL(origin + "/", html, "text/html", "utf-8", null);
        handler.postDelayed(new Runnable() {
            @Override public void run() { if (!ready) playerError(-1); }
        }, 12000);
        handler.postDelayed(pollTask, 2000);
    }

    private void shareVideo() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, title + "\nhttps://youtu.be/" + id);
        startActivity(Intent.createChooser(i, null));
    }

    // ================= Modern =================

    private FrameLayout avatarFrame(int sizeDp, boolean round) {
        FrameLayout f = new FrameLayout(this);
        chLetter = U.tv(this, channel.length() > 0 ? channel.substring(0, 1).toUpperCase() : "?", 16, Color.WHITE, true);
        chLetter.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(round ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
        g.setColor(0xFF8E24AA);
        chLetter.setBackground(g);
        f.addView(chLetter, new FrameLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        chAvatar = new RImageView(this);
        chAvatar.setRadius(round ? dp(sizeDp / 2f) : 0);
        chAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        chAvatar.setVisibility(View.GONE);
        f.addView(chAvatar, new FrameLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        if (avatarUrl.length() > 0) {
            chAvatar.setVisibility(View.VISIBLE);
            ImageLoader.load(chAvatar, avatarUrl);
        }
        f.setFocusable(true);
        f.setOnClickListener(v -> openChannel());
        return f;
    }

    private void updateMeta() {
        if (metaTv == null) return;
        String who = TextUtils.htmlEncode(handle.length() > 0 ? handle : channel);
        String s = "<b><font color='#0F0F0F'>" + who + "</font></b> &nbsp;"
                + (likes > 0 ? Fmt.compact(likes) + " suka &nbsp;" : "")
                + Fmt.compact(views) + " x ditonton &nbsp;" + (pubText.length() > 0 ? pubText : Fmt.agoShort(pub))
                + " &nbsp;<b><font color='#0F0F0F'>selengkapnya</font></b>";
        metaTv.setText(Html.fromHtml(s));
    }

    private View infoModern() {
        LinearLayout l = vbox();
        l.setBackgroundColor(Color.WHITE);
        l.setPadding(dp(12), dp(10), dp(12), 0);
        TextView t = U.tv(this, title, 18, 0xFF0F0F0F, true);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        l.addView(t);
        metaTv = U.tv(this, "", 13, 0xFF606060, false);
        metaTv.setPadding(0, dp(6), 0, 0);
        l.addView(metaTv);
        final TextView d = U.tv(this, desc, 14, 0xFF0F0F0F, false);
        d.setPadding(0, dp(10), 0, 0);
        d.setVisibility(View.GONE);
        l.addView(d);
        updateMeta();
        metaTv.setFocusable(true);
        metaTv.setOnClickListener(v -> d.setVisibility(d.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(12), 0, dp(8));
        row.addView(avatarFrame(40, true), new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView sub = U.tv(this, "Berlangganan", 14, Color.WHITE, true);
        sub.setBackground(U.rect(0xFF0F0F0F, 18, this));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(dp(16), 0, dp(16), 0);
        sub.setFocusable(true);
        sub.setOnClickListener(v -> toast("Berlangganan memerlukan login Google (belum didukung)"));
        subsTv = sub;
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(WRAP, dp(36));
        sl.setMargins(dp(12), 0, dp(4), 0);
        row.addView(sub, sl);
        int[] icons = {IconView.LIKE, IconView.DISLIKE, IconView.SHARE, IconView.SPARKLE, IconView.MOREH};
        for (final int type : icons) {
            IconView iv = new IconView(this, type, 0xFF0F0F0F);
            iv.setOnClickListener(v -> {
                if (type == IconView.SHARE || type == IconView.MOREH) shareVideo();
                else toast("Fitur ini memerlukan login (belum didukung)");
            });
            row.addView(iv, new LinearLayout.LayoutParams(dp(48), dp(48)));
        }
        hs.addView(row);
        l.addView(hs);

        LinearLayout card = vbox();
        card.setBackground(U.rect(0xFFF2F2F2, 12, this));
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setVisibility(View.GONE);
        commentCard = card;
        LinearLayout head = new LinearLayout(this);
        head.addView(U.tv(this, "Komentar", 14, 0xFF0F0F0F, true));
        commentCountTv = U.tv(this, "", 14, 0xFF606060, false);
        commentCountTv.setPadding(dp(8), 0, 0, 0);
        head.addView(commentCountTv);
        LinearLayout cr = new LinearLayout(this);
        cr.setGravity(Gravity.CENTER_VERTICAL);
        cr.setPadding(0, dp(10), 0, 0);
        cmAvatar = new RImageView(this);
        cmAvatar.setRadius(dp(12));
        cmAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cr.addView(cmAvatar, new LinearLayout.LayoutParams(dp(24), dp(24)));
        commentTv = U.tv(this, "", 14, 0xFF0F0F0F, false);
        commentTv.setMaxLines(2);
        commentTv.setEllipsize(TextUtils.TruncateAt.END);
        commentTv.setPadding(dp(10), 0, 0, 0);
        cr.addView(commentTv, new LinearLayout.LayoutParams(0, WRAP, 1f));
        card.addView(head);
        card.addView(cr);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(MATCH, WRAP);
        cl.setMargins(0, dp(4), 0, dp(8));
        l.addView(card, cl);

        TextView alt = U.tv(this, "Pemutar tidak jalan? Coba mode web", 12, 0xFF065FD4, false);
        alt.setPadding(0, dp(4), 0, dp(14));
        alt.setFocusable(true);
        alt.setOnClickListener(v -> loadWebPlayer());
        l.addView(alt);
        return l;
    }

    // ================= 2008 desktop =================

    private TextView rlink(String s, float sp) {
        TextView t = U.tv(this, s, sp, 0xFF0033CC, true);
        t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        t.setFocusable(true);
        t.setPadding(dp(6), dp(4), dp(6), dp(4));
        return t;
    }

    private TextView field(String s) {
        TextView t = U.tv(this, s, 11, 0xFF333333, false);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setBackground(U.stroke(Color.WHITE, 0xFF999999, 0, this));
        t.setPadding(dp(5), dp(4), dp(5), dp(4));
        t.setFocusable(true);
        return t;
    }

    private View spacerV() {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return v;
    }

    /** Judul bagian dengan segitiga: terbuka (turun) atau tertutup (kanan). */
    private LinearLayout secHeader(boolean open, String text) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(dp(4), dp(10), dp(4), dp(6));
        IconView tri = new IconView(this, open ? IconView.TRID : IconView.TRIR, 0xFF333333).big();
        tri.setFocusable(false);
        h.addView(tri, new LinearLayout.LayoutParams(dp(11), dp(11)));
        TextView t = U.tv(this, text, 14, Color.BLACK, true);
        t.setPadding(dp(7), 0, 0, 0);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        h.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1f));
        return h;
    }

    private View infoRetro() {
        RetroUi.Header hd = RetroUi.header(this, 1, i -> {
            if (i <= 1) finish();
            else toast("Belum tersedia di mode nostalgia");
        }, q -> { MainActivity.pendingQuery = q; finish(); }, () -> toast("Pengaturan ada di beranda"));
        topChrome = hd.view;

        TextView tt = U.tv(this, title, 18, Color.BLACK, true);
        tt.setPadding(dp(12), dp(10), dp(12), dp(6));
        tt.setBackgroundColor(Color.WHITE);
        leftTop = tt;

        // ---- di bawah pemutar ----
        LinearLayout l = vbox();
        l.setBackgroundColor(Color.WHITE);
        l.setPadding(dp(8), dp(2), dp(8), dp(12));

        // Rate (kiri) dan Views (kanan)
        LinearLayout rate = new LinearLayout(this);
        rate.setGravity(Gravity.CENTER_VERTICAL);
        rate.setPadding(dp(4), dp(8), dp(4), dp(8));
        rate.addView(U.tv(this, "Rate:", 15, 0xFF555555, false));
        LinearLayout stars = vbox();
        stars.setPadding(dp(8), 0, 0, 0);
        TextView st = U.tv(this, "", 20, 0xFFCC3333, false);
        st.setText("\u2605\u2605\u2605\u2605\u2605");
        stars.addView(st);
        stars.addView(U.tv(this, Fmt.full(likes) + " ratings", 10, 0xFF666666, false));
        rate.addView(stars);
        rate.addView(spacerV());
        TextView vw = U.tv(this, "", 15, 0xFF555555, false);
        vw.setText(Html.fromHtml("Views: <b><font color='#000000'>" + Fmt.full(views) + "</font></b>"));
        rate.addView(vw);
        l.addView(rate);

        // Share | Favorite | Playlists | Flag (satu bar berbingkai, ikon + teks biru tebal)
        LinearLayout act = new LinearLayout(this);
        act.setBackground(new Gloss(0xFFFBFBFB, 0xFFEFEFEF, 0xFFE4E4E4, 0xFFD6D6D6, 0xFFBBBBBB, null));
        int[] ai = {IconView.MAIL, IconView.HEART, IconView.LISTADD, IconView.FLAG};
        int[] ac = {0xFF3366CC, 0xFFCC0000, 0xFF667799, 0xFF4C9A2A};
        String[] an = {"Share", "Favorite", "Playlists", "Flag"};
        for (int i = 0; i < an.length; i++) {
            final int idx = i;
            if (i > 0) {
                View sep = new View(this);
                sep.setBackgroundColor(0xFFBBBBBB);
                act.addView(sep, new LinearLayout.LayoutParams(1, MATCH));
            }
            LinearLayout cell = new LinearLayout(this);
            cell.setGravity(Gravity.CENTER);
            cell.setFocusable(true);
            cell.setPadding(dp(4), dp(8), dp(4), dp(8));
            IconView iv = new IconView(this, ai[i], ac[i]);
            iv.setFocusable(false);
            cell.addView(iv, new LinearLayout.LayoutParams(dp(30), dp(26)));
            cell.addView(U.tv(this, an[i], 14, 0xFF0033CC, true));
            cell.setOnClickListener(v -> {
                if (idx == 0) shareVideo();
                else toast("Memerlukan login (belum didukung)");
            });
            act.addView(cell, new LinearLayout.LayoutParams(0, WRAP, 1f));
        }
        l.addView(act, new LinearLayout.LayoutParams(MATCH, WRAP));

        // Email | MySpace | Facebook | more share options
        LinearLayout share = new LinearLayout(this);
        share.setGravity(Gravity.CENTER_VERTICAL);
        share.setBackground(U.stroke(Color.WHITE, 0xFFD0D0D0, 0, this));
        share.setPadding(dp(6), dp(6), dp(6), dp(6));
        String[] sn = {"Email", "MySpace", "Facebook", "more share options"};
        for (int i = 0; i < sn.length; i++) {
            TextView t = U.tv(this, sn[i], 11, 0xFF0033CC, false);
            t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
            t.setFocusable(true);
            t.setPadding(dp(8), dp(2), dp(8), dp(2));
            t.setOnClickListener(v -> shareVideo());
            share.addView(t);
        }
        l.addView(share, new LinearLayout.LayoutParams(MATCH, WRAP));
        TextView stx = U.tv(this, "", 11, 0xFF555555, false);
        stx.setGravity(Gravity.CENTER);
        stx.setPadding(0, dp(8), 0, dp(2));
        stx.setText(Html.fromHtml("Comments: <font color='#0033CC'><u>" + Fmt.full(commentCount)
                + "</u></font> &nbsp;&nbsp; <font color='#0033CC'><u>more stats...</u></font>"));
        l.addView(stx, new LinearLayout.LayoutParams(MATCH, WRAP));

        // Commentary | Statistics & Info (dua tab sama lebar)
        LinearLayout strip = new LinearLayout(this);
        final TextView tc = U.tv(this, "Commentary", 13, Color.BLACK, true);
        final TextView ts = U.tv(this, "Statistics & Info", 13, 0xFF0033CC, true);
        TextView[] tabs = {tc, ts};
        for (TextView t : tabs) {
            t.setGravity(Gravity.CENTER);
            t.setFocusable(true);
            t.setPadding(dp(6), dp(8), dp(6), dp(8));
            t.setBackground(new Gloss(0xFFF7F7F7, 0xFFE8E8E8, 0xFFDCDCDC, 0xFFCDCDCD, 0xFFBBBBBB, Gloss.top(dp(4))));
            strip.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1f));
        }
        LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(MATCH, WRAP);
        stl.setMargins(0, dp(14), 0, 0);
        l.addView(strip, stl);
        commentsList = vbox();
        commentsList.setBackground(U.stroke(Color.WHITE, 0xFFBBBBBB, 0, this));
        commentsList.setPadding(dp(8), dp(6), dp(8), dp(6));
        l.addView(commentsList, new LinearLayout.LayoutParams(MATCH, WRAP));
        final TextView stats = U.tv(this, "Views: " + Fmt.full(views) + "\nRatings: " + Fmt.full(likes)
                + "\nComments: " + Fmt.full(commentCount) + "\nAdded: " + addedText(), 12, 0xFF333333, false);
        stats.setBackground(U.stroke(Color.WHITE, 0xFFBBBBBB, 0, this));
        stats.setPadding(dp(10), dp(8), dp(10), dp(8));
        stats.setVisibility(View.GONE);
        l.addView(stats, new LinearLayout.LayoutParams(MATCH, WRAP));
        tc.setOnClickListener(v -> { commentsList.setVisibility(View.VISIBLE); stats.setVisibility(View.GONE); tc.setTextColor(Color.BLACK); ts.setTextColor(0xFF0033CC); });
        ts.setOnClickListener(v -> { commentsList.setVisibility(View.GONE); stats.setVisibility(View.VISIBLE); ts.setTextColor(Color.BLACK); tc.setTextColor(0xFF0033CC); });

        // ---- kolom kanan ----
        LinearLayout wrap = vbox();
        wrap.setBackgroundColor(Color.WHITE);
        wrap.setPadding(dp(8), dp(6), dp(8), 0);
        LinearLayout box = vbox();
        box.setBackground(U.stroke(0xFFF1F1F1, 0xFFCCCCCC, 0, this));
        box.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout r1 = new LinearLayout(this);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        r1.addView(avatarFrame(44, false), new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout col = vbox();
        col.setPadding(dp(8), 0, 0, 0);
        TextView from = U.tv(this, "", 12, 0xFF666666, false);
        from.setText(Html.fromHtml("From: <b><font color='#0033CC'><u>" + TextUtils.htmlEncode(channel) + "</u></font></b>"));
        from.setFocusable(true);
        from.setOnClickListener(v -> openChannel());
        joinedTv = U.tv(this, "", 11, 0xFF666666, false);
        videosTv = U.tv(this, "", 11, 0xFF666666, false);
        col.addView(from);
        col.addView(joinedTv);
        col.addView(videosTv);
        r1.addView(col, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView subBtn = U.tv(this, "Subscribe", 12, Color.BLACK, true);
        subBtn.setGravity(Gravity.CENTER);
        subBtn.setFocusable(true);
        subBtn.setBackground(new Gloss(0xFFFCE48A, 0xFFF6C940, 0xFFF1B92A, 0xFFE9A90E, 0xFFC99A00, Gloss.all(dp(3))));
        subBtn.setOnClickListener(v -> toast("Berlangganan memerlukan login (belum didukung)"));
        r1.addView(subBtn, new LinearLayout.LayoutParams(dp(78), dp(28)));
        box.addView(r1);

        View hr = new View(this);
        hr.setBackgroundColor(0xFFD0D0D0);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(MATCH, 1);
        hl.setMargins(0, dp(8), 0, dp(6));
        box.addView(hr, hl);
        TextView added = U.tv(this, "", 11, 0xFF333333, false);
        added.setText(Html.fromHtml("Added: " + addedText() + " &nbsp;<font color='#0033CC'><small>(More Info)</small></font>"));
        box.addView(added);
        if (desc.length() > 0) {
            TextView d = U.tv(this, desc.replace('\n', ' '), 11, 0xFF333333, false);
            d.setMaxLines(2);
            d.setEllipsize(TextUtils.TruncateAt.END);
            d.setPadding(0, dp(4), 0, 0);
            box.addView(d);
        }
        if (category.length() > 0) {
            TextView cg = U.tv(this, "", 11, 0xFF666666, false);
            cg.setText(Html.fromHtml("Category &nbsp;<font color='#0033CC'><u>" + TextUtils.htmlEncode(Fmt.category(category)) + "</u></font>"));
            cg.setPadding(0, dp(6), 0, 0);
            box.addView(cg);
        }
        if (tags.length() > 0) {
            TextView tg = U.tv(this, "", 11, 0xFF666666, false);
            tg.setText(Html.fromHtml("Tags &nbsp;<font color='#0033CC'><u>" + TextUtils.htmlEncode(tags) + "</u></font>"));
            tg.setMaxLines(2);
            tg.setEllipsize(TextUtils.TruncateAt.END);
            tg.setPadding(0, dp(4), 0, 0);
            box.addView(tg);
        }
        TextView urlf = U.tv(this, "URL  http://www.youtube.com/watch?v=" + id, 10, 0xFF333333, false);
        urlf.setSingleLine(true);
        urlf.setEllipsize(TextUtils.TruncateAt.END);
        urlf.setBackground(U.stroke(Color.WHITE, 0xFF999999, 0, this));
        urlf.setPadding(dp(5), dp(4), dp(5), dp(4));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(MATCH, WRAP);
        ulp.setMargins(0, dp(8), 0, 0);
        box.addView(urlf, ulp);
        LinearLayout er = new LinearLayout(this);
        er.setGravity(Gravity.CENTER_VERTICAL);
        er.setPadding(0, dp(8), 0, dp(2));
        er.addView(U.tv(this, "Embed", 11, 0xFF666666, false));
        er.addView(spacerV());
        TextView cz = U.tv(this, "Customize", 10, 0xFF0033CC, false);
        cz.setPaintFlags(cz.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        er.addView(cz);
        box.addView(er);
        TextView ef = U.tv(this, embeddable
                ? "<object width=\"425\" height=\"344\"><param name=\"movie\" value=\"http://www.youtube.com/v/" + id + "\">"
                : "Embedding disabled by request", 10, 0xFF333333, false);
        ef.setSingleLine(true);
        ef.setEllipsize(TextUtils.TruncateAt.END);
        ef.setBackground(U.stroke(Color.WHITE, 0xFF999999, 0, this));
        ef.setPadding(dp(5), dp(4), dp(5), dp(4));
        box.addView(ef);
        TextView alt = U.tv(this, "Pemutar tidak jalan? Coba mode web", 11, 0xFF0033CC, true);
        alt.setPaintFlags(alt.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        alt.setPadding(0, dp(8), 0, 0);
        alt.setFocusable(true);
        alt.setOnClickListener(v -> loadWebPlayer());
        box.addView(alt);
        wrap.addView(box);
        LinearLayout more = secHeader(false, "More From: " + channel);
        more.setFocusable(true);
        more.setOnClickListener(v -> toast("Belum tersedia"));
        wrap.addView(more);
        relHeader = wrap;

        LinearLayout rel = secHeader(true, "Related Videos");
        rel.setBackgroundColor(Color.WHITE);
        rel.setPadding(dp(12), dp(4), dp(12), dp(6));
        IconView lg = new IconView(this, IconView.SUBS, 0xFF666666).big();
        lg.setFocusable(false);
        rel.addView(lg, new LinearLayout.LayoutParams(dp(16), dp(16)));
        relHeader2 = rel;
        return l;
    }

    // ================= 2010 mobile (Android 2.x), ukuran mengikuti desain 320dp =================

    private int sd(float base) { return U.dp(this, base * U.s2010(this)); }
    private float sf(float base) { return base * U.s2010(this); }

    private View hline(int color, int px) {
        View d = new View(this);
        d.setBackgroundColor(color);
        d.setLayoutParams(new LinearLayout.LayoutParams(MATCH, px));
        return d;
    }

    private void style2010Tab(TextView t, boolean sel) {
        t.setTextColor(sel ? Color.WHITE : 0xFF9A9A9A);
        t.setBackground(sel ? new Gloss(0xFF565656, 0xFF2C2C2C, 0xFF161616, 0xFF060606, 0xFF8A8A8A, Gloss.top(dp(5))) : null);
    }

    private View actionBar2010() {
        LinearLayout bar = new LinearLayout(this);
        int[] ic = {IconView.LIKE, IconView.DISLIKE, IconView.HEART, IconView.SHARE, IconView.FLAG};
        for (int i = 0; i < ic.length; i++) {
            final int idx = i;
            if (i > 0) {
                View sep = new View(this);
                sep.setBackgroundColor(0xFF000000);
                bar.addView(sep, new LinearLayout.LayoutParams(Math.max(1, dp(1)), MATCH));
            }
            FrameLayout cell = new FrameLayout(this);
            cell.setBackground(new Gloss(0xFF3E3E3E, 0xFF2B2B2B, 0xFF202020, 0xFF151515, 0, null));
            cell.setFocusable(true);
            IconView iv = new IconView(this, ic[i], 0xFF909090);
            iv.setFocusable(false);
            iv.setFilled(i != 3);
            cell.addView(iv, new FrameLayout.LayoutParams(sd(40), sd(40), Gravity.CENTER));
            cell.setOnClickListener(v -> {
                if (idx == 3) shareVideo();
                else toast("Memerlukan login (belum didukung)");
            });
            bar.addView(cell, new LinearLayout.LayoutParams(0, MATCH, 1f));
        }
        return bar;
    }

    private void build2010() {
        int sw = U.widthPx(this);
        int ph = Math.min(sw * 9 / 16, (int) (U.heightPx(this) * 0.4f));
        LinearLayout root = vbox();
        root.setBackgroundColor(Color.BLACK);

        LinearLayout t = U.titleBar2010(this,
                v -> toast("Upload belum tersedia"),
                v -> { MainActivity.pendingSearch = true; finish(); });
        FrameLayout hf = new FrameLayout(this);
        hf.addView(t, new FrameLayout.LayoutParams(MATCH, sd(50)));
        hf.setBackground(U.header2010Bg(this));
        LinearLayout hw = vbox();
        hw.setPadding(dp(2), dp(3), dp(2), 0);
        hw.addView(hf);
        root.addView(hw);

        root.addView(buildPlayer(ph), new LinearLayout.LayoutParams(MATCH, WRAP));
        root.addView(actionBar2010(), new LinearLayout.LayoutParams(MATCH, sd(41)));

        final View infoTab = info2010();
        relAdapter = new VideoAdapter(this, related, VideoAdapter.ROW2010, sw, 0, "Related");
        final ListView lv = relatedList(Color.BLACK);
        lv.setAdapter(relAdapter);
        View cmTab = comments2010();
        final View[] panes = {infoTab, lv, cmTab};
        final TextView[] tt = new TextView[3];
        String[] names = {"Info", "Related videos", "Comments"};
        LinearLayout strip = new LinearLayout(this);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            tt[i] = U.tv(this, names[i], sf(16), Color.WHITE, false);
            tt[i].setGravity(Gravity.CENTER);
            tt[i].setSingleLine(true);
            tt[i].setEllipsize(TextUtils.TruncateAt.END);
            tt[i].setPadding(dp(4), 0, dp(4), 0);
            tt[i].setFocusable(true);
            tt[i].setOnClickListener(v -> {
                for (int k = 0; k < 3; k++) {
                    panes[k].setVisibility(k == idx ? View.VISIBLE : View.GONE);
                    style2010Tab(tt[k], k == idx);
                }
            });
            strip.addView(tt[i], new LinearLayout.LayoutParams(0, sd(36), 1f));
        }
        root.addView(strip);
        root.addView(hline(0xFF666666, Math.max(1, dp(1))));
        FrameLayout content = new FrameLayout(this);
        for (View pane : panes) content.addView(pane, new FrameLayout.LayoutParams(MATCH, MATCH));
        for (int k = 0; k < 3; k++) {
            panes[k].setVisibility(k == 0 ? View.VISIBLE : View.GONE);
            style2010Tab(tt[k], k == 0);
        }
        root.addView(content, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        setContentView(root);
    }

    private TextView label2010(String bold) {
        TextView t = U.tv(this, bold, sf(16), Color.WHITE, true);
        t.setPadding(0, sd(14), 0, 0);
        return t;
    }

    private View info2010() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = vbox();
        l.setPadding(sd(6), sd(8), sd(6), sd(14));
        sv.addView(l);
        l.addView(U.tv(this, title, sf(18), Color.WHITE, true));
        TextView m1 = U.tv(this, agoText() + " \u2014 " + Fmt.full(views) + " views", sf(15), 0xFFBDBDBD, false);
        m1.setPadding(0, sd(3), 0, 0);
        l.addView(m1);
        l.addView(U.tv(this, likes + " likes", sf(15), 0xFFBDBDBD, false));

        TextView chBtn = U.tv(this, channel, sf(16), 0xFF222222, true);
        chBtn.setSingleLine(true);
        chBtn.setEllipsize(TextUtils.TruncateAt.END);
        chBtn.setGravity(Gravity.CENTER);
        chBtn.setFocusable(true);
        chBtn.setBackground(new Gloss(0xFFF5F5F5, 0xFFDCDCDC, 0xFFD0D0D0, 0xFFB6B6B6, 0xFF8C8C8C, Gloss.all(dp(3))));
        chBtn.setPadding(sd(12), sd(9), sd(12), sd(9));
        chBtn.setOnClickListener(v -> openChannel());
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(WRAP, WRAP);
        cp.setMargins(0, sd(12), 0, 0);
        l.addView(chBtn, cp);

        if (desc.length() > 0) {
            l.addView(label2010("Description"));
            TextView d = U.tv(this, desc, sf(15), Color.WHITE, false);
            d.setLinkTextColor(0xFF8FB4E3);
            Linkify.addLinks(d, Linkify.WEB_URLS);
            l.addView(d);
        }
        if (category.length() > 0) {
            l.addView(label2010("Category"));
            l.addView(U.tv(this, Fmt.category(category), sf(15), 0xFFBDBDBD, false));
        }
        if (tags.length() > 0) {
            l.addView(label2010("Tags"));
            l.addView(U.tv(this, tags, sf(15), 0xFFBDBDBD, false));
        }
        TextView alt = U.tv(this, "Pemutar tidak jalan? Coba mode web", sf(14), 0xFF8FB4E3, false);
        alt.setPadding(0, sd(16), 0, 0);
        alt.setFocusable(true);
        alt.setOnClickListener(v -> loadWebPlayer());
        l.addView(alt);
        return sv;
    }

    private View comments2010() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = vbox();
        l.setPadding(sd(8), sd(8), sd(8), sd(8));
        sv.addView(l);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView in = U.tv(this, "Respond to this video...", sf(16), 0xFF8A8A8A, false);
        in.setBackground(U.stroke(0xFFF2F2F2, 0xFF9A9A9A, 1, this));
        in.setGravity(Gravity.CENTER_VERTICAL);
        in.setPadding(sd(10), 0, sd(10), 0);
        in.setFocusable(true);
        in.setOnClickListener(v -> toast("Komentar memerlukan login (belum didukung)"));
        row.addView(in, new LinearLayout.LayoutParams(0, sd(40), 1f));
        TextView post = U.tv(this, "Post", sf(16), 0xFF222222, false);
        post.setGravity(Gravity.CENTER);
        post.setFocusable(true);
        post.setBackground(new Gloss(0xFFF0F0F0, 0xFFD8D8D8, 0xFFCDCDCD, 0xFFB2B2B2, 0xFF8C8C8C, Gloss.all(dp(2))));
        post.setOnClickListener(v -> toast("Komentar memerlukan login (belum didukung)"));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(sd(60), sd(40));
        pl.setMargins(sd(8), 0, 0, 0);
        row.addView(post, pl);
        l.addView(row);
        commentsList = vbox();
        commentsList.setPadding(0, sd(10), 0, 0);
        l.addView(commentsList);
        return sv;
    }

    private void addComment2010(Api.Comment c) {
        LinearLayout e = vbox();
        e.setPadding(0, sd(8), 0, sd(8));
        e.addView(U.tv(this, c.author, sf(16), Color.WHITE, true));
        TextView tx = U.tv(this, c.text, sf(15), Color.WHITE, false);
        e.addView(tx);
        e.addView(U.tv(this, Fmt.ago(c.published, true), sf(13), 0xFF9A9A9A, false));
        commentsList.addView(e);
        commentsList.addView(hline(0xFF333333, Math.max(1, dp(1))));
    }

    // ================= data tambahan =================

    private void loadExtras() {
        Prefs p = new Prefs(this);
        if (!Source.ready(p)) return;
        final boolean key = Source.useKey(p);
        final String apiKey = p.apiKey();
        final String hl = mode == Prefs.MODERN ? "id" : "en";
        final Video cur = new Video();
        cur.id = id;
        cur.title = title;
        final Prefs fp = p;

        Http.<List<Video>>async(() -> Source.related(fp, hl, cur), (r, e) -> {
            if (isFinishing() || e != null || r == null) return;
            related.clear();
            for (Video v : r) if (!v.id.equals(id)) related.add(v);
            if (mode == Prefs.MODERN) Avatars.apply(related);
            relAdapter.notifyDataSetChanged();
            if (mode == Prefs.MODERN && key) {
                Avatars.fill(apiKey, related, () -> relAdapter.notifyDataSetChanged());
            }
        });

        if (!key) {
            String na = "Komentar tidak tersedia di mode tanpa API key.";
            if (mode == Prefs.MOBILE2010 && commentsList != null) {
                commentsList.addView(U.tv(this, na, sf(15), 0xFF9A9A9A, false));
            } else if (mode == Prefs.RETRO2008 && commentsList != null) {
                commentsList.addView(U.tv(this, na, 12, 0xFF666666, false));
            }
            return;
        }

        if (channelId.length() > 0) {
            Http.<Map<String, Api.Channel>>async(() -> Api.channels(apiKey, Collections.singletonList(channelId)), (r, e) -> {
                if (isFinishing() || e != null || r == null) return;
                Api.Channel c = r.get(channelId);
                if (c == null) return;
                handle = c.handle.length() > 0 ? c.handle : c.title;
                if (c.avatar.length() > 0 && chAvatar != null) {
                    chAvatar.setVisibility(View.VISIBLE);
                    ImageLoader.load(chAvatar, c.avatar);
                    avatarUrl = c.avatar;
                }
                if (joinedTv != null) joinedTv.setText("Joined: " + Fmt.ago(c.published, true));
                if (videosTv != null) videosTv.setText("Videos: " + Fmt.full(c.videos));
                updateMeta();
            });
        }

        final int max = mode == Prefs.MODERN ? 1 : 10;
        Http.<List<Api.Comment>>async(() -> Api.comments(apiKey, id, max), (r, e) -> {
            if (isFinishing() || e != null || r == null || r.isEmpty()) return;
            if (mode == Prefs.MODERN) {
                commentCard.setVisibility(View.VISIBLE);
                commentCountTv.setText(commentCount > 0 ? Fmt.compact(commentCount) : "");
                commentTv.setText(r.get(0).text);
                ImageLoader.load(cmAvatar, r.get(0).avatar);
            } else if (mode == Prefs.MOBILE2010) {
                for (Api.Comment c : r) addComment2010(c);
            } else {
                for (Api.Comment c : r) {
                    TextView t = U.tv(this, "", 12, 0xFF333333, false);
                    t.setText(Html.fromHtml("<b><font color='#0033CC'>" + TextUtils.htmlEncode(c.author)
                            + "</font></b><br/>" + TextUtils.htmlEncode(c.text).replace("\n", "<br/>")));
                    t.setPadding(0, dp(6), 0, dp(6));
                    commentsList.addView(t);
                }
            }
        });
    }

    // ================= siklus hidup =================

    @Override public void onBackPressed() {
        if (fullscreen) { toggleFull(); return; }
        if (customView != null) { chrome.onHideCustomView(); return; }
        super.onBackPressed();
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(pollTask);
        if (wv != null) wv.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if ((webMode || embedActive) && controls != null) handler.postDelayed(pollTask, 1000);
        if (wv != null) wv.onResume();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (wv != null) {
            ViewGroup parent = (ViewGroup) wv.getParent();
            if (parent != null) parent.removeView(wv);
            wv.destroy();
            wv = null;
        }
        super.onDestroy();
    }
}
