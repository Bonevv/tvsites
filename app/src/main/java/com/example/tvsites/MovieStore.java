package com.example.tvsites;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.AtomicFile;
import android.util.JsonReader;
import org.json.*;
import org.jsoup.nodes.Document;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/**
 * The films and series of the sites. They are kept on the box, so the page is full at once, and are refreshed in the background:
 * all sites at the same time, so that a slow one does not hold up the others. Merging and sorting never run on the UI thread.
 */
final class MovieStore {
    interface Listener { void changed(); }
    interface Fetcher { Document fetch(String url) throws IOException; }
    interface Found { void ready(MovieCatalog.Movie movie); }
    /** Called once or twice: with the first answers and with all of them. */
    interface Titles { void ready(List<Answer> answers); }
    /** The titles for one question, and whether more of them were on the way at that moment. */
    static final class Answer {
        final List<MovieCatalog.Movie> titles; final boolean loading;
        Answer(List<MovieCatalog.Movie> titles, boolean loading) { this.titles = titles; this.loading = loading; }
    }
    private static final class Shown {
        final List<Query> queries; final int limit, sort; final Titles done;
        Shown(List<Query> queries, int limit, int sort, Titles done) { this.queries = queries; this.limit = limit; this.sort = sort; this.done = done; }
    }

    /** What the user wants to see: one row of the page or the result of a search with filters. */
    static final class Query {
        final String text, genre;
        final int language, kind, year;
        /** kind: 0 all, 1 films, 2 series. */
        Query(String text, int language, String genre, int kind, int year) { this.text = text.trim(); this.language = language; this.genre = genre; this.kind = kind; this.year = year; }
        /** The list of the sites that answers it. Year, and language within a genre, are filtered here, because the sites cannot. */
        String feed() {
            if (!text.isEmpty()) return "search:" + text.toLowerCase(Locale.ROOT);
            if (!genre.isEmpty()) return "genre:" + genre;
            return (language == MovieCatalog.BG_AUDIO ? "audio:" : "all:") + kind;
        }
        boolean fits(MovieCatalog.Entry e) {
            return (kind == 0 || (kind == 2) == e.series) && e.accepts(language) && (year == 0 || e.year == year) && (genre.isEmpty() || e.genres.contains(genre));
        }
    }
    /** One list of the sites: what has been loaded from it and where it continues. */
    private static final class Feed {
        final List<String> pages = new ArrayList<>();
        final Map<String, List<String>> fresh = new TreeMap<>(); // by site, while they are being asked
        final Map<String, String> cursors = new HashMap<>();
        boolean more;
        long loaded;
        Collection<String> order() {
            LinkedHashSet<String> mixed = new LinkedHashSet<>();
            if (more) mixed.addAll(pages);
            // One title from every site in turn: no site fills the beginning alone.
            for (int i = 0, left = 1; left > 0; i++) { left = 0; for (List<String> list : fresh.values()) if (i < list.size()) { mixed.add(list.get(i)); left++; } }
            if (!more) mixed.addAll(pages);
            return mixed;
        }
        boolean hasMore() { if (loaded == 0) return true; for (String next : cursors.values()) if (!next.isEmpty()) return true; return false; }
    }

    static final long FRESH = 6 * 60 * 60 * 1000L;
    /** UPPER: so many rows fit on the screen; they do not wait for the ones below. */
    private static final int LIMIT = 5000, FEEDS = 24, FEED_PAGES = 240, UPPER = 3;
    private final Fetcher fetcher;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ThreadPoolExecutor disk = pool(1), sorter = pool(1), net = pool(4), open = pool(4);
    private final AtomicFile cache, home;
    private final LinkedHashMap<String, MovieCatalog.Entry> entries = new LinkedHashMap<>();
    private final LinkedHashMap<String, Feed> feeds = new LinkedHashMap<>(16, 0.75f, true);
    private final Map<String, Map<String, String>> categories = new LinkedHashMap<>();
    private final Set<String> menusRead = new HashSet<>();
    private final Map<String, String> failures = new TreeMap<>();
    private final List<Query> waiting = new ArrayList<>();
    private Listener listener;
    private Query running;
    private Shown wanted;
    private boolean ready, dirty, answering;
    private volatile int generation;
    private volatile boolean closed;

    MovieStore(Context context, Listener listener) { this(context, listener, MovieSources::fetch); }
    MovieStore(Context context, Listener listener, Fetcher fetcher) {
        this.fetcher = fetcher; this.listener = listener;
        cache = new AtomicFile(new File(context.getFilesDir(), "movies-v1.json"));
        home = homeFile(context);
        disk.execute(() -> { load(); synchronized (this) { ready = true; } notifyChanged(); next(); });
    }
    private static ThreadPoolExecutor pool(int size) {
        ThreadPoolExecutor pool = new ThreadPoolExecutor(size, size, 20, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), work -> { Thread t = new Thread(work, "movies"); t.setPriority(Thread.MIN_PRIORITY + 1); return t; });
        pool.allowCoreThreadTimeOut(true); pool.setRejectedExecutionHandler(new ThreadPoolExecutor.DiscardPolicy()); // after close()
        return pool;
    }

    // ---- questions from the page ----

    synchronized List<String> genres() { TreeSet<String> out = new TreeSet<>(); for (Map<String, String> links : categories.values()) out.addAll(links.keySet()); return new ArrayList<>(out); }
    synchronized List<Integer> years() { TreeSet<Integer> out = new TreeSet<>(Collections.reverseOrder()); for (MovieCatalog.Entry e : entries.values()) if (e.year > 0) out.add(e.year); return new ArrayList<>(out); }
    synchronized boolean hasMore(Query q) { Feed feed = feeds.get(q.feed()); return feed == null || feed.hasMore(); }
    synchronized boolean stale(Query q) { Feed feed = feeds.get(q.feed()); return feed == null || System.currentTimeMillis() - feed.loaded > FRESH; }
    synchronized boolean busy() { return running != null; }
    private synchronized boolean loading(Query q) {
        if (!ready || running != null && running.feed().equals(q.feed())) return true;
        for (Query w : waiting) if (w.feed().equals(q.feed())) return true;
        return false;
    }
    /** Which sites did not answer the last time, or empty. */
    synchronized String status() { return failures.isEmpty() ? "" : "Не отговаря: " + String.join(", ", failures.values()); }

    /** The titles for every question, merged and in order. Of the calls that wait only the newest one is answered. */
    void show(List<Query> queries, int limit, int sort, Titles done) {
        synchronized (this) { if (closed) return; wanted = new Shown(queries, limit, sort, done); if (answering) return; answering = true; }
        sorter.execute(this::answer);
    }
    /** An answer that has begun is finished, even if the catalogue changes meanwhile: otherwise a slow box would show nothing until all is loaded. */
    private void answer() {
        final Shown one;
        synchronized (this) { one = wanted; wanted = null; if (one == null) { answering = false; return; } }
        try {
            List<Answer> all = new ArrayList<>();
            for (Query q : one.queries) {
                synchronized (this) { if (closed || wanted != null && wanted.queries.size() != one.queries.size()) return; } // the page shows something else now
                boolean loading = loading(q); // before the titles: what arrives in between is announced again
                List<MovieCatalog.Movie> titles = titles(q, one.sort);
                all.add(new Answer(titles.size() > one.limit ? new ArrayList<>(titles.subList(0, one.limit)) : titles, loading));
                if (all.size() == UPPER || all.size() == one.queries.size()) give(one, new ArrayList<>(all));
            }
        } finally { sorter.execute(this::answer); }
    }
    private void give(Shown one, List<Answer> answers) { ui.post(() -> { if (!closed) one.done.ready(answers); }); }
    /** What the sites list for the question, and after it whatever else is known and fits. */
    List<MovieCatalog.Movie> titles(Query q, int sort) {
        List<MovieCatalog.Entry> found = new ArrayList<>(), others = new ArrayList<>();
        synchronized (this) {
            Feed feed = feeds.get(q.feed());
            Collection<String> order = feed == null ? Collections.<String>emptySet() : feed.order();
            for (String page : order) { MovieCatalog.Entry e = entries.get(page); if (e != null && q.fits(e)) found.add(e); }
            for (MovieCatalog.Entry e : entries.values()) if (q.fits(e) && !order.contains(e.page)) others.add(e);
        }
        others.sort((a, b) -> Long.compare(b.added, a.added));
        found.addAll(others);
        return MovieCatalog.filter(MovieCatalog.merge(found), q.text, 0, "", 0, sort == 0 ? 3 : sort);
    }

    // ---- loading from the sites ----

    /** The user asks for a list, or for more of it: this goes before everything else. */
    void request(Query q, boolean more) {
        final int gen;
        synchronized (this) { if (closed) return; gen = ++generation; running = q; }
        notifyChanged();
        sorter.execute(() -> scan(q, more, gen, more ? titles(q, 0).size() + 12 : 24, 0));
    }
    /** Refreshes the old ones among these rows, one after another. */
    void prepare(List<Query> rows) {
        synchronized (this) { waiting.clear(); for (Query q : rows) if (stale(q)) waiting.add(q); }
        next();
    }
    private void next() {
        final Query q; final int gen;
        synchronized (this) {
            if (closed || !ready || running != null) return;
            while (!waiting.isEmpty() && !stale(waiting.get(0))) waiting.remove(0);
            if (waiting.isEmpty()) { if (dirty) { dirty = false; disk.execute(this::save); } return; }
            q = running = waiting.remove(0); gen = ++generation;
        }
        scan(q, false, gen, 0, 0);
    }
    /** Stops everything, for example before a video starts. */
    void pause() { synchronized (this) { ++generation; running = null; waiting.clear(); } }
    private boolean gone(int gen) { return closed || gen != generation; }

    private void scan(Query q, boolean more, int gen, int wanted, int round) {
        MovieSources.Provider[] sites = MovieSources.Provider.values();
        AtomicInteger left = new AtomicInteger(sites.length); AtomicBoolean answered = new AtomicBoolean();
        final Feed feed;
        synchronized (this) {
            if (gone(gen)) return;
            Feed known = feeds.get(q.feed());
            if (known == null) feeds.put(q.feed(), known = new Feed());
            feed = known; feed.fresh.clear(); feed.more = more;
            while (feeds.size() > FEEDS) feeds.remove(feeds.keySet().iterator().next());
        }
        for (MovieSources.Provider site : sites) net.execute(() -> {
            try { if (!gone(gen) && ask(q, site, feed, more, gen)) answered.set(true); }
            finally { if (left.decrementAndGet() == 0 && !closed) sorter.execute(() -> finished(q, feed, gen, wanted, round, answered.get())); }
        });
    }
    /** One site. Returns whether it answered. */
    private boolean ask(Query q, MovieSources.Provider site, Feed feed, boolean more, int gen) {
        try {
            List<String> starts = starts(q, site);
            for (int i = 0; i < starts.size(); i++) {
                String slot = site.ordinal() + ":" + i, url;
                synchronized (this) { url = more ? feed.cursors.get(slot) : null; }
                if (gone(gen)) return false;
                if ("".equals(url)) continue; // the end of this list
                Document doc = fetcher.fetch(url == null ? starts.get(i) : url);
                if (!site.owns(doc.location())) throw new IOException("redirected");
                MovieSources.Page page = MovieSources.parse(site, doc);
                synchronized (this) {
                    if (gone(gen)) return false;
                    if (!page.genres.isEmpty()) categories.computeIfAbsent(site.name(), k -> new LinkedHashMap<>()).putAll(page.genres);
                    List<String> fresh = new ArrayList<>(); long now = System.currentTimeMillis();
                    for (MovieCatalog.Entry e : page.entries) {
                        if (!q.genre.isEmpty() && q.text.isEmpty()) e.genres.add(q.genre);
                        put(e, now - fresh.size()); fresh.add(e.page);
                    }
                    feed.fresh.put(slot, fresh); feed.cursors.put(slot, page.next);
                }
                notifyChanged();
            }
            synchronized (this) { failures.remove(site.name()); }
            return true;
        } catch (Exception ex) {
            synchronized (this) { if (!gone(gen)) failures.put(site.name(), site.label); }
            return false;
        }
    }
    private List<String> starts(Query q, MovieSources.Provider site) throws IOException {
        List<String> starts = new ArrayList<>();
        if (!q.text.isEmpty()) starts.add(site.start(q.text, 0));
        else if (!q.genre.isEmpty()) {
            boolean read;
            synchronized (this) { Map<String, String> links = categories.get(site.name()); read = (links == null || !links.containsKey(q.genre)) && !menusRead.contains(site.name()); }
            if (read) {
                Map<String, String> links = MovieSources.genres(site, fetcher.fetch(site.base + site.catalog));
                synchronized (this) { menusRead.add(site.name()); categories.computeIfAbsent(site.name(), k -> new LinkedHashMap<>()).putAll(links); }
            }
            synchronized (this) { Map<String, String> links = categories.get(site.name()); if (links != null && links.containsKey(q.genre)) starts.add(links.get(q.genre)); }
        } else {
            if (q.kind != 2) starts.add(site.start("", q.language));
            if (q.kind != 1) starts.add(site.seriesStart());
        }
        return starts;
    }
    private void finished(Query q, Feed feed, int gen, int wanted, int round, boolean answered) {
        boolean continues;
        synchronized (this) {
            // The new order replaces the old one; what a silent site gave earlier stays behind it.
            List<String> order = new ArrayList<>(feed.order());
            feed.pages.clear(); feed.pages.addAll(order); feed.fresh.clear();
            if (gone(gen)) return;
            if (answered) { feed.loaded = System.currentTimeMillis(); dirty = true; }
            continues = answered && feed.hasMore() && round < 5;
        }
        // A filter that leaves little of every page: the next pages follow until the screen is full.
        if (continues && titles(q, 0).size() < wanted) { notifyChanged(); scan(q, true, gen, wanted, round + 1); return; }
        synchronized (this) { if (gone(gen)) return; running = null; }
        notifyChanged(); next();
    }
    /** A film page is read again when nothing is known about its player or its episodes are old. */
    private static boolean needsDetails(MovieCatalog.Entry e) {
        if (!e.detailed) return true;
        if (e.series) return e.episodeSchema < 2 || System.currentTimeMillis() - e.episodesUpdated >= FRESH;
        return e.embed.isEmpty() && (e.provider.equals("NINE") || e.provider.equals("ALL"));
    }
    void details(MovieCatalog.Movie movie, Found done) {
        List<Callable<MovieCatalog.Entry>> work = new ArrayList<>();
        for (MovieCatalog.Entry e : movie.sources) if (needsDetails(e)) work.add(() -> {
            Document doc = fetcher.fetch(e.page);
            return MovieSources.Provider.valueOf(e.provider).owns(doc.location()) ? MovieSources.detail(e, doc) : null;
        });
        together(movie, work, done);
    }
    void seasonDetails(MovieCatalog.Movie movie, int season, Found done) {
        List<Callable<MovieCatalog.Entry>> work = new ArrayList<>();
        for (MovieCatalog.Entry source : movie.sources) {
            boolean missing = false;
            for (MovieCatalog.SeasonLink link : source.seasons) missing |= link.number == season && !link.loaded;
            if (missing) work.add(() -> season(source, season));
        }
        together(movie, work, done);
    }
    private MovieCatalog.Entry season(MovieCatalog.Entry source, int season) {
        MovieCatalog.Entry updated = source.copy(true);
        for (int i = 0; i < updated.seasons.size(); i++) {
            MovieCatalog.SeasonLink link = updated.seasons.get(i);
            if (link.number != season || link.loaded) continue;
            try {
                Document doc = fetcher.fetch(link.page);
                if (!MovieSources.Provider.valueOf(source.provider).owns(doc.location())) continue;
                MovieCatalog.Entry child = source.copy(false); child.page = link.page;
                child = MovieSources.detail(child, doc);
                Set<String> seen = new HashSet<>(); for (MovieCatalog.Episode ep : updated.episodes) seen.add(ep.page);
                for (MovieCatalog.Episode ep : child.episodes) if (seen.add(ep.page)) updated.episodes.add(new MovieCatalog.Episode(ep.name, ep.page, ep.embed, ep.season < 0 ? season : ep.season, ep.number));
                updated.seasons.set(i, new MovieCatalog.SeasonLink(season, link.page, true));
            } catch (Exception ignored) { } // this site has no such season now; the others may
        }
        return updated;
    }
    /** Asks all sources of a title at once and answers when the last one is ready, or a slow one has been waited for long enough. */
    private void together(MovieCatalog.Movie movie, List<Callable<MovieCatalog.Entry>> work, Found done) {
        if (closed) return;
        AtomicInteger left = new AtomicInteger(work.size()); AtomicBoolean given = new AtomicBoolean();
        Runnable answer = () -> { if (!closed && given.compareAndSet(false, true)) sorter.execute(() -> { MovieCatalog.Movie updated = find(movie); ui.post(() -> { if (!closed) done.ready(updated); }); }); };
        if (work.isEmpty()) { answer.run(); return; }
        ui.postDelayed(answer, 9000);
        for (Callable<MovieCatalog.Entry> one : work) open.execute(() -> {
            try { MovieCatalog.Entry detail = one.call(); if (detail != null) synchronized (this) { entries.put(detail.page, detail); dirty = true; } }
            catch (Exception ignored) { } // the listing keeps what is already known about it
            finally { if (left.decrementAndGet() == 0) { ui.removeCallbacks(answer); answer.run(); } }
        });
    }
    /** The title as it is known now, with all its sources. Not for the UI thread. */
    MovieCatalog.Movie find(MovieCatalog.Movie old) {
        List<MovieCatalog.Entry> all; Set<String> pages = new HashSet<>();
        for (MovieCatalog.Entry e : old.sources) pages.add(e.page);
        synchronized (this) { all = new ArrayList<>(entries.values()); }
        for (MovieCatalog.Movie m : MovieCatalog.merge(all)) for (MovieCatalog.Entry e : m.sources) if (pages.contains(e.page)) return m;
        return old;
    }
    private void put(MovieCatalog.Entry e, long added) {
        MovieCatalog.Entry old = entries.remove(e.page); // and back at the end: the longest unseen is dropped first
        if (old != null && old.detailed) {
            MovieCatalog.Entry copy = old.copy(true); copy.bgAudio |= e.bgAudio; copy.bgSubs |= e.bgSubs; copy.genres.addAll(e.genres); e = copy;
        } else if (old != null) { e.added = old.added; e.genres.addAll(old.genres); e.bgAudio |= old.bgAudio; e.bgSubs |= old.bgSubs; }
        else e.added = added;
        entries.put(e.page, e);
        while (entries.size() > LIMIT) entries.remove(entries.keySet().iterator().next());
    }
    private final Runnable publish = () -> { if (!closed && listener != null) listener.changed(); };
    private void notifyChanged() { ui.removeCallbacks(publish); ui.postDelayed(publish, busy() ? 250 : 0); }

    // ---- on the box ----

    /** Read title by title: the whole file as one text would need too much memory on weak boxes. */
    private void load() {
        Map<String, Feed> read = new LinkedHashMap<>();
        try (JsonReader in = new JsonReader(new InputStreamReader(new BufferedInputStream(cache.openRead(), 1 << 16), StandardCharsets.UTF_8))) {
            in.beginObject();
            while (in.hasNext()) switch (in.nextName()) {
                case "entries":
                    in.beginArray();
                    while (in.hasNext()) {
                        MovieCatalog.Entry e = decodeEntry((JSONObject) json(in));
                        try { if (MovieSources.isTitle(MovieSources.Provider.valueOf(e.provider), e.page)) synchronized (this) { if (!entries.containsKey(e.page)) entries.put(e.page, e); } } catch (IllegalArgumentException ignored) { }
                    }
                    in.endArray(); break;
                case "categories":
                    JSONObject links = (JSONObject) json(in);
                    for (MovieSources.Provider site : MovieSources.Provider.values()) {
                        JSONObject item = links.optJSONObject(site.name()); if (item == null) continue;
                        Map<String, String> map = new LinkedHashMap<>();
                        for (Iterator<String> keys = item.keys(); keys.hasNext(); ) { String key = keys.next(); if (site.owns(item.optString(key))) map.put(key, item.optString(key)); }
                        synchronized (this) { categories.put(site.name(), map); }
                    }
                    break;
                case "feeds":
                    JSONObject saved = (JSONObject) json(in);
                    for (Iterator<String> keys = saved.keys(); keys.hasNext(); ) {
                        String key = keys.next(); JSONObject item = saved.getJSONObject(key); Feed feed = new Feed();
                        feed.loaded = item.optLong("loaded"); JSONArray pages = item.getJSONArray("pages"); for (int i = 0; i < pages.length(); i++) feed.pages.add(pages.getString(i));
                        JSONObject cursors = item.getJSONObject("cursors"); for (Iterator<String> slots = cursors.keys(); slots.hasNext(); ) { String slot = slots.next(); feed.cursors.put(slot, cursors.getString(slot)); }
                        read.put(key, feed);
                    }
                    break;
                default: in.skipValue();
            }
        } catch (Exception ignored) { } // a missing or broken file is replaced by the next refresh
        synchronized (this) { for (Map.Entry<String, Feed> pair : read.entrySet()) if (!feeds.containsKey(pair.getKey())) feeds.put(pair.getKey(), pair.getValue()); }
    }
    private static Object json(JsonReader in) throws IOException, JSONException {
        switch (in.peek()) {
            case BEGIN_OBJECT: JSONObject object = new JSONObject(); in.beginObject(); while (in.hasNext()) object.put(in.nextName(), json(in)); in.endObject(); return object;
            case BEGIN_ARRAY: JSONArray array = new JSONArray(); in.beginArray(); while (in.hasNext()) array.put(json(in)); in.endArray(); return array;
            case BOOLEAN: return in.nextBoolean();
            case NUMBER: return in.nextLong();
            case NULL: in.nextNull(); return JSONObject.NULL;
            default: return in.nextString();
        }
    }
    private void save() {
        List<MovieCatalog.Entry> all; JSONObject saved = new JSONObject(), links = new JSONObject();
        FileOutputStream out = null;
        try {
            synchronized (this) {
                all = new ArrayList<>(entries.values());
                for (Map.Entry<String, Feed> pair : feeds.entrySet()) {
                    Feed feed = pair.getValue(); if (feed.loaded == 0) continue;
                    // A very long list begins again from its first page after a restart.
                    boolean whole = feed.pages.size() <= FEED_PAGES;
                    saved.put(pair.getKey(), new JSONObject().put("loaded", whole ? feed.loaded : 0).put("pages", new JSONArray(whole ? feed.pages : feed.pages.subList(0, FEED_PAGES))).put("cursors", new JSONObject(feed.cursors)));
                }
                for (Map.Entry<String, Map<String, String>> pair : categories.entrySet()) links.put(pair.getKey(), new JSONObject(pair.getValue()));
            }
            out = cache.startWrite();
            Writer text = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8), 1 << 16);
            text.write("{\"categories\":" + links + ",\"feeds\":" + saved + ",\"entries\":[");
            for (int i = 0; i < all.size(); i++) { if (i > 0) text.write(','); text.write(encodeEntry(all.get(i)).toString()); }
            text.write("]}"); text.flush();
            cache.finishWrite(out);
        } catch (Exception ex) { if (out != null) cache.failWrite(out); return; }
        try {
            JSONArray first = new JSONArray();
            for (MovieCatalog.Movie m : titles(new Query("", 0, "", 1, 0), 0)) { if (m.poster().isEmpty()) continue; MovieCatalog.Entry e = m.main().copy(false); e.poster = m.poster(); e.description = ""; first.put(encodeEntry(e)); if (first.length() == 24) break; }
            if (first.length() > 0) { out = home.startWrite(); out.write(first.toString().getBytes(StandardCharsets.UTF_8)); home.finishWrite(out); }
        } catch (Exception ex) { if (out != null) home.failWrite(out); }
    }
    private static AtomicFile homeFile(Context context) { return new AtomicFile(new File(context.getFilesDir(), "movies-home.json")); }
    /** The newest films for the first screen, from a small file, without the whole catalogue. Not for the UI thread. */
    static List<MovieCatalog.Movie> newest(Context context) {
        List<MovieCatalog.Movie> out = new ArrayList<>();
        try {
            JSONArray list = new JSONArray(new String(homeFile(context).readFully(), StandardCharsets.UTF_8));
            for (int i = 0; i < list.length(); i++) { MovieCatalog.Movie m = new MovieCatalog.Movie(); m.sources.add(decodeEntry(list.getJSONObject(i))); out.add(m); }
        } catch (Exception ignored) { }
        return out;
    }
    static JSONObject encodeEntry(MovieCatalog.Entry e) {
        JSONObject o = new JSONObject();
        try {
            if (!e.episodes.isEmpty()) { JSONArray list = new JSONArray(); for (MovieCatalog.Episode ep : e.episodes) list.put(new JSONObject().put("name", ep.name).put("page", ep.page).put("embed", ep.embed).put("season", ep.season).put("number", ep.number)); o.put("episodes", list); }
            if (!e.seasons.isEmpty()) { JSONArray list = new JSONArray(); for (MovieCatalog.SeasonLink s : e.seasons) list.put(new JSONObject().put("number", s.number).put("page", s.page).put("loaded", s.loaded)); o.put("seasons", list); }
            o.put("provider", e.provider).put("page", e.page).put("title", e.title).put("original", e.original).put("poster", e.poster).put("description", e.description)
                    .put("imdb", e.imdb).put("tmdb", e.tmdb).put("embed", e.embed).put("year", e.year).put("audio", e.bgAudio).put("subs", e.bgSubs).put("detailed", e.detailed)
                    .put("series", e.series).put("added", e.added).put("episodeSchema", e.episodeSchema).put("episodesUpdated", e.episodesUpdated).put("genres", new JSONArray(e.genres));
        } catch (JSONException impossible) { throw new IllegalStateException(impossible); }
        return o;
    }
    static MovieCatalog.Entry decodeEntry(JSONObject o) {
        MovieCatalog.Entry e = new MovieCatalog.Entry();
        e.provider = o.optString("provider"); e.page = o.optString("page"); e.title = o.optString("title"); e.original = o.optString("original"); e.poster = o.optString("poster");
        e.description = o.optString("description"); e.imdb = o.optString("imdb"); e.tmdb = o.optString("tmdb"); e.embed = o.optString("embed");
        JSONArray episodes = o.optJSONArray("episodes");
        for (int i = 0; episodes != null && i < episodes.length(); i++) { JSONObject ep = episodes.optJSONObject(i); if (ep != null) e.episodes.add(new MovieCatalog.Episode(ep.optString("name"), ep.optString("page"), ep.optString("embed"), ep.optInt("season", -1), ep.optInt("number", MovieEpisodes.number(ep.optString("name"))))); }
        JSONArray seasons = o.optJSONArray("seasons");
        for (int i = 0; seasons != null && i < seasons.length(); i++) { JSONObject s = seasons.optJSONObject(i); if (s != null) e.seasons.add(new MovieCatalog.SeasonLink(s.optInt("number", -1), s.optString("page"), s.optBoolean("loaded"))); }
        e.episodeSchema = o.optInt("episodeSchema"); e.episodesUpdated = o.optLong("episodesUpdated");
        e.year = o.optInt("year"); e.bgAudio = o.optBoolean("audio"); e.bgSubs = o.optBoolean("subs"); e.detailed = o.optBoolean("detailed"); e.series = o.optBoolean("series"); e.added = o.optLong("added");
        JSONArray genres = o.optJSONArray("genres"); for (int i = 0; genres != null && i < genres.length(); i++) e.genres.add(MovieSources.genreName(genres.optString(i)));
        return e;
    }
    void close() {
        synchronized (this) { closed = true; ++generation; listener = null; if (dirty) disk.execute(this::save); }
        disk.shutdown(); sorter.shutdownNow(); net.shutdownNow(); open.shutdownNow(); ui.removeCallbacksAndMessages(null);
    }
}
