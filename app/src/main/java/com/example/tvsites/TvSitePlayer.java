package com.example.tvsites;

import android.webkit.WebView;
import androidx.webkit.ScriptHandler;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Канал в плеъра на самия сайт. Страницата остава отворена и сама си взима потока, както в браузъра на
 * компютъра. Приложението само разпъва плеъра на цял екран и следи дали картината върви.
 */
final class TvSitePlayer {
    static final String PREFIX = "TVSITES_LIVE:";
    private static final long FRESH_MS = 9000;      // помощникът се обажда най-рядко на 3 секунди
    private static final int MIN_WIDTH = 320, MIN_HEIGHT = 170; // по-малките видеа са реклами
    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final Pattern ADVERTS = Pattern.compile("ad.?block|ublock|рекламн?.{0,40}(изключ|спр|разреш)|(изключ|спр|разреш).{0,40}реклам", FLAGS);
    private static final Pattern GONE = Pattern.compile("премахнат|грешен (линк|адрес)|не е намерен|не съществува|прекратен|недостъпен|"
            + "не се излъчва|не е наличен|removed|not found|unavailable|offline|forbidden|access denied|expired", FLAGS);
    // Само за канала или страницата му: „чатът е офлайн“ не е причина да се тръгне другаде.
    private static final Pattern ABOUT = Pattern.compile("канал|поток|линк|адрес|видео|излъчва|страниц|channel|stream|video|link|page|40[134]|forbidden|access denied", FLAGS);

    private static final class Frame {
        String state = "";
        int area;
        boolean file; // обикновен видео файл (реклама преди канала), а не поток на живо
    }

    private final WebView web;
    private final String helper;
    private final Map<String, Frame> frames = new HashMap<>();
    private ScriptHandler script;
    private boolean everyFrame, showing, closed;
    private long movedAt, saidAt;
    private String mainFrame = "", said = "";
    private boolean adverts;
    // Заявките на страницата идват от друга нишка.
    private int lists, parts, refusals, refusedCode;
    private long partAt, firstPartAt, refusedAt, firstRefusedAt;
    private String net = "";

    TvSitePlayer(WebView web) {
        this.web = web;
        helper = read(web);
    }

    /** Преди зареждането на страницата. */
    void attach() {
        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return;
            script = WebViewCompat.addDocumentStartJavaScript(web, helper, Collections.singleton("*"));
            everyFrame = true;
        } catch (RuntimeException ignored) {
            // стар браузър: помощникът се пуска след зареждането
        }
    }

    /** Старите браузъри не пускат помощника сами. Повторното пускане не прави нищо. */
    void refresh() {
        if (!closed && !everyFrame) web.evaluateJavascript(helper, null);
    }

    /** Съобщение от страницата. false = не е за нас. */
    boolean console(String message, long now) {
        if (message == null || !message.startsWith(PREFIX)) return false;
        if (closed) return true;
        try {
            JSONObject data = new JSONObject(message.substring(PREFIX.length()));
            String id = data.optString("frame");
            int width = data.optInt("width"), height = data.optInt("height");
            if (data.optString("state").equals("text")) {
                String words = data.optString("text");
                if (ADVERTS.matcher(words).find()) adverts = true;
                else if (GONE.matcher(words).find() && ABOUT.matcher(words).find()) {
                    said = words.length() > 90 ? words.substring(0, 90) + "…" : words;
                    saidAt = now;
                }
                return true;
            }
            if (id.isEmpty() || !frames.containsKey(id) && frames.size() >= 16) return true;
            Frame f = frames.get(id);
            if (f == null) frames.put(id, f = new Frame());
            f.state = data.optString("state");
            f.file = data.optBoolean("file");
            f.area = width >= MIN_WIDTH && height >= MIN_HEIGHT ? width * height : 0;
            if (f.area > 0 && f.state.equals("playing")) {
                movedAt = now;
                mainFrame = id;
            }
            if (showing && !data.optBoolean("full")) command("show", ""); // страницата се е заредила наново
        } catch (JSONException ignored) {
            // чуждо съобщение
        }
        return true;
    }

    /** 1 = списък на потока, 2 = парче видео, 0 = друго. */
    static int kind(String url) {
        int end = url.length();
        for (char stop : new char[]{'?', '#'}) {
            int at = url.indexOf(stop);
            if (at >= 0) end = Math.min(end, at);
        }
        String all = url.toLowerCase(Locale.ROOT), path = all.substring(0, end);
        if (all.contains(".m3u8") || path.endsWith(".mpd")) return 1;
        for (String tail : new String[]{".ts", ".m4s", ".m4v", ".m4a", ".aac", ".cmfv"}) if (path.endsWith(tail)) return 2;
        return 0;
    }

    synchronized void requested(String url, long now) {
        int kind = kind(url);
        if (kind == 1) {
            lists++;
        } else if (kind == 2) {
            if (parts++ == 0) firstPartAt = now;
            partAt = now;
        }
    }

    /** Заявка за потока, която сайтът е отказал (code) или до която няма връзка (code = 0, network = защо). */
    synchronized void refused(String url, int code, String network, long now) {
        if (kind(url) == 0) return;
        if (refusals++ == 0) firstRefusedAt = now;
        if (code > 0) refusedCode = code;
        else net = network;
        refusedAt = now;
    }

    /** Върви ли картината в плеъра на сайта. */
    boolean playing(long now) {
        if (movedAt != 0 && now - movedAt < FRESH_MS) return true;
        for (Frame f : frames.values()) if (f.area > 0) return false; // плеърът се вижда и стои
        return flowing(now);
    }

    /** Върви самият канал, а не реклама преди него. */
    boolean channel(long now) {
        Frame main = frames.get(mainFrame);
        return playing(now) && (main == null || !main.file);
    }

    /** Плеърът е на пауза. */
    boolean paused() {
        Frame main = frames.get(mainFrame);
        return main != null && main.state.equals("paused");
    }

    // Помощникът не вижда плеъра (стар браузър и плеър в чужда рамка): съди се по това, което плеърът тегли.
    private synchronized boolean flowing(long now) {
        if (refusedAt != 0 && now - refusedAt < 10000) return false;
        return parts >= 3 && now - partAt < 15000 && (!everyFrame || now - firstPartAt > 8000);
    }

    /** Сайтът отказва всичко, което плеърът му иска: няма смисъл да се чака. */
    synchronized boolean hopeless(long now) {
        return movedAt == 0 && refusals >= 3 && refusals >= parts + lists - 1 && now - firstRefusedAt >= 5000;
    }

    /** Плеърът тегли видео, макар картината още да не е тръгнала. */
    synchronized boolean loading(long now) {
        return parts > 0 && now - partAt < 10000 && (refusedAt == 0 || now - refusedAt > 5000);
    }

    /** Вместо плеър страницата показва надпис, че канала го няма. Малко изчакване: плеърът може да се появи след него. */
    boolean gone(long now) {
        return saidAt > movedAt && now - saidAt >= 4000 && !loading(now);
    }

    /** Какво пише страницата вместо плеър. */
    String said() { return said; }

    /** Страницата иска филтърът за реклами да е изключен. */
    boolean wantsAdverts() { return adverts && movedAt == 0; }

    synchronized int code() { return refusedCode; }
    synchronized String net() { return net; }
    synchronized int lists() { return lists; }
    synchronized int parts() { return parts; }

    /** Плеърът на цял екран и със звук. */
    void show() {
        showing = true;
        refresh();
        command("show", "");
    }

    /** false = плеърът е в рамка, до която помощникът не стига. */
    boolean pause(boolean on) {
        if (mainFrame.isEmpty()) return false;
        command(on ? "pause" : "play", mainFrame);
        return true;
    }

    private void command(String name, String target) {
        if (closed) return;
        web.evaluateJavascript("if(window.__tvsitesLiveCommand)window.__tvsitesLiveCommand(" + JSONObject.quote(name) + "," + JSONObject.quote(target) + ");", null);
    }

    void close() {
        closed = true;
        frames.clear();
        if (script != null) try {
            script.remove();
        } catch (RuntimeException ignored) {
            // страницата вече е затворена
        }
        script = null;
    }

    private static String read(WebView web) {
        try (InputStream in = web.getContext().getAssets().open("tv-site-player.js"); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            for (int n; (n = in.read(buffer)) != -1; ) out.write(buffer, 0, n);
            return out.toString("UTF-8");
        } catch (IOException e) {
            return "";
        }
    }
}
