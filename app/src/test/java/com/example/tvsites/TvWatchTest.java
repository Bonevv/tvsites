package com.example.tvsites;

import static org.junit.Assert.*;

import android.net.Uri;
import android.os.Looper;
import android.view.*;
import android.webkit.*;
import android.widget.TextView;
import java.io.IOException;
import java.net.*;
import java.time.Duration;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowWebView;

/** Гледане на канал през страницата на сайта: плеърът на сайта, презареждане, причина и копчета. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {21, 28}, qualifiers = "w960dp-h540dp-land-television-xhdpi")
public class TvWatchTest {
    private ProxySelector before;
    private ActivityController<MainActivity> app;

    @Before public void withoutNetwork() {
        before = ProxySelector.getDefault();
        ProxySelector.setDefault(new ProxySelector() {
            @Override public List<Proxy> select(URI uri) { return Collections.singletonList(new Proxy(Proxy.Type.HTTP, new InetSocketAddress("127.0.0.1", 9))); }
            @Override public void connectFailed(URI uri, SocketAddress address, IOException e) {}
        });
    }

    @After public void close() {
        if (app != null) app.pause().stop().destroy();
        ProxySelector.setDefault(before);
    }

    // own: 0 = приложението решава, 1 = винаги плеърът на сайта.
    private void watch(int own) {
        String site = "{\"a\":\"one.test\",\"p\":\"https://one.test/channel\",\"u\":\"\",\"m\":\"\",\"w\":" + own + "}";
        RuntimeEnvironment.getApplication().getSharedPreferences("tvsites", 0).edit()
                .putString("tvchans", "[{\"i\":\"one\",\"n\":\"Пробен канал\",\"t\":5,\"s\":[" + site + "]}]").putString("tvlast", "one").commit();
        app = Robolectric.buildActivity(MainActivity.class).setup();
        idle(500);
        window().findFocus().performClick();
        idle(300);
    }

    private View window() { return app.get().getWindow().getDecorView(); }

    private static void idle(int milliseconds) { Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(milliseconds)); }

    private static <T extends View> T find(View view, Class<T> type) {
        if (type.isInstance(view)) return type.cast(view);
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            T found = find(((ViewGroup) view).getChildAt(i), type);
            if (found != null) return found;
        }
        return null;
    }

    private static View named(View view, String type) {
        if (view.getClass().getSimpleName().equals(type)) return view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            View found = named(((ViewGroup) view).getChildAt(i), type);
            if (found != null) return found;
        }
        return null;
    }

    private WebView page() { return find(window(), WebView.class); }

    private ShadowWebView shadow() { return Shadows.shadowOf(page()); }

    private boolean shown(String part) {
        ArrayList<View> found = new ArrayList<>();
        window().findViewsWithText(found, part, View.FIND_VIEWS_WITH_TEXT);
        for (View view : found) if (view instanceof TextView && view.isShown()) return true;
        return false;
    }

    private void press(int key) {
        app.get().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        app.get().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        idle(300);
    }

    // Плеърът на сайта показва картина толкова секунди.
    private void playFor(int seconds) {
        for (int i = 0; i < seconds; i++) {
            shadow().getWebChromeClient().onConsoleMessage(new ConsoleMessage(TvSitePlayer.PREFIX
                    + "{\"state\":\"playing\",\"width\":960,\"height\":540,\"full\":true,\"frame\":\"tv\"}", "", 1, ConsoleMessage.MessageLevel.LOG));
            idle(1000);
        }
    }

    // Вместо плеър страницата показва само надпис.
    private void write(String words) {
        shadow().getWebChromeClient().onConsoleMessage(new ConsoleMessage(TvSitePlayer.PREFIX
                + "{\"state\":\"text\",\"text\":\"" + words + "\",\"frame\":\"tv\"}", "", 1, ConsoleMessage.MessageLevel.LOG));
    }

    private boolean stopped(String url) { return shadow().getWebViewClient().shouldInterceptRequest(page(), request(url)) != null; }

    private void refuse(String url, int code) {
        WebResourceRequest request = request(url);
        WebViewClient client = shadow().getWebViewClient();
        client.shouldInterceptRequest(page(), request);
        client.onReceivedHttpError(page(), request, new WebResourceResponse("text/plain", "utf-8", code, "Refused", new HashMap<>(), null));
    }

    private static WebResourceRequest request(String url) {
        return new WebResourceRequest() {
            @Override public Uri getUrl() { return Uri.parse(url); }
            @Override public boolean isForMainFrame() { return false; }
            @Override public boolean isRedirect() { return false; }
            @Override public boolean hasGesture() { return false; }
            @Override public String getMethod() { return "GET"; }
            @Override public Map<String, String> getRequestHeaders() { return new HashMap<>(); }
        };
    }

    @Test public void siteKeepsTheChannelInItsOwnPlayer() {
        watch(1);
        assertEquals("https://one.test/channel", shadow().getLastLoadedUrl());
        assertTrue(shown("Отварям плеъра на one.test"));
        playFor(4);
        assertTrue(shown("Каналът върви в плеъра на сайта"));
        assertFalse(shown("Отварям плеъра"));
        assertEquals(View.GONE, find(window(), SurfaceView.class).getVisibility());
        assertTrue(page().isShown());
        // OK показва бутоните, а паузата отива при плеъра на сайта.
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertTrue(shown("плеърът на сайта"));
        press(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        assertTrue(shadow().getLastEvaluatedJavascript().contains("\"pause\",\"tv\""));
        idle(60000);
        assertEquals("паузата не е спиране", 0, shadow().getReloadInvocations());
        press(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        assertTrue(shadow().getLastEvaluatedJavascript().contains("\"play\",\"tv\""));
    }

    @Test public void stoppedPageIsReloadedOnceAndContinues() {
        watch(1);
        playFor(20);
        idle(22000);
        assertTrue(shown("Сайтът зарежда"));
        assertEquals("сайтът първо се изчаква", 0, shadow().getReloadInvocations());
        idle(16000);
        assertEquals(1, shadow().getReloadInvocations());
        assertTrue(shown("Отварям го отново"));
        playFor(6);
        assertFalse(shown("Отварям го отново"));
        assertEquals(1, shadow().getReloadInvocations());
    }

    @Config(sdk = 28) // Android 5 не съобщава отказите на страницата
    @Test public void refusalIsExplainedAndOkTriesAgain() {
        watch(0);
        assertTrue(shown("Търся канала в one.test"));
        for (int i = 0; i < 3; i++) { refuse("https://cdn.test/live/index.m3u8", 403); idle(900); }
        idle(20000);
        assertTrue(shown("отказва потока (код 403)"));
        assertTrue(shown("one.test  ·  отказа (403)"));
        assertTrue(shown("OK  Опитай пак"));
        assertNull("страницата е затворена", page());
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse(shown("отказва потока"));
        assertTrue(shown("Търся канала в one.test"));
        assertNotNull(page());
    }

    @Test public void silentPageSaysSoAndLeftOpensTheSite() {
        watch(0);
        idle(90000);
        assertTrue(shown("плеърът ѝ не пусна канала"));
        press(KeyEvent.KEYCODE_DPAD_LEFT);
        assertNotNull(page());
        assertEquals("https://one.test/channel", shadow().getLastLoadedUrl());
        assertTrue(shown("Презареди"));
        // Копчето „Филтър“ пуска рекламите само на този сайт и това се помни.
        String advert = "https://pagead2.googlesyndication.com/ads.js";
        assertTrue(stopped(advert));
        clickable(label(window(), "Филтър")).performClick();
        idle(300);
        assertFalse(stopped(advert));
        assertEquals(1, shadow().getReloadInvocations());
        assertTrue(app.get().getSharedPreferences("tvsites", 0).getStringSet("rawHosts", null).contains("one.test"));
        clickable(label(window(), "Филтър: спрян")).performClick();
        idle(300);
        assertTrue(stopped(advert));
    }

    @Test public void textInsteadOfThePlayerIsShownWithoutWaiting() {
        watch(0);
        write("ТВ каналът е премахнат!");
        idle(3000);
        assertTrue(shown("Търся канала в one.test"));
        idle(4000);
        assertTrue(shown("пише: „ТВ каналът е премахнат!“"));
        assertTrue(shown("one.test  ·  отказа"));
        assertNull("страницата е затворена", page());
    }

    @Test public void playerThatWaitsForItsAdvertsGetsThePageWithoutTheFilter() {
        String advert = "https://pagead2.googlesyndication.com/ads.js";
        watch(1);
        assertTrue(stopped(advert));
        idle(13000);
        assertTrue(shown("Отварям плеъра на one.test"));
        idle(4000);
        assertTrue(shown("без филтъра за реклами"));
        assertFalse(stopped(advert));
        playFor(4);
        assertTrue(shown("с неговите реклами"));
        assertTrue(app.get().getSharedPreferences("tvsites", 0).contains("tvraw:one.test"));
        // Следващия път страницата се отваря направо така, а другите сайтове остават с филтъра.
        press(KeyEvent.KEYCODE_DPAD_LEFT);
        assertTrue(stopped(advert));
        press(KeyEvent.KEYCODE_DPAD_LEFT);
        assertFalse(stopped(advert));
    }

    @Test public void pointerReachesTheButtonsOfThePage() {
        watch(1);
        playFor(4);
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        clickable(label(window(), "Още")).performClick();
        idle(300);
        clickable(label(dialog(), "Курсор")).performClick();
        idle(300);
        View cursor = named(window(), "CursorView");
        assertTrue(cursor.isShown());
        float x = cursor.getX();
        assertTrue("започва от средата на картината", x > window().getWidth() / 3f);
        playFor(6);
        press(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(cursor.getX() > x);
        assertFalse("стрелката движи курсора, не сменя сайта", shown("Отварям плеъра"));
        assertFalse(find(window(), SurfaceView.class).isShown());
        press(KeyEvent.KEYCODE_BACK);
        assertFalse(cursor.isShown());
        playFor(2);
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertTrue("каналът продължава", shown("плеърът на сайта"));
        assertEquals(0, shadow().getReloadInvocations());
    }

    private View dialog() { return org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView(); }

    private static TextView label(View in, String exact) {
        ArrayList<View> found = new ArrayList<>();
        in.findViewsWithText(found, exact, View.FIND_VIEWS_WITH_TEXT);
        for (View view : found) if (view instanceof TextView && exact.contentEquals(((TextView) view).getText())) return (TextView) view;
        return null;
    }

    private static View clickable(View view) {
        while (!view.isClickable()) view = (View) view.getParent();
        return view;
    }

    @Test public void menusOfferTheOtherPlayerAndRememberTheChoice() {
        watch(1);
        playFor(4);
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        clickable(label(window(), "Потоци")).performClick();
        idle(300);
        assertNotNull(label(dialog(), "▶   Плеърът на сайта"));
        assertNotNull(label(dialog(), "Възпроизвежда се"));
        clickable(label(dialog(), "▶   Плеърът на сайта")).performLongClick();
        idle(300);
        clickable(label(dialog(), "Когато нашият не може")).performClick();
        idle(1500);
        assertFalse(app.get().getSharedPreferences("tvsites", 0).getString("tvchans", "").contains("\"w\""));
        org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();
        playFor(2);
        clickable(label(window(), "Още")).performClick();
        idle(300);
        assertNotNull(label(dialog(), "Пауза"));
        clickable(label(dialog(), "Мини на нашия плеър")).performClick();
        idle(300);
        assertTrue(shown("Търся канала в one.test"));
    }

    @Test public void leftSwitchesBetweenThePlayers() {
        watch(0);
        press(KeyEvent.KEYCODE_DPAD_LEFT);
        assertTrue(shown("Отварям плеъра на one.test"));
        playFor(4);
        assertTrue(shown("Каналът върви в плеъра на сайта"));
        press(KeyEvent.KEYCODE_DPAD_LEFT);
        assertTrue(shown("Търся канала в one.test"));
        assertEquals(View.VISIBLE, find(window(), SurfaceView.class).getVisibility());
    }
}
