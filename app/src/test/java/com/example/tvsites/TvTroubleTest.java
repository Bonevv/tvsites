package com.example.tvsites;

import org.junit.Test;
import static org.junit.Assert.*;

public class TvTroubleTest {
    @Test public void refusalIsExplainedWithWhatToDo() {
        TvTrouble trouble = new TvTrouble();
        trouble.browser(120);
        trouble.site("a").streamCode = 503;
        TvTrouble.Site b = trouble.site("b");
        b.streamCode = 403;
        assertEquals("отказа (403)", b.word());
        assertTrue(trouble.text().contains("отказва потока (код 403)"));
        assertTrue(trouble.text().contains("друго устройство"));
    }

    @Test public void oldBrowserIsNamedOnlyWhenThePageOpensButDoesNotPlay() {
        TvTrouble trouble = new TvTrouble();
        trouble.browser(66);
        trouble.site("a");
        assertTrue(trouble.text().contains("версия 66"));
        trouble.reset();
        trouble.site("a").failed = true;
        assertTrue(trouble.text().contains("интернета"));
        trouble.reset();
        trouble.browser(131);
        trouble.site("a");
        assertFalse(trouble.text().contains("версия"));
    }

    @Test public void everySiteSaysItsOwnReason() {
        TvTrouble trouble = new TvTrouble();
        trouble.site("a").failed = true;
        trouble.site("b").streamCode = 404;
        trouble.site("c").pageCode = 404;
        trouble.site("d").parts = 4;
        trouble.site("e");
        trouble.site("g").net = "net::ERR_TIMED_OUT";
        assertEquals("няма връзка", trouble.site("g").word());
        assertEquals("не отговаря", trouble.site("a").word());
        assertEquals("няма поток", trouble.site("b").word());
        assertEquals("няма го", trouble.site("c").word());
        assertEquals("не тръгна", trouble.site("d").word());
        assertEquals("няма поток", trouble.site("e").word());
        assertNull(trouble.find("f"));
        assertSame(trouble.site("a"), trouble.find("a"));
    }

    @Test public void wordsOfTheSiteAreQuoted() {
        TvTrouble trouble = new TvTrouble();
        TvTrouble.Site site = trouble.site("one.test");
        assertFalse(site.closed());
        site.said = "ТВ каналът е премахнат!";
        assertTrue(site.closed());
        assertEquals("отказа", site.word());
        assertTrue(trouble.text().startsWith("Сайтът one.test пише: „ТВ каналът е премахнат!“"));
        assertTrue(trouble.text().contains("временно"));
    }

    @Test public void browserVersionComesFromItsName() {
        assertEquals(66, TvTrouble.version("Mozilla/5.0 (Linux; Android 9; Box; wv) Version/4.0 Chrome/66.0.3359.158 Mobile Safari/537.36"));
        assertEquals(131, TvTrouble.version("Chrome/131.0.0.0"));
        assertEquals(0, TvTrouble.version("Dalvik/2.1.0"));
        assertEquals(0, TvTrouble.version(null));
    }
}
