package com.example.tvsites;

import java.util.ArrayList;
import java.util.List;

/** Защо каналът не тръгна: какво се случи във всеки сайт, казано с прости думи. */
final class TvTrouble {
    static final int OLD_BROWSER = 89; // плеърите на сайтовете са от модули („importmap“), които по-старите не познават

    static final class Site {
        final String name;
        boolean failed;     // сайтът не се отвори
        int pageCode;       // код на страницата (0 = няма)
        int streamCode;     // код, с който е отказан потокът (0 = няма отказ)
        int lists, parts;   // заявени списъци и парчета видео
        boolean script;     // скрипт на страницата не се изпълни
        String net = "";    // потокът е на адрес, до който няма връзка
        String said = "";   // какво пише страницата вместо плеър
        boolean raw;        // пробвана е и без филтъра за реклами

        Site(String name) { this.name = name; }

        boolean refused() { return streamCode == 401 || streamCode == 403 || streamCode == 410 || streamCode == 429 || streamCode == 451; }

        /** Няма смисъл страницата да се отваря пак. */
        boolean closed() { return failed || pageCode >= 400 || refused() || !said.isEmpty(); }

        /** Кратко за етикета на сайта. */
        String word() {
            if (failed) return "не отговаря";
            if (pageCode >= 400) return pageCode == 404 ? "няма го" : "отказа (" + pageCode + ")";
            if (!said.isEmpty()) return "отказа";
            if (streamCode >= 400) return streamCode == 404 ? "няма поток" : "отказа (" + streamCode + ")";
            if (!net.isEmpty()) return "няма връзка";
            return parts + lists > 0 ? "не тръгна" : "няма поток";
        }
    }

    private final List<Site> sites = new ArrayList<>();
    private int browser;

    void reset() { sites.clear(); }

    void browser(int version) { if (version > 0) browser = version; }

    Site site(String name) {
        for (Site s : sites) if (s.name.equals(name)) return s;
        Site s = new Site(name);
        sites.add(s);
        return s;
    }

    Site find(String name) {
        for (Site s : sites) if (s.name.equals(name)) return s;
        return null;
    }

    /** Най-вероятната причина и какво да се направи. */
    String text() {
        Site refused = null, busy = null, missing = null, page = null, far = null;
        int failed = 0, silent = 0;
        boolean script = false, flowing = false;
        String said = "";
        for (Site s : sites) {
            if (s.failed) failed++;
            else if (!s.said.isEmpty()) said = "Сайтът " + s.name + " пише: „" + s.said + "“";
            else if (s.refused()) refused = s;
            else if (s.streamCode >= 500) busy = s;
            else if (s.streamCode >= 400) missing = s;
            else if (s.pageCode >= 400) page = s;
            else if (!s.net.isEmpty()) far = s;
            else if (s.parts > 0) flowing = true;
            else silent++;
            script |= s.script;
        }
        if (!sites.isEmpty() && failed == sites.size()) return "Сайтовете не се отварят. Провери интернета на устройството.";
        if (refused != null) return "Сайтът отказва потока (код " + refused.streamCode + ").\nАко каналът върви сега и на друго устройство вкъщи, спри го там и опитай пак.";
        if (browser > 0 && browser < OLD_BROWSER && (script || silent > 0 || flowing))
            return "Вграденият браузър на устройството е стар (версия " + browser + ") и плеърът на сайта не тръгва в него.\nОбнови „Android System WebView“ от Google Play.";
        if (busy != null) return "Сайтът е претоварен (код " + busy.streamCode + "). Опитай след малко.";
        if (flowing) return "Потокът идва, но картината не тръгва. Опитай друг сайт с →.";
        if (far != null) return "Страницата се отвори, но сървърът с видеото не отговаря (" + far.net + ").";
        // Един и същ канал ту има плеър, ту е „премахнат“: надписът не значи, че го няма завинаги.
        if (!said.isEmpty()) return said + "\nЧесто е временно: опитай пак след няколко минути.";
        if (missing != null) return "В момента каналът не се излъчва в този сайт (код " + missing.streamCode + ").";
        if (page != null) return "Сайтът не дава страницата на канала (код " + page.pageCode + ").";
        return "Страницата на сайта се отвори, но плеърът ѝ не пусна канала.";
    }

    /** Версията на вградения браузър от името, с което се представя (0 = непозната). */
    static int version(String userAgent) {
        int at = userAgent == null ? -1 : userAgent.indexOf("Chrome/");
        if (at < 0) return 0;
        int value = 0;
        for (int i = at + 7; i < userAgent.length() && Character.isDigit(userAgent.charAt(i)); i++) value = value * 10 + userAgent.charAt(i) - '0';
        return value;
    }
}
