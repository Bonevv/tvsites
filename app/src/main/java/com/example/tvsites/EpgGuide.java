package com.example.tvsites;

import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;
import javax.xml.parsers.SAXParserFactory;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.util.*;
import java.util.regex.Pattern;

/** Upcoming programmes per channel: read from XMLTV files, kept on disk as small text files. */
final class EpgGuide {
    /** How far ahead the guide reaches. */
    static final long HORIZON = 72L * 60 * 60 * 1000;
    /** Enough for the home screen, the lists and the player: this many events per channel, and more where they are short. */
    static final int SHORT = 12;
    private static final long SHORT_TIME = 8L * 60 * 60 * 1000;
    private static final int LISTING_LIMIT = 2100, CHANNEL_LIMIT = 500, TITLE_LIMIT = 300, DESCRIPTION_LIMIT = 400;

    static final class Event {
        final long start, end;
        final String title, description, image;
        Event(long start, long end, String title, String description, String image) {
            this.start = start;
            this.end = end;
            this.title = title;
            this.description = description;
            this.image = image;
        }
    }

    // ---- channel names ----

    /** Different names of one and the same channel. Every pair was compared in the guide itself. */
    private static final Map<String, String> SAME = new HashMap<>();
    /** Channels whose programme comes from the Turkish file. Everything else in it is another country's version. */
    private static final Set<String> TURKISH = new HashSet<>(Arrays.asList(("trthaber habertürk cnntürk ntv sportstv trtspor "
            + "trtbelgesel trtcocuk trtmuzik powerturk trt1 atv kanald showtv startv nowtv minikago aspor beinsportshaber "
            + "beyaztv trt2 trtworld trtavaz trtturk ahaber haberglobal halktv tv8 kanal7 tgrthaber teve2 showtürk sözcütv tv100").split(" ")));
    static {
        for (String line : ("nova novatv нова нователевизия bunovatv|btv бтв|kinonova кинонова|novasport новаспорт bunovasport|"
                + "novanews нованюз|diema диема|diemafamily диемафемили|diemasport diemasport1|btvaction бтвекшън|btvcinema бтвсинема|"
                + "bnt3 bubnt3|bnt4 бнтсвят|hbo2 buhbo2|hbo3 buhbo3|evrokom еврокомнктв eurocom buevrokom|epicdrama buepicdrama|"
                + "agro agrotv buagrotv|bit bittv|ring ringbg buring|kanal3 kanal3канал3|bulgariaonair bulgariaonairtv българияонеър|"
                + "nationalgeographic nationalgeographicchannel natgeo bunatgeo|animalplanet buanimalplanet|bloomberg bubloomberg|"
                + "eurosport1 eurosport eurosport1bg|eurosport2 eurosport2bg|deutschewelle dw dwtv|viasatexplore viasatexplorer|"
                + "codefashion codefashiontv|codehealth codehealthtv|tlc tlcbg tlcbalkans|tv1000 viasattv1000|"
                + "starchannel foxtv fox|starlife foxlife|starcrime foxcrime|"
                + "habertürk habertürktv haberturk haberturktv|trtcocuk trtçocuk|trtmuzik trtmüzik|nowtv foxtvtr|beyaztv byeaztv").split("\\|")) {
            String[] names = line.split(" ");
            for (int i = 1; i < names.length; i++) SAME.put(names[i], names[0]);
        }
    }
    private static final Pattern PREFIX = Pattern.compile("^(?:bg|tr)\\s*[-:]\\s*"), SUFFIX = Pattern.compile("\\.(?:bg|tr)$"),
            QUALITY = Pattern.compile("(?:\\s|[-_])*(?:full\\s*hd|uhd|fhd|hd|sd|4k)$"), SIGNS = Pattern.compile("[^\\p{L}\\p{N}]"),
            CYRILLIC = Pattern.compile("[А-Яа-я]"), RUSSIAN = Pattern.compile("[ЫЭЁыэё]"), LETTER = Pattern.compile("[\\p{L}\\p{N}]");

    /** One key for all spellings of a channel. */
    static String key(String name) {
        String value = PREFIX.matcher(name.toLowerCase(Locale.ROOT)).replaceFirst("");
        value = QUALITY.matcher(SUFFIX.matcher(value).replaceFirst("")).replaceFirst("");
        value = SIGNS.matcher(value).replaceAll("");
        if (value.length() == 4 && value.startsWith("бнт") && value.charAt(3) >= '1' && value.charAt(3) <= '4') return "bnt" + value.charAt(3);
        String same = SAME.get(value);
        return same == null ? value : same;
    }

    /** The channel a listing of the guide belongs to, or null when the listing must not be used. */
    private static String listing(String name, boolean turkish) {
        String key = key(name);
        if (turkish) return TURKISH.contains(key) ? key : null;
        if (key.equals("бнт")) return "bnt3"; // the listing named only "БНТ" carries the programme of БНТ 3
        if (key.equals("mtv") || key.equals("discoveryscience")) return null; // programme of another country
        return name.toLowerCase(Locale.ROOT).endsWith("voicehd") ? null : key; // says only "music" and in Russian
    }

    static boolean wantsTurkish(Collection<String> names) {
        for (String name : names) if (TURKISH.contains(key(name))) return true;
        return false;
    }

    // ---- reading ----

    private final Map<String, List<Event>> events;
    private final Map<String, String> channelKeys = new LinkedHashMap<String, String>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, String> eldest) { return size() > 512; }
    };
    private EpgGuide(Map<String, List<Event>> events) { this.events = events; }

    /** Everything known for a channel, ordered by time and without overlaps. Not to be changed. */
    List<Event> all(String name) {
        String canonical;
        synchronized (channelKeys) {
            canonical = channelKeys.get(name);
            if (canonical == null) { canonical = key(name); channelKeys.put(name, canonical); }
        }
        List<Event> list = events.get(canonical);
        return list == null ? Collections.<Event>emptyList() : list;
    }

    /** Position of the first event that ends after the given time. */
    static int indexAt(List<Event> list, long time) {
        int low = 0, high = list.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (list.get(middle).end > time) high = middle; else low = middle + 1;
        }
        return low;
    }

    /** What is on now and later. */
    List<Event> forChannel(String name, long now) {
        List<Event> list = all(name);
        int from = indexAt(list, now);
        return from >= list.size() ? Collections.<Event>emptyList() : new ArrayList<>(list.subList(from, list.size()));
    }

    Event current(String name, long now) {
        List<Event> list = all(name);
        int i = indexAt(list, now);
        return i < list.size() && list.get(i).start <= now ? list.get(i) : null;
    }

    /** The first programme that starts after now. */
    Event next(String name, long now) {
        List<Event> list = all(name);
        for (int i = indexAt(list, now); i < list.size(); i++) if (list.get(i).start > now) return list.get(i);
        return null;
    }

    int channelCount() { return events.size(); }

    /** The same guide with only the next events of every channel. */
    EpgGuide shortened(long now) {
        Map<String, List<Event>> result = new HashMap<>();
        for (Map.Entry<String, List<Event>> channel : events.entrySet()) {
            List<Event> list = channel.getValue();
            int first = indexAt(list, now), last = Math.min(list.size(), first + SHORT);
            while (last < list.size() && list.get(last).start < now + SHORT_TIME) last++;
            if (first < last) result.put(channel.getKey(), new ArrayList<>(list.subList(first, last)));
        }
        return new EpgGuide(result);
    }

    // ---- small files ----

    /** One line per channel and per event: no big JSON tree is ever built on a weak box. */
    void write(Appendable out) throws IOException {
        for (Map.Entry<String, List<Event>> channel : events.entrySet()) {
            out.append('#').append(channel.getKey()).append('\n');
            for (Event e : channel.getValue()) out.append(Long.toString(e.start)).append('\t').append(Long.toString(e.end)).append('\t')
                    .append(e.title).append('\t').append(e.description).append('\t').append(e.image).append('\n');
        }
    }

    static EpgGuide read(BufferedReader in) throws IOException {
        Map<String, List<Event>> result = new HashMap<>();
        List<Event> list = null;
        for (String line; (line = in.readLine()) != null; ) {
            if (line.startsWith("#")) { list = new ArrayList<>(); result.put(line.substring(1), list); continue; }
            String[] f = line.split("\t", -1);
            if (list == null || f.length != 5) throw new IOException("guide file");
            try { list.add(new Event(Long.parseLong(f[0]), Long.parseLong(f[1]), f[2], f[3], f[4])); }
            catch (NumberFormatException e) { throw new IOException(e); }
        }
        return new EpgGuide(result);
    }

    // ---- XMLTV ----

    static EpgGuide parse(InputStream input, Collection<String> names, long now) throws Exception {
        Builder builder = new Builder(names, now);
        builder.read(input, false);
        return builder.build();
    }

    /** Milliseconds of a time such as "20261101120000 +0200". Without an offset it is UTC. 0 when it is not valid. */
    static long time(String value) {
        if (value == null) return 0;
        String v = value.trim();
        if (v.length() < 14) return 0;
        for (int i = 0; i < 14; i++) if (v.charAt(i) < '0' || v.charAt(i) > '9') return 0;
        int year = number(v, 0, 4), month = number(v, 4, 6), day = number(v, 6, 8);
        int hour = number(v, 8, 10), minute = number(v, 10, 12), second = number(v, 12, 14);
        if (month < 1 || month > 12 || day < 1 || day > 31 || hour > 23 || minute > 59 || second > 59) return 0;
        String zone = v.substring(14).trim();
        long offset = 0;
        if (zone.matches("[+-]\\d{4}")) offset = (zone.charAt(0) == '-' ? -1 : 1) * (number(zone, 1, 3) * 60L + number(zone, 3, 5));
        else if (!zone.isEmpty() && !zone.equals("Z") && !zone.equals("UTC")) return 0;
        // Days since 1970: counted from March, so that the leap day is the last one of the year.
        int y = month <= 2 ? year - 1 : year, era = y / 400, inEra = y - era * 400;
        int inYear = (153 * (month + (month > 2 ? -3 : 9)) + 2) / 5 + day - 1;
        long days = era * 146097L + inEra * 365L + inEra / 4 - inEra / 100 + inYear - 719468;
        return ((days * 24 + hour) * 60 + minute - offset) * 60000L + second * 1000L;
    }

    private static int number(String v, int from, int to) {
        int n = 0;
        for (int i = from; i < to; i++) n = n * 10 + v.charAt(i) - '0';
        return n;
    }

    /** Reads one or several XMLTV files and then keeps exactly one listing per channel. */
    static final class Builder {
        private final Set<String> wanted = new HashSet<>();
        private final long from, to;
        private final Map<String, List<List<Event>>> found = new HashMap<>();

        Builder(Collection<String> names, long now) {
            for (String name : names) wanted.add(key(name));
            from = now; to = now + HORIZON;
        }

        void read(InputStream input, boolean turkish) throws Exception {
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(false);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            org.xml.sax.XMLReader reader = factory.newSAXParser().getXMLReader();
            reader.setErrorHandler(new DefaultHandler());
            reader.setEntityResolver((publicId, systemId) -> new InputSource(new StringReader("")));
            reader.setContentHandler(new Handler(turkish));
            reader.parse(new InputSource(input));
        }

        EpgGuide build() {
            Map<String, List<Event>> result = new HashMap<>();
            for (Map.Entry<String, List<List<Event>>> channel : found.entrySet()) {
                List<Event> list = choose(channel.getValue());
                if (!list.isEmpty()) result.put(channel.getKey(), list);
            }
            return new EpgGuide(result);
        }

        /**
         * Some channels are listed two or three times. The Bulgarian listing that covers most time is the programme;
         * the others only fill the hours for which it says nothing, so two listings are never mixed.
         */
        private List<Event> choose(List<List<Event>> listings) {
            List<List<Event>> tidy = new ArrayList<>();
            final Map<List<Event>, Long> rank = new IdentityHashMap<>();
            for (List<Event> listing : listings) {
                List<Event> list = tidy(listing);
                long covered = 0; int bulgarian = 0, russian = 0;
                for (Event e : list) {
                    covered += Math.min(e.end, to) - Math.max(e.start, from);
                    if (RUSSIAN.matcher(e.title).find()) russian++;
                    else if (CYRILLIC.matcher(e.title).find()) bulgarian++;
                }
                rank.put(list, covered + (bulgarian * 3 > list.size() && russian * 5 < list.size() ? 10 * HORIZON : 0));
                tidy.add(list);
            }
            Collections.sort(tidy, (a, b) -> Long.compare(rank.get(b), rank.get(a)));
            List<Event> result = tidy.get(0);
            for (int i = 1; i < tidy.size(); i++) fill(result, tidy.get(i));
            return result.size() <= CHANNEL_LIMIT ? result : new ArrayList<>(result.subList(0, CHANNEL_LIMIT));
        }

        /** Ordered by time, no overlaps; very short repeats of one title (children's channels) become one event. */
        private static List<Event> tidy(List<Event> source) {
            List<Event> sorted = new ArrayList<>(source), result = new ArrayList<>(source.size());
            Collections.sort(sorted, (a, b) -> Long.compare(a.start, b.start));
            final long quarter = 15 * 60000L;
            for (Event e : sorted) {
                Event last = result.isEmpty() ? null : result.get(result.size() - 1);
                if (last != null && e.start <= last.start) continue;
                if (last != null && e.start < last.end) {
                    last = new Event(last.start, e.start, last.title, last.description, last.image);
                    result.set(result.size() - 1, last);
                }
                if (last != null && last.title.equals(e.title) && e.start - last.end < 60000L
                        && e.end - e.start < quarter && last.end - last.start < 2 * quarter)
                    result.set(result.size() - 1, new Event(last.start, e.end, last.title, last.description, last.image));
                else result.add(e);
            }
            return result;
        }

        private static void fill(List<Event> result, List<Event> other) {
            List<Event> added = new ArrayList<>();
            for (Event e : other) {
                int i = indexAt(result, e.start);
                if (i == result.size() || result.get(i).start >= e.end) added.add(e);
            }
            if (added.isEmpty()) return;
            result.addAll(added);
            Collections.sort(result, (a, b) -> Long.compare(a.start, b.start));
        }

        private final class Handler extends DefaultHandler {
            private final boolean turkish;
            private final Map<String, List<Event>> byId = new HashMap<>();
            private String channel, match, field;
            private boolean refused;
            private List<Event> target;
            private long start, end;
            private String title = "", description = "", image = "";
            private final StringBuilder text = new StringBuilder();

            Handler(boolean turkish) { this.turkish = turkish; }

            private void check() throws SAXException {
                if (Thread.currentThread().isInterrupted()) throw new SAXException("cancelled");
            }

            private List<Event> listingFor(String key) {
                if (key == null || !wanted.contains(key)) return null;
                List<List<Event>> all = found.get(key);
                if (all == null) { all = new ArrayList<>(); found.put(key, all); }
                List<Event> list = new ArrayList<>();
                all.add(list);
                return list;
            }

            @Override public void startElement(String uri, String local, String q, Attributes a) throws SAXException {
                if (q.equals("programme")) {
                    check();
                    String id = a.getValue("channel");
                    if (id != null && !byId.containsKey(id)) byId.put(id, listingFor(listing(id, turkish)));
                    target = byId.get(id);
                    if (target == null) return;
                    start = time(a.getValue("start")); end = time(a.getValue("stop"));
                    if (start == 0 || end <= start || end <= from || start >= to || target.size() >= LISTING_LIMIT) target = null;
                    title = ""; description = ""; image = "";
                } else if (q.equals("channel")) {
                    channel = a.getValue("id"); match = null; refused = false;
                } else if (q.equals("icon")) {
                    String src = target == null ? null : a.getValue("src");
                    if (src != null && src.startsWith("https://") && src.length() < 2048) image = plain(src, 2048);
                } else if (channel != null ? q.equals("display-name") : target != null && (q.equals("title") || q.equals("desc"))) {
                    field = q; text.setLength(0);
                }
            }

            @Override public void characters(char[] ch, int s, int n) {
                if (field != null && text.length() < 2048) text.append(ch, s, Math.min(n, 2048 - text.length()));
            }

            @Override public void endElement(String uri, String local, String q) {
                if (q.equals(field)) {
                    field = null;
                    if (q.equals("title")) { if (title.isEmpty()) title = plain(text, TITLE_LIMIT); }
                    else if (q.equals("desc")) { if (description.isEmpty()) description = plain(text, DESCRIPTION_LIMIT); }
                    else {
                        String key = listing(text.toString().trim(), turkish);
                        if (key == null) refused |= !turkish;
                        else if (match == null && wanted.contains(key)) match = key;
                    }
                } else if (q.equals("channel")) {
                    if (channel != null) {
                        if (match == null && !refused) match = listing(channel, turkish);
                        byId.put(channel, refused ? null : listingFor(match));
                    }
                    channel = null;
                } else if (q.equals("programme")) {
                    if (target != null) {
                        String[] parts = split(title, description);
                        if (!parts[0].isEmpty()) target.add(new Event(start, end, parts[0], parts[1], image));
                    }
                    target = null;
                }
            }
        }
    }

    /** What follows a dash when it is not part of the name: a genre, a country with a year, the director... */
    private static final Pattern DETAILS = Pattern.compile("^(?:[а-я]|(?:САЩ|Великобритания|Франция|Германия|Италия|Испания|Канада|България|Турция"
            + "|Австралия|Индия|Русия|СССР|Белгия|Дания|Швеция|Норвегия|Полша|Чехия|Китай|Япония|Южна Корея|Мексико|Бразилия|Аржентина)(?!\\p{L})"
            + "|.*(?:[Рр]ежисьор|В ролите)|\\p{L}+ / [A-Z]{2})"),
            DASH = Pattern.compile(" [-–] "),
            GLUED = Pattern.compile("(?<=[а-я])(?=\\d+ кръг|(?:Баскетбол|Футбол|Волейбол|Тенис|Хокей|Хандбал)[ :])"),
            EPISODE = Pattern.compile(" S(\\d+) E(\\d+) ");

    /** A short title and, separately, everything else that some listings put into the title. */
    static String[] split(String title, String description) {
        String name = title, rest = "";
        java.util.regex.Matcher dash = DASH.matcher(title), glued = GLUED.matcher(title);
        if (glued.find()) { name = title.substring(0, glued.start()); rest = title.substring(glued.start()); }
        else if (dash.find() && dash.start() >= 2) {
            String tail = title.substring(dash.end()).trim();
            if (DETAILS.matcher(tail).find() || (dash.start() >= 8 && title.length() > 90)) { name = title.substring(0, dash.start()); rest = tail; }
        }
        name = trimmed(name); rest = trimmed(rest);
        if (!LETTER.matcher(name).find()) { // some listings have only a dash as a title
            int end = description.indexOf(". ");
            name = EPISODE.matcher(description).find() ? description : end > 0 && end < 70 ? description.substring(0, end) : plain(description, 70);
            if (name.equals(description)) description = "";
            if (!LETTER.matcher(name).find()) return new String[]{"", ""};
        }
        java.util.regex.Matcher episode = EPISODE.matcher(name);
        if (episode.find() && episode.start() > 2) { // "Name S1 E2 what happens in it"
            String story = name.substring(episode.end());
            name = trimmed(name.substring(0, episode.start())) + ", сез." + episode.group(1) + ", еп." + episode.group(2);
            rest = rest.isEmpty() ? story : story + " – " + rest;
        }
        if (!LETTER.matcher(description).find()) description = "";
        if (!rest.isEmpty() && !description.startsWith(rest))
            description = description.isEmpty() ? rest : plain(rest + (rest.endsWith(".") ? " " : ". ") + description, DESCRIPTION_LIMIT);
        if (!description.isEmpty()) description = Character.toUpperCase(description.charAt(0)) + description.substring(1);
        return new String[]{name, description};
    }

    private static String trimmed(String value) {
        int from = 0, to = value.length();
        while (to > 0 && " -–,;:/|".indexOf(value.charAt(to - 1)) >= 0) to--;
        while (from < to && " -–,;:/|".indexOf(value.charAt(from)) >= 0) from++;
        return value.substring(from, to);
    }

    /** Text on one line: the small files are divided by tabs and line ends. */
    private static String plain(CharSequence value, int limit) {
        StringBuilder out = new StringBuilder(Math.min(value.length(), limit));
        boolean space = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c <= ' ' || c == '\u00a0') { space = out.length() > 0; continue; }
            if (out.length() + (space ? 2 : 1) > limit) { out.append('…'); break; }
            if (space && c != ',') out.append(' ');
            space = false;
            out.append(c);
        }
        return out.toString();
    }
}
