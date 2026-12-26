package com.example.tvsites;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class EpgGuideTest {
    private EpgGuide guide() throws Exception {
        String xml = "<tv><channel id='nova'><display-name>Nova HD</display-name></channel>"
            + "<programme channel='nova' start='20261101120000 +0000' stop='20261101123000 +0000'><title>Обедни новини</title></programme>"
            + "<programme channel='nova' start='20261101124000 +0000' stop='20261101130000 +0000'><title>След новините</title></programme></tv>";
        return EpgGuide.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)),
                Collections.singletonList("Nova"), EpgGuide.time("20261101110000 +0000"));
    }
    @Test public void currentEventMatchesAliasesAndQualitySuffixes() throws Exception {
        EpgGuide guide = guide(); long now = EpgGuide.time("20261101121000 +0000");
        assertEquals("Обедни новини", guide.current("Нова HD", now).title);
        assertSame(guide.current("Nova", now), guide.current("Nova TV", now));
    }
    @Test public void doesNotTreatFutureProgrammeAsCurrentDuringGap() throws Exception {
        EpgGuide guide = guide(); long now = EpgGuide.time("20261101123500 +0000");
        assertNull(guide.current("Nova", now));
        assertEquals("След новините", guide.forChannel("Nova", now).get(0).title);
    }
    @Test public void endBoundaryAndUnknownChannelsHaveNoCurrentEvent() throws Exception {
        EpgGuide guide = guide();
        assertNull(guide.current("Nova", EpgGuide.time("20261101123000 +0000")));
        assertNull(guide.current("Unknown", EpgGuide.time("20261101121000 +0000")));
        assertTrue(guide.forChannel("Nova", EpgGuide.time("20261101130000 +0000")).isEmpty());
    }

    private static final String DAY = "2026110";
    private static String programme(String channel, String from, String to, String title) {
        return "<programme channel='" + channel + "' start='" + DAY + from + "00 +0000' stop='" + DAY + to + "00 +0000'><title>" + title + "</title></programme>";
    }
    private static EpgGuide read(String bulgarian, String turkish, String... names) throws Exception {
        EpgGuide.Builder builder = new EpgGuide.Builder(java.util.Arrays.asList(names), EpgGuide.time("20261101110000 +0000"));
        builder.read(new ByteArrayInputStream(("<tv>" + bulgarian + "</tv>").getBytes(StandardCharsets.UTF_8)), false);
        if (turkish != null) builder.read(new ByteArrayInputStream(("<tv>" + turkish + "</tv>").getBytes(StandardCharsets.UTF_8)), true);
        return builder.build();
    }
    private static String titles(EpgGuide guide, String channel) {
        StringBuilder out = new StringBuilder();
        for (EpgGuide.Event e : guide.all(channel)) out.append(e.title).append('|');
        return out.toString();
    }

    @Test public void twoListingsOfOneChannelAreNeverMixed() throws Exception {
        EpgGuide guide = read("<channel id='a'><display-name>BG - NOVA</display-name></channel><channel id='b'><display-name>BG - Нова телевизия</display-name></channel>"
            + programme("a", "11200", "11300", "Новините на NOVA") + programme("a", "11300", "11500", "Филм") + programme("a", "11500", "11600", "Вечерно шоу")
            + programme("b", "11210", "11330", "Новини от друг списък") + programme("b", "11500", "11600", "Вечерно шоу") + programme("b", "11600", "11700", "Късни новини"), null, "Nova");
        assertEquals("Новините на NOVA|Филм|Вечерно шоу|Късни новини|", titles(guide, "Nova"));
    }
    @Test public void bulgarianListingComesFirstAndAnotherOneOnlyContinuesIt() throws Exception {
        EpgGuide guide = read("<channel id='en'><display-name>BG - BNT 3</display-name></channel><channel id='bg'><display-name>BG - БНТ</display-name></channel>"
            + programme("en", "11200", "11400", "Sports news") + programme("en", "11400", "11500", "Handball") + programme("en", "11500", "20900", "Ski jumping")
            + programme("bg", "11200", "11400", "Спортни новини") + programme("bg", "11400", "11500", "Хандбал"), null, "БНТ 3");
        assertEquals("Спортни новини|Хандбал|Ski jumping|", titles(guide, "БНТ 3"));
    }
    @Test public void overlapsInsideOneListingAreCutAndRepeatsAreJoined() throws Exception {
        EpgGuide guide = read("<channel id='a'><display-name>Duck TV</display-name></channel>"
            + programme("a", "11200", "11205", "Рибки") + programme("a", "11205", "11210", "Рибки") + programme("a", "11210", "11230", "Влакче") + programme("a", "11220", "11240", "Песнички"), null, "Duck TV");
        assertEquals("Рибки|Влакче|Песнички|", titles(guide, "Duck TV"));
        assertEquals(EpgGuide.time(DAY + "1122000"), guide.all("Duck TV").get(1).end);
    }
    @Test public void turkishFileIsUsedOnlyForTurkishChannels() throws Exception {
        String turkish = "<channel id='1'><display-name>TR - TRT Çocuk</display-name></channel><channel id='2'><display-name>TR - Discovery Channel</display-name></channel><channel id='3'><display-name>TR - NOW TV</display-name></channel>"
            + programme("1", "11200", "11300", "Ibi") + programme("2", "11200", "11300", "Evler") + programme("3", "11200", "11300", "Yeraltı");
        EpgGuide guide = read("<channel id='d'><display-name>BG - Discovery Channel</display-name></channel>" + programme("d", "11200", "11300", "Златотърсачи"), turkish, "TRT Cocuk", "Discovery Channel", "FOX TV (TR)");
        assertEquals("Ibi|", titles(guide, "TRT Cocuk"));
        assertEquals("Златотърсачи|", titles(guide, "Discovery Channel"));
        assertEquals("Yeraltı|", titles(guide, "FOX TV (TR)"));
        assertTrue(EpgGuide.wantsTurkish(java.util.Arrays.asList("bTV", "Kanal D")));
        assertFalse(EpgGuide.wantsTurkish(java.util.Arrays.asList("bTV", "Discovery Channel")));
    }
    @Test public void listingsOfAnotherCountryAreIgnored() throws Exception {
        EpgGuide guide = read("<channel id='MTV.bg'><display-name>BG - MTV</display-name></channel><channel id='v'><display-name>BG - The VoiceHD</display-name></channel>"
            + programme("MTV.bg", "11200", "11300", "Geordie Shore") + programme("v", "11200", "11300", "Музыка на канале."), null, "MTV", "The Voice");
        assertEquals(0, guide.channelCount());
    }
    @Test public void channelWithVeryShortProgrammesHasThemForTheWholeDay() throws Exception {
        StringBuilder xml = new StringBuilder("<channel id='a'><display-name>BG - bTV</display-name></channel>");
        for (int hour = 10; hour < 22; hour++) for (int part = 0; part < 6; part++)
            xml.append(programme("a", "1" + hour + part + "0", part < 5 ? "1" + hour + (part + 1) + "0" : "1" + (hour + 1) + "00", "Новини " + hour + " " + part));
        List<EpgGuide.Event> next = read(xml.toString(), null, "bTV").shortened(EpgGuide.time("20261101120000")).all("bTV");
        assertEquals("Новини 12 0", next.get(0).title); assertEquals("Новини 19 5", next.get(next.size() - 1).title);
    }
    @Test public void guideReachesThreeDaysAndSurvivesTheSmallFile() throws Exception {
        StringBuilder xml = new StringBuilder("<channel id='a'><display-name>BG - bTV</display-name></channel>");
        for (int day = 1; day <= 6; day++) for (int hour = 10; hour < 23; hour++) xml.append(programme("a", day + "" + hour + "00", day + "" + (hour + 1) + "00", "Предаване " + day + "\t" + hour));
        EpgGuide guide = read(xml.toString(), null, "bTV");
        assertEquals("Предаване 4 10", guide.all("bTV").get(guide.all("bTV").size() - 1).title);
        StringBuilder file = new StringBuilder(); guide.write(file);
        EpgGuide copy = EpgGuide.read(new java.io.BufferedReader(new java.io.StringReader(file.toString())));
        assertEquals(titles(guide, "bTV"), titles(copy, "bTV"));
        List<EpgGuide.Event> next = copy.shortened(EpgGuide.time("20261101130000")).all("bTV");
        assertEquals(12, next.size()); assertEquals("Предаване 1 13", next.get(0).title);
        assertEquals("Предаване 1 12", copy.next("bTV", EpgGuide.time("20261101113000")).title);
    }
    @Test public void longTitlesAreDividedIntoNameAndDescription() {
        assertArrayEquals(new String[]{"Пасажери", "Фантастика, САЩ, 2016. Режисьор: Мортън Тилдъм."}, EpgGuide.split("Пасажери - Фантастика, САЩ, 2016. Режисьор: Мортън Тилдъм.", ""));
        assertArrayEquals(new String[]{"Кабо", "Теленовела, еп.56"}, EpgGuide.split("Кабо - теленовела, еп.56", ""));
        assertArrayEquals(new String[]{"Рен - Монако", ""}, EpgGuide.split("Рен - Монако", ".."));
        assertArrayEquals(new String[]{"Бостън Селтикс - Маями Хийт", "Баскетбол от НБА 2026/2027"}, EpgGuide.split("Бостън Селтикс - Маями ХийтБаскетбол от НБА 2026/2027", ""));
        assertArrayEquals(new String[]{"Тайният свят на звуците, сез.1, еп.2", "За животните"}, EpgGuide.split("-", "Тайният свят на звуците S1 E2 За животните"));
        assertEquals("", EpgGuide.split("-", "")[0]);
    }
    @Test public void timesAreReadWithTheirOwnOffset() {
        assertEquals(1793534400000L, EpgGuide.time("20261101140000 +0200"));
        assertEquals(EpgGuide.time("20261101120000"), EpgGuide.time("20261101140000 +0200"));
        assertEquals(951825600000L, EpgGuide.time("20000229120000 Z"));
        assertEquals(0, EpgGuide.time("20261301120000")); assertEquals(0, EpgGuide.time("скоро")); assertEquals(0, EpgGuide.time(null));
    }
}
