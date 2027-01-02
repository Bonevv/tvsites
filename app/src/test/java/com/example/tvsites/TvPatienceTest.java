package com.example.tvsites;

import org.junit.Test;
import static org.junit.Assert.*;

public class TvPatienceTest {
    private static final TvPatience.Trouble BUSY = TvPatience.Trouble.BUSY;

    // Пуска същия поток, докато сайтът отказва до момента until. Връща колко е чакано или STOP.
    private static long wait(TvPatience patience, TvPatience.Trouble trouble, boolean spare, long from, long until) {
        long now = from;
        while (true) {
            long in = patience.retryIn(trouble, spare, now);
            if (in == TvPatience.STOP) return TvPatience.STOP;
            now += in;
            if (now >= until) {
                patience.up(now);
                return now - from;
            }
        }
    }

    @Test public void shortRefusalOfTheSiteIsWaitedOutOnTheSameStream() {
        TvPatience patience = new TvPatience();
        patience.up(0);
        long waited = wait(patience, BUSY, false, 60000, 76000);
        assertTrue(waited >= 16000 && waited <= 21000);
    }

    @Test public void deadStreamIsLeftAfterTheLimitAndSoonerWhenAnotherIsReady() {
        TvPatience patience = new TvPatience();
        patience.up(0);
        assertEquals(TvPatience.STOP, wait(patience, BUSY, false, 60000, 60000 + TvPatience.LIMIT_MS + 6000));
        patience.reset();
        patience.up(0);
        assertEquals(TvPatience.STOP, wait(patience, BUSY, true, 60000, 60000 + TvPatience.LIMIT_SPARE_MS + 6000));
    }

    @Test public void expiredAddressIsNotWaitedFor() {
        TvPatience patience = new TvPatience();
        patience.up(0);
        assertEquals(700, patience.retryIn(TvPatience.Trouble.REFUSED, false, 60000));
        assertEquals(2500, patience.retryIn(TvPatience.Trouble.REFUSED, false, 61000));
        assertEquals(TvPatience.STOP, patience.retryIn(TvPatience.Trouble.REFUSED, false, 64000));
        patience.reset();
        assertEquals(TvPatience.STOP, wait(patience, TvPatience.Trouble.MISSING, false, 60000, 60000 + TvPatience.LIMIT_MISSING_MS + 3000));
    }

    @Test public void fallingBehindIsForgivenEveryTimeThePictureHasRunWell() {
        TvPatience patience = new TvPatience();
        for (int hour = 1; hour <= 12; hour++) {
            patience.up(hour * 3600000L);
            assertEquals(0, patience.retryIn(TvPatience.Trouble.BEHIND, false, hour * 3600000L + 1800000));
        }
    }

    @Test public void streamThatKeepsStoppingIsLeftEvenIfItStartsForAMoment() {
        TvPatience patience = new TvPatience();
        long now = 0;
        int stops = 0;
        patience.up(now);
        while (stops < 20) {
            now += 5000;
            if (wait(patience, BUSY, false, now, now + 9000) == TvPatience.STOP) break;
            now += 10000;
            stops++;
        }
        assertTrue("спирания: " + stops, stops >= 2 && stops <= 5);
    }

    @Test public void serverCodesAreRecognised() {
        assertEquals(TvPatience.Trouble.REFUSED, TvPatience.of(403));
        assertEquals(TvPatience.Trouble.REFUSED, TvPatience.of(410));
        assertEquals(TvPatience.Trouble.MISSING, TvPatience.of(404));
        for (int code : new int[]{0, 408, 429, 500, 502, 503, 504}) assertEquals(BUSY, TvPatience.of(code));
    }
}
