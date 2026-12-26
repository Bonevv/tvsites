package com.example.tvsites;

import android.content.SharedPreferences;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** One radio station with the addresses of its own stream: the first that answers is played. */
final class RadioStation {
    static final String HITS = "Хитове", BULGARIAN = "Българска музика", FOLK = "Фолк и народна музика", RETRO = "Ретро хитове", ROCK = "Рок",
            CALM = "Джаз, класика и спокойна музика", TALK = "Новини и говор", REGIONS = "БНР по градове", OWN = "Добавени от мен";
    static final String[] GENRES = {OWN, HITS, BULGARIAN, FOLK, RETRO, ROCK, CALM, TALK, REGIONS};
    private static final String TRITON = "https://playerservices.streamtheworld.com/api/livestream-redirect/", BNR = "https://lb-hls.cdn.bg/2032/fls/";

    final String id, name, genre, website;
    /** Colour of its card. */
    final int color;
    final List<String> streams;

    RadioStation(String id, String name, String genre, int color, String website, String... streams) {
        this.id = id; this.name = name; this.genre = genre; this.color = color; this.website = website;
        this.streams = Collections.unmodifiableList(Arrays.asList(streams));
    }

    static final List<RadioStation> ALL = Collections.unmodifiableList(Arrays.asList(
        new RadioStation("avtoradio", "Авторадио", HITS, 0xFFB3261E, "https://www.avtoradio.bg/", TRITON + "AVTORADIOAAC_H.aac", "http://play.global.audio/avtoradio.opus"),
        new RadioStation("energy", "Energy", HITS, 0xFFC01F2F, "https://radioenergy.bg/", "http://play.global.audio/nrj128", "https://play.global.audio/nrj.aac"),
        new RadioStation("voice", "The Voice", HITS, 0xFF8E2A7E, "https://thevoice.bg/", "https://bss1.neterra.tv/thevoicefm/thevoicefm.m3u8", "https://nova-radio.neterra.tv/thevoice"),
        new RadioStation("fresh", "Fresh!", HITS, 0xFF2E7D32, "https://radiofresh.bg/", "https://streamer2.atlantis.bg:8443/fresh", "http://193.108.24.21:8000/fresh"),
        new RadioStation("city", "Радио City", HITS, 0xFF6A35B0, "https://www.city.bg/", "https://play.global.audio/city.opus", "http://play.global.audio/cityhi.aac"),
        new RadioStation("vitosha", "Радио Витоша", HITS, 0xFF1F6F8B, "https://www.radiovitosha.com/", "https://bss1.neterra.tv/vitosha/vitosha.m3u8"),
        new RadioStation("njoy", "N-JOY", HITS, 0xFFC4511D, "https://njoy.bg/", "https://cdn.bweb.bg/radio/njoy.mp3", "https://cdn.btv.bg/radio/njoy.mp3"),
        new RadioStation("nova", "Радио NOVA", HITS, 0xFF3B4CC0, "https://www.radionova.bg/", "https://play.global.audio/nova.opus"),
        new RadioStation("fmplus", "FM+", HITS, 0xFF1565A9, "https://radiofmplus.bg/", "https://pulsar.atlantis.bg:8443/fmplusnew", "http://193.108.24.21:8000/fmplus"),
        new RadioStation("btv", "bTV Radio", HITS, 0xFF2456A6, "https://btvradio.bg/", "https://cdn.bweb.bg/radio/btv-radio.mp3", "https://cdn.btv.bg/radio/btv-radio.mp3"),
        new RadioStation("katra", "KATRA FM", HITS, 0xFFA3254F, "https://katrafm.com/", "https://live.katrafm.com/"),
        new RadioStation("power", "Power FM", HITS, 0xFF7A3E12, "https://www.powerfm.bg/", "http://a1.virtualradio.eu:8000/powerfm.mp3"),
        new RadioStation("hitfm", "Hit FM", HITS, 0xFFB0304A, "https://hitfmbg.com/", "https://play.hitfmbg.com/hitfm-high"),
        new RadioStation("maxx", "Maxx FM", HITS, 0xFF4A3AA8, "https://radiomaxxfm.com/", "https://play.radiomaxxfm.com/maxx-high"),
        new RadioStation("cityrap", "City HipHop R&B", HITS, 0xFF43307A, "https://www.radioplay.bg/", "https://play.global.audio/cityrabhi.aac", "https://play.global.audio/cityrab.aac"),
        new RadioStation("citylatin", "City Latin", HITS, 0xFFB5471F, "https://www.radioplay.bg/", "https://play.global.audio/citylatinhi.aac", "https://play.global.audio/citylatin.aac"),

        new RadioStation("bg", "БГ Радио", BULGARIAN, 0xFF1E7F4F, "https://www.bgradio.bg/", "https://play.global.audio/bgradio128", TRITON + "BG_RADIOAAC_H.aac"),
        new RadioStation("estrada", "БГ Естрада", BULGARIAN, 0xFF9A6A14, "https://www.bgradio.bg/", "https://play.global.audio/bgestradahi.aac", "https://play.global.audio/bgestrada"),
        new RadioStation("binarpop", "Бинар БГ Поп", BULGARIAN, 0xFF2D5F9A, "https://bnr.bg/", "https://lb-hls.cdn.bg/2003/fls/BINAR-BgPop.stream/playlist.m3u8"),

        new RadioStation("veronika", "Радио Вероника", FOLK, 0xFFB02A6B, "https://www.radioveronika.bg/", "http://play.global.audio/veronikahi.aac", "https://play.global.audio/veronika64"),
        new RadioStation("veselina", "Радио Веселина", FOLK, 0xFFA82C3C, "https://www.radioveselina.bg/", "https://bss1.neterra.tv/veselina/veselina.m3u8"),
        new RadioStation("veselinafolk", "Веселина Фолк", FOLK, 0xFF8A2F5E, "https://www.radioveselina.bg/", "https://nova-radio.neterra.tv/veselinafolk"),
        new RadioStation("veselinaretro", "Веселина Ретро", FOLK, 0xFF7A3B2E, "https://www.radioveselina.bg/", "https://nova-radio.neterra.tv/veselinaretro"),
        new RadioStation("veronika610", "Вероника 6 без 10", FOLK, 0xFF7E2E82, "https://www.radioveronika.bg/", "https://play.global.audio/6bez10hi.aac", "https://play.global.audio/6bez10.aac"),
        new RadioStation("folk915", "Радио Фолк 91.5", FOLK, 0xFF9C4A16, "https://radio-folk.com/", "https://radio.comnet.bg:12301/radio-folk.mp3"),
        new RadioStation("chanove", "Радио Чанове", FOLK, 0xFF6D5A1C, "https://chanove.com/", "http://radio.chanove.com:8000/stream"),

        new RadioStation("radio1", "Радио 1", RETRO, 0xFF1D5FA8, "https://www.radio1.bg/", "http://stream.metacast.eu/radio1128", TRITON + "RADIO_1AAC_H.aac"),
        new RadioStation("magic", "Magic FM", RETRO, 0xFF6B3FA0, "https://www.magic.bg/", "https://nova-radio.neterra.tv/magicfm", "https://bss1.neterra.tv/magicfm/magicfm.m3u8"),
        new RadioStation("melody", "Радио Melody", RETRO, 0xFF2A7A86, "https://radiomelody.bg/", "http://193.108.24.6:8000/melody"),
        new RadioStation("energy90", "Energy 90s", RETRO, 0xFFAE2C3E, "https://radioenergy.bg/", "https://play.global.audio/energy-90shi.aac", "https://play.global.audio/energy-90s"),
        new RadioStation("energy00", "Energy 00s", RETRO, 0xFF9B2B57, "https://radioenergy.bg/", "https://play.global.audio/energy-00shi.aac", "http://play.global.audio/energy-00s.aac"),
        new RadioStation("nostalgie", "Darik Nostalgie", RETRO, 0xFF8C5A1B, "https://dariknostalgie.bg/", "https://a10.asurahosting.com:7600/radio.mp3"),
        new RadioStation("dolcevita", "Dolce Vita", RETRO, 0xFF2F7D55, "https://radiodolcevita.bg/", "https://streamer2.atlantis.bg:8443/dolcevita"),

        new RadioStation("radio1rock", "Радио 1 Rock", ROCK, 0xFF8E1F1F, "https://www.radio1rock.bg/", "http://play.global.audio/radio1rockhi.aac", TRITON + "RADIO_1_ROCKAAC_H.aac"),
        new RadioStation("zrock", "Z-Rock", ROCK, 0xFF454B57, "https://zrockradio.bg/", "http://193.108.24.6:8000/zrock"),
        new RadioStation("tangra", "Тангра Мега Рок", ROCK, 0xFF7A2320, "http://www.radiotangra.com/", "http://stream-bg-01.radiotangra.com:8000/Tangra-high", "http://stream-03.radiotangra.com/Tangra-middle"),
        new RadioStation("vivarock", "Viva Rock", ROCK, 0xFF5A3A78, "https://vivarock.bg/", "https://streamer2.atlantis.bg:8443/zrocknew"),
        new RadioStation("badrock", "BadRock", ROCK, 0xFF6A4A24, "https://www.badrockradio.net/", "https://streams.badrockradio.net/national"),

        new RadioStation("jazz", "Jazz FM", CALM, 0xFF8A6417, "https://jazzfm.bg/", "https://cdn.bweb.bg/radio/jazz-fm.mp3"),
        new RadioStation("classic", "Classic FM", CALM, 0xFF7A2A3D, "https://classicfm.bg/", "https://cdn.bweb.bg/radio/classic-fm.mp3"),
        new RadioStation("cafe", "Radioplay Cafe", CALM, 0xFF6B4A34, "https://www.radioplay.bg/", "https://play.global.audio/cafehi.aac"),
        new RadioStation("vanilla", "Vanilla", CALM, 0xFF8B7440, "https://www.radioplay.bg/", "https://play.global.audio/vanillahi.aac"),

        new RadioStation("horizont", "БНР Хоризонт", TALK, 0xFFA32A2A, "https://bnr.bg/horizont/", BNR + "Horizont.stream/playlist.m3u8"),
        new RadioStation("hristobotev", "БНР Христо Ботев", TALK, 0xFF2C5E8F, "https://bnr.bg/hristobotev/", BNR + "HrBotev.stream/playlist.m3u8"),
        new RadioStation("darik", "Дарик Радио", TALK, 0xFFB34A17, "https://darik.bg/", "https://a12.asurahosting.com/listen/darik_radio/radio.mp3"),
        new RadioStation("focus", "Радио Фокус", TALK, 0xFF1F5C9C, "https://www.focus-radio.net/", "https://focusradio.dataserv.cc/1", "http://213.91.195.242:2524/stream"),
        new RadioStation("novanews", "NOVA NEWS", TALK, 0xFF2B3F8F, "https://nova.bg/radio", "https://play.global.audio/novanewshi.aac", "https://play.global.audio/novanews.aac"),
        new RadioStation("onair", "Bulgaria ON AIR", TALK, 0xFF20639B, "https://www.bgonair.bg/", "https://live.radio.bgonair.bg/RadioBOA"),
        new RadioStation("euronews", "Euronews България", TALK, 0xFF2A4E7C, "https://radio.euronews.bg/", "https://play.euronews.bg/euronews-high"),

        new RadioStation("sofia", "БНР София", REGIONS, 0xFF2F6B4F, "https://bnr.bg/sofia/", BNR + "Sofia.stream/playlist.m3u8", "http://stream.bnr.bg:8030/radio-sofia.aac"),
        new RadioStation("plovdiv", "БНР Пловдив", REGIONS, 0xFF7B4A1E, "https://bnr.bg/plovdiv/", BNR + "Plovdiv.stream/playlist.m3u8"),
        new RadioStation("varna", "БНР Варна", REGIONS, 0xFF1F6E93, "https://bnr.bg/varna/", "http://broadcast.masters.bg:8000/live"),
        new RadioStation("burgas", "БНР Бургас", REGIONS, 0xFF2A5F9E, "https://bnr.bg/burgas/", BNR + "Burgas.stream/playlist.m3u8"),
        new RadioStation("starazagora", "БНР Стара Загора", REGIONS, 0xFF7E6A1F, "https://bnr.bg/starazagora/", "http://82.103.99.99:8000/radiosz"),
        new RadioStation("blagoevgrad", "БНР Благоевград", REGIONS, 0xFF6B3E75, "https://bnr.bg/blagoevgrad/", BNR + "Blagoevgrad.stream/playlist.m3u8", "http://stream.bnr.bg:8035/radio-blagoevgrad.aac"),
        new RadioStation("vidin", "БНР Видин", REGIONS, 0xFF3C6472, "https://bnr.bg/vidin/", BNR + "Vidin.stream/playlist.m3u8", "http://stream.bnr.bg:8036/radio-vidin.aac"),
        new RadioStation("shumen", "БНР Шумен", REGIONS, 0xFF70482C, "https://bnr.bg/shumen/", BNR + "Shumen.stream/playlist.m3u8"),
        new RadioStation("kardzhali", "БНР Кърджали", REGIONS, 0xFF41663A, "https://bnr.bg/kardzhali/", BNR + "Kardzhali.stream/playlist.m3u8", "http://stream.bnr.bg:8038/radio-kardzhali.aac")
    ));

    // ---- stations added by the user ----

    private static final String KEY = "radioOwn";
    private static final int[] TONES = {0xFF22638F, 0xFF6A35B0, 0xFF2E7D32, 0xFFB34A17, 0xFF8E2A7E, 0xFF1F6F8B, 0xFF8A6417};
    static List<RadioStation> own(SharedPreferences prefs) {
        List<RadioStation> result = new ArrayList<>();
        try {
            JSONArray saved = new JSONArray(prefs.getString(KEY, "[]"));
            for (int i = 0; i < saved.length(); i++) {
                JSONObject s = saved.getJSONObject(i);
                String name = s.getString("name");
                result.add(new RadioStation(s.getString("id"), name, OWN, TONES[(name.hashCode() & 0x7fffffff) % TONES.length], s.optString("website"), s.getString("stream")));
            }
        } catch (Exception ignored) {
            // damaged record: the stations read so far stay
        }
        return result;
    }
    /** The same address is not added twice. */
    static RadioStation add(SharedPreferences prefs, String name, String stream, String website) {
        List<RadioStation> stations = own(prefs);
        for (RadioStation s : stations) if (s.streams.get(0).equals(stream)) return s;
        String id = "own" + Integer.toHexString(stream.hashCode()) + Long.toHexString(System.currentTimeMillis());
        stations.add(new RadioStation(id, name, OWN, TONES[0], website, stream));
        save(prefs, stations);
        List<RadioStation> now = own(prefs);
        return now.get(now.size() - 1);
    }
    static void remove(SharedPreferences prefs, RadioStation station) {
        List<RadioStation> stations = own(prefs);
        for (Iterator<RadioStation> i = stations.iterator(); i.hasNext(); ) if (i.next().id.equals(station.id)) i.remove();
        save(prefs, stations);
        prefs.edit().remove("radiofav:" + station.id).remove("radio:" + station.id).apply();
    }
    private static void save(SharedPreferences prefs, List<RadioStation> stations) {
        JSONArray list = new JSONArray();
        try {
            for (RadioStation s : stations) list.put(new JSONObject().put("id", s.id).put("name", s.name).put("stream", s.streams.get(0)).put("website", s.website));
        } catch (org.json.JSONException impossible) { throw new IllegalStateException(impossible); }
        prefs.edit().putString(KEY, list.toString()).apply();
    }

    // ---- what is known about a station on this device ----

    static boolean favourite(SharedPreferences prefs, String id) { return prefs.getBoolean("radiofav:" + id, false); }
    /** Own stations first, then all others by genre. */
    static List<RadioStation> everything(SharedPreferences prefs) {
        List<RadioStation> result = own(prefs);
        result.addAll(ALL);
        return result;
    }
    /** For next and previous: favourites first, then the rest in the order of the page. */
    static List<RadioStation> queue(SharedPreferences prefs) {
        List<RadioStation> favourites = new ArrayList<>(), others = new ArrayList<>();
        for (RadioStation s : everything(prefs)) (favourite(prefs, s.id) ? favourites : others).add(s);
        favourites.addAll(others);
        return favourites;
    }
    /** The address changed by the user, when there is one, comes before the built-in ones. */
    List<String> addresses(SharedPreferences prefs) {
        String chosen = prefs.getString("radio:" + id, "");
        if (chosen.isEmpty() || chosen.equals(streams.get(0))) return streams;
        List<String> result = new ArrayList<>(streams);
        result.remove(chosen); result.add(0, chosen);
        return result;
    }

    // ---- texts from the net ----

    /** Song sent with the stream, or an empty text when it says nothing. */
    String song(CharSequence sent) {
        if (sent == null) return "";
        String text = repair(sent.toString()).replaceAll("\\s+", " ").trim();
        while (text.startsWith("-") || text.endsWith("-")) text = (text.startsWith("-") ? text.substring(1) : text.substring(0, text.length() - 1)).trim();
        String plain = text.toLowerCase(Locale.ROOT);
        if (plain.length() < 3 || plain.startsWith("http") || plain.startsWith("www.") || plain.contains("unknown") || plain.equals(name.toLowerCase(Locale.ROOT))) return "";
        return text.length() > 140 ? text.substring(0, 140).trim() + "…" : text.replace(" - ", " – ");
    }
    /** Cyrillic sent in the old Windows encoding arrives as „Ëèëè“ and is read again. */
    private static String repair(String text) {
        int strange = 0;
        for (int i = 0; i < text.length(); i++) { char c = text.charAt(i); if (c > 0xFF) return text; if (c >= 0xC0) strange++; }
        int letters = 0;
        for (int i = 0; i < text.length(); i++) if (Character.isLetter(text.charAt(i))) letters++;
        return strange < 3 || strange * 2 < letters ? text : new String(text.getBytes(StandardCharsets.ISO_8859_1), Charset.forName("windows-1251"));
    }
    /** The first address in a .pls or .m3u list, or null. */
    static String firstAddress(String list) {
        for (String line : list.split("[\\r\\n]+")) {
            String value = line.trim();
            if (value.toLowerCase(Locale.ROOT).startsWith("file") && value.indexOf('=') > 0) value = value.substring(value.indexOf('=') + 1).trim();
            if (value.startsWith("http://") || value.startsWith("https://")) return value;
        }
        return null;
    }
    static boolean isList(String address) {
        String path = address.toLowerCase(Locale.ROOT).replaceAll("[?#].*", "");
        return path.endsWith(".pls") || path.endsWith(".m3u");
    }
    /** Stations found in the open directory radio-browser.info: from Bulgaria first, each name once. */
    static List<RadioStation> found(String json) throws org.json.JSONException {
        List<RadioStation> bulgarian = new ArrayList<>(), others = new ArrayList<>();
        Set<String> names = new HashSet<>();
        JSONArray list = new JSONArray(json);
        for (int i = 0; i < list.length(); i++) {
            JSONObject s = list.getJSONObject(i);
            String name = s.optString("name").replaceAll("\\s+", " ").trim(), stream = s.optString("url_resolved", s.optString("url"));
            if (stream.isEmpty()) stream = s.optString("url");
            if (name.isEmpty() || !stream.startsWith("http") || !names.add(name.toLowerCase(Locale.ROOT))) continue;
            boolean local = "BG".equals(s.optString("countrycode"));
            if (name.length() > 40) name = name.substring(0, 40).trim();
            (local ? bulgarian : others).add(new RadioStation("", name, local ? "България" : s.optString("country"), TONES[0], s.optString("homepage"), stream));
        }
        bulgarian.addAll(others);
        return bulgarian;
    }
}
