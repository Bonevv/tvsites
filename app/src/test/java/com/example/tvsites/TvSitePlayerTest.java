package com.example.tvsites;

import android.app.Activity;
import android.webkit.WebView;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {21, 28})
public class TvSitePlayerTest {
    private Activity activity;
    private WebView web;
    private TvSitePlayer player;

    @Before public void open() {
        activity = Robolectric.buildActivity(Activity.class).setup().get();
        web = new WebView(activity);
        player = new TvSitePlayer(web);
        player.attach();
    }

    @After public void close() {
        player.close();
        web.destroy();
        activity.finish();
    }

    private String said(String frame, String state, int width, int height, boolean full) {
        return TvSitePlayer.PREFIX + "{\"state\":\"" + state + "\",\"width\":" + width + ",\"height\":" + height + ",\"full\":" + full + ",\"frame\":\"" + frame + "\"}";
    }

    private String lastScript() { return Shadows.shadowOf(web).getLastEvaluatedJavascript(); }

    @Test public void pictureInAnyFrameCountsButSmallAdvertsDoNot() {
        assertFalse(player.console("друго съобщение", 1000));
        assertTrue(player.console(said("ad", "playing", 300, 250, false), 1000));
        assertFalse(player.playing(1000));
        player.console(said("tv", "waiting", 960, 540, false), 2000);
        assertFalse(player.playing(2000));
        player.console(said("tv", "playing", 960, 540, false), 3000);
        assertTrue(player.playing(3000));
        assertTrue(player.playing(8000));
        assertFalse(player.playing(13000));
    }

    @Test public void oldBrowserIsJudgedByTheVideoTheSiteAsksFor() {
        for (int i = 0; i < 3; i++) player.requested("https://cdn.test/live/part" + i + ".ts?token=1", 1000 + i);
        assertTrue(player.playing(11000));
        assertTrue(player.channel(11000));
        player.refused("https://cdn.test/live/index.m3u8", 403, "", 12000);
        assertFalse(player.playing(13000));
        assertEquals(403, player.code());
        // Щом помощникът види самия плеър, заявките вече не се гледат.
        player.requested("https://cdn.test/live/part4.ts", 23000);
        assertTrue(player.playing(23500));
        player.console(said("tv", "waiting", 960, 540, false), 23600);
        assertFalse(player.playing(23700));
    }

    @Test public void siteThatOnlyRefusesIsLeftEarly() {
        for (int i = 0; i < 3; i++) {
            player.requested("https://cdn.test/index.m3u8", 1000 + i);
            assertFalse(player.hopeless(9000));
            player.refused("https://cdn.test/index.m3u8", 403, "", 1000 + i);
        }
        assertFalse(player.hopeless(3000)); // сайтът може да мине на резервния си поток
        assertTrue(player.hopeless(6100));
        player.requested("https://backup.test/index.m3u8", 6200);
        player.requested("https://backup.test/1.ts", 6300);
        assertFalse(player.hopeless(6400));
    }

    @Test public void advertBeforeTheChannelIsNotTheChannel() {
        String advert = TvSitePlayer.PREFIX + "{\"state\":\"playing\",\"width\":960,\"height\":540,\"file\":true,\"frame\":\"tv\"}";
        player.console(advert, 1000);
        assertTrue(player.playing(1500));
        assertFalse(player.channel(1500));
        player.console(said("tv", "playing", 960, 540, false), 2000);
        assertTrue(player.channel(2500));
    }

    private static String text(String words) { return TvSitePlayer.PREFIX + "{\"state\":\"text\",\"text\":\"" + words + "\",\"frame\":\"tv\"}"; }

    @Test public void textInsteadOfThePlayerMeansNoChannel() {
        player.console(text("ТВ каналът е премахнат!"), 1000);
        assertFalse("плеърът може да се появи след надписа", player.gone(4000));
        assertTrue(player.gone(5000));
        assertEquals("ТВ каналът е премахнат!", player.said());
        player.console(said("tv", "playing", 960, 540, false), 6000);
        assertFalse(player.gone(9000));
        player.console(text("Грешен линк !"), 20000); // след презареждане на страницата
        assertTrue(player.gone(24000));
    }

    @Test public void otherTextsOnThePageAreNotARefusal() {
        player.console(text("Чатът е офлайн"), 1000);
        player.console(text("Chat is offline"), 1000);
        player.console(text("Зареждане на канала…"), 1000);
        assertFalse(player.gone(20000));
        assertFalse(player.wantsAdverts());
        player.console(text("Моля, изключете AdBlock, за да гледате"), 2000);
        assertTrue(player.wantsAdverts());
        assertFalse(player.gone(20000));
    }

    @Test public void unreachableServerIsRememberedWithItsReason() {
        player.refused("https://cdn.test/index.m3u8", 0, "net::ERR_NAME_NOT_RESOLVED", 1000);
        assertEquals(0, player.code());
        assertEquals("net::ERR_NAME_NOT_RESOLVED", player.net());
    }

    @Test public void refusedPicturesAndScriptsOfThePageDoNotCount() {
        for (int i = 0; i < 5; i++) player.refused("https://site.test/ad" + i + ".js", 404, "", 1000);
        assertFalse(player.hopeless(9000));
        assertEquals(0, player.code());
    }

    @Test public void playerIsEnlargedAgainAfterThePageReloadsItself() {
        player.show();
        assertTrue(lastScript().contains("\"show\""));
        web.evaluateJavascript("0", null);
        player.console(said("tv", "playing", 960, 540, true), 1000);
        assertEquals("0", lastScript());
        player.console(said("new", "playing", 960, 540, false), 2000);
        assertTrue(lastScript().contains("\"show\""));
    }

    @Test public void pauseGoesToTheFrameWithThePicture() {
        assertFalse(player.pause(true));
        player.console(said("tv", "playing", 960, 540, true), 1000);
        player.console(said("ad", "paused", 300, 250, true), 1100);
        assertFalse(player.paused());
        assertTrue(player.pause(true));
        assertTrue(lastScript().contains("\"pause\",\"tv\""));
        player.console(said("tv", "paused", 960, 540, true), 1200);
        assertTrue(player.paused());
        player.pause(false);
        assertTrue(lastScript().contains("\"play\",\"tv\""));
    }

    @Test public void streamAddressesAreRecognised() {
        assertEquals(1, TvSitePlayer.kind("https://a.test/x/index.m3u8?t=1"));
        assertEquals(1, TvSitePlayer.kind("https://a.test/x/live.mpd"));
        assertEquals(2, TvSitePlayer.kind("https://a.test/x/12.ts?t=1"));
        assertEquals(2, TvSitePlayer.kind("https://a.test/x/12.m4s"));
        assertEquals(0, TvSitePlayer.kind("https://a.test/app.js?next=1.ts.map"));
        assertEquals(0, TvSitePlayer.kind("https://a.test/logo.png"));
    }
}
