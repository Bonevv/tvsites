package com.example.tvsites;

/**
 * Колко дълго се чака същият поток, след като картината е спряла.
 * Сайтовете често отказват за няколко секунди или закъсняват със списъка. Плеърът на самия сайт
 * изчаква и продължава; затова и нашият изчаква, вместо веднага да търси друг поток.
 */
final class TvPatience {
    /** Изостанал от живия край, отказан от сайта, липсва, временна пречка (мрежа, претоварен сайт). */
    enum Trouble { BEHIND, REFUSED, MISSING, BUSY }

    static final long STOP = -1;                 // стига толкова: време е за друг поток
    static final long LIMIT_MS = 40000;          // общо без картина, когато няма друг готов поток
    static final long LIMIT_SPARE_MS = 20000;    // когато има друг запазен поток
    static final long LIMIT_MISSING_MS = 12000;
    private static final long CALM_MS = 20000;   // толкова добра картина и старите спирания се забравят
    private static final int JUMPS = 3;
    private static final long[] WAIT = {1000, 2000, 3000, 4000, 5000};
    private static final long[] WAIT_REFUSED = {700, 2500};

    private long downAt, upAt, spent;
    private int tries, jumps, refusals;

    void reset() {
        downAt = upAt = spent = 0;
        tries = jumps = refusals = 0;
    }

    /** Картината върви. */
    void up(long now) {
        if (downAt != 0) spent += Math.max(0, now - downAt);
        downAt = 0;
        if (upAt == 0) upAt = now;
    }

    /** Картината спря (повторните съобщения за същото спиране не се броят). */
    void down(long now) {
        if (downAt != 0) return;
        if (upAt != 0 && now - upAt >= CALM_MS) reset();
        downAt = now;
        upAt = 0;
    }

    /** Колко време общо е стояла картината при сегашните проблеми. */
    long without(long now) {
        return spent + (downAt == 0 ? 0 : Math.max(0, now - downAt));
    }

    /** Колко още може да се чака, преди да се смени потокът. */
    long left(boolean spare, long now) {
        return Math.max(0, (spare ? LIMIT_SPARE_MS : LIMIT_MS) - without(now));
    }

    /** След колко милисекунди да се пусне пак същият поток, или STOP. */
    long retryIn(Trouble trouble, boolean spare, long now) {
        down(now);
        if (trouble == Trouble.REFUSED) return refusals < WAIT_REFUSED.length ? WAIT_REFUSED[refusals++] : STOP;
        if (trouble == Trouble.BEHIND && jumps < JUMPS) {
            jumps++;
            return 0;
        }
        long left = left(spare, now);
        if (trouble == Trouble.MISSING) left = Math.min(left, LIMIT_MISSING_MS - without(now));
        if (left <= 0) return STOP;
        return Math.min(WAIT[Math.min(tries++, WAIT.length - 1)], left);
    }

    /** Какво означава кодът на сървъра (0 = няма код: мрежа, време за чакане, повреден списък). */
    static Trouble of(int code) {
        if (code == 401 || code == 403 || code == 410 || code == 451) return Trouble.REFUSED;
        if (code == 404) return Trouble.MISSING;
        return Trouble.BUSY;
    }
}
