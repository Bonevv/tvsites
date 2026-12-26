package com.example.tvsites;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collection;
import java.util.TreeSet;
import java.util.concurrent.*;
import java.util.zip.GZIPInputStream;

/**
 * One cancellable, on-demand XMLTV load. The big guides live only on disk. Two small files are prepared from them:
 * a short one for the home screen, the lists and the player, and one for three days, read only by the guide screen.
 */
final class EpgLoader {
    static final String URL_BG = "https://iptv-epg.org/files/epg-bg.xml.gz";
    static final String URL_TR = "https://iptv-epg.org/files/epg-tr.xml.gz";
    /** last is false when a more complete guide will follow from the same load. */
    interface Callback { void loaded(EpgGuide guide, String error, boolean last); }
    /** Reports how a load went and how long it took (for the diagnostics journal). */
    interface Timing { void done(String what, long millis); }
    private static final String MINI = "epg-mini.txt", DAYS = "epg-days.txt";
    private static final long HOUR = 60L * 60 * 1000;
    private volatile Timing timing;
    void setTiming(Timing value) { timing = value; }
    private void note(String what, long startNanos) {
        Timing t = timing;
        if (t != null) t.done(what, (System.nanoTime() - startNanos) / 1000000L);
    }
    private final String bulgarian, turkish;
    EpgLoader() { this(URL_BG, URL_TR); }
    EpgLoader(String bulgarian, String turkish) { this.bulgarian = bulgarian; this.turkish = turkish; }
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "tv-epg");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private volatile HttpURLConnection connection;
    private volatile boolean cancelled;

    /** Shows what is on the box, downloads what is old, prepares the small files and answers with the short guide. */
    void load(File directory, Collection<String> names, Callback callback) {
        worker.execute(() -> {
            long t0 = System.nanoTime();
            File bg = new File(directory, "epg-bg.xml.gz"), tr = new File(directory, "epg-tr.xml.gz");
            File mini = new File(directory, MINI), days = new File(directory, DAYS);
            boolean both = EpgGuide.wantsTurkish(names);
            String complete = "v2 " + namesKey(names), partial = complete + " bg";
            String warning = null;
            try {
                new File(directory, "epg-mini.json").delete(); // from older versions
                Small small = small(mini);
                boolean download = old(bg, 6 * HOUR);
                if (small != null && (download || !small.title.equals(complete))) answer(callback, small.guide, null, false);
                try { if (download) download(bulgarian, bg); }
                catch (IOException e) {
                    if (!bg.isFile()) throw e;
                    warning = "Показана е запазената програма. Няма връзка за обновяване.";
                }
                // The small files were written after the last download and for the same channels: nothing to unpack.
                boolean fresh = small != null && mini.lastModified() >= bg.lastModified() && days.lastModified() >= bg.lastModified();
                if (fresh && small.title.equals(complete)) {
                    note("малък файл", t0);
                    answer(callback, small.guide, warning, true);
                    return;
                }
                EpgGuide.Builder builder = new EpgGuide.Builder(names, System.currentTimeMillis());
                read(builder, bg, false);
                EpgGuide guide = builder.build();
                if (both) {
                    save(directory, guide, partial);
                    note("българска програма", t0);
                    answer(callback, guide.shortened(System.currentTimeMillis()), warning, false);
                    // The Turkish guide is an addition: when it is missing, everything else must still work.
                    try { if (old(tr, 24 * HOUR)) download(turkish, tr); } catch (IOException e) { if (cancelled) throw e; }
                    if (tr.isFile()) {
                        try { read(builder, tr, true); guide = builder.build(); }
                        catch (Exception e) { if (cancelled) throw e; }
                    }
                }
                save(directory, guide, complete);
                note("пълно четене", t0);
                answer(callback, guide.shortened(System.currentTimeMillis()), warning, true);
            } catch (Exception e) {
                answer(callback, null, "Програмата временно не е достъпна. Каналите могат да се гледат.", true);
            } finally { worker.shutdown(); }
        });
    }

    /** For use while a channel is playing: only a small file, never a big one and never the network. */
    void loadMini(File directory, Callback callback) { loadPrepared(MINI, directory, callback); }

    /** All three days, for the guide screen. */
    void loadDays(File directory, Callback callback) { loadPrepared(DAYS, directory, callback); }

    private void loadPrepared(String name, File directory, Callback callback) {
        worker.execute(() -> {
            long t0 = System.nanoTime();
            Small small = small(new File(directory, name));
            note(name.equals(DAYS) ? "програма за три дни" : "малък файл", t0);
            answer(callback, small == null ? null : small.guide, null, true);
            worker.shutdown();
        });
    }

    private void answer(Callback callback, EpgGuide guide, String error, boolean last) {
        if (!cancelled) callback.loaded(guide, error, last);
    }

    private static int namesKey(Collection<String> names) {
        TreeSet<String> keys = new TreeSet<>();
        for (String n : names) keys.add(EpgGuide.key(n));
        return keys.hashCode();
    }

    private static boolean old(File file, long maxAge) { return !file.isFile() || System.currentTimeMillis() - file.lastModified() > maxAge; }

    private void read(EpgGuide.Builder builder, File file, boolean turkish) throws Exception {
        try (InputStream in = new LimitedInputStream(new GZIPInputStream(new FileInputStream(file), 16384), 96L * 1024 * 1024)) {
            builder.read(in, turkish);
        } catch (Exception e) {
            if (!cancelled) file.delete(); // the next attempt must replace a damaged file
            throw e;
        }
    }

    private static final class Small {
        final String title;
        final EpgGuide guide;
        Small(String title, EpgGuide guide) { this.title = title; this.guide = guide; }
    }
    /** A small file, if it is whole. */
    private static Small small(File file) {
        if (!file.isFile() || file.length() > 16L * 1024 * 1024) return null;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"), 16384)) {
            String title = in.readLine();
            return title == null || !title.startsWith("v2 ") ? null : new Small(title, EpgGuide.read(in));
        } catch (IOException e) {
            return null;
        }
    }

    private void save(File directory, EpgGuide guide, String title) throws IOException {
        if (cancelled) throw new IOException("cancelled");
        write(new File(directory, DAYS), guide, title);
        write(new File(directory, MINI), guide.shortened(System.currentTimeMillis()), title);
    }

    private static void write(File file, EpgGuide guide, String title) {
        File temp = new File(file.getParentFile(), file.getName() + ".tmp");
        try {
            try (Writer out = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(temp), "UTF-8"), 16384)) {
                out.append(title).append('\n');
                guide.write(out);
            }
            if (!temp.renameTo(file)) temp.delete();
        } catch (IOException e) {
            temp.delete(); // without the small file the next reading is a full one again
        }
    }

    private void download(String address, File target) throws IOException {
        File temp = new File(target.getParentFile(), target.getName() + ".tmp");
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        connection = c;
        c.setConnectTimeout(12000); c.setReadTimeout(15000);
        c.setRequestProperty("Accept-Encoding", "identity");
        try {
            if (cancelled) throw new IOException("cancelled");
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            byte[] buffer = new byte[16384];
            try (InputStream in = new LimitedInputStream(c.getInputStream(), 16L * 1024 * 1024);
                 OutputStream out = new FileOutputStream(temp)) {
                for (int n; (n = in.read(buffer)) != -1; ) {
                    if (cancelled || Thread.currentThread().isInterrupted()) throw new IOException("cancelled");
                    out.write(buffer, 0, n);
                }
            }
            // The archive is checked before it replaces a file that works.
            try (InputStream in = new LimitedInputStream(new GZIPInputStream(new FileInputStream(temp), 16384), 96L * 1024 * 1024)) {
                while (in.read(buffer) != -1) if (cancelled) throw new IOException("cancelled");
            }
            if (!temp.renameTo(target)) throw new IOException("cache rename");
        } finally {
            c.disconnect(); connection = null; temp.delete();
        }
    }

    void cancel() {
        cancelled = true;
        worker.shutdownNow();
        HttpURLConnection c = connection;
        if (c != null) c.disconnect();
    }

    private static final class LimitedInputStream extends FilterInputStream {
        long remaining;
        LimitedInputStream(InputStream in, long limit) { super(in); remaining = limit; }
        @Override public int read() throws IOException {
            int value = in.read();
            if (value != -1 && --remaining < 0) throw new IOException("EPG too large");
            return value;
        }
        @Override public int read(byte[] b, int off, int len) throws IOException {
            int n = in.read(b, off, len);
            if (n > 0 && (remaining -= n) < 0) throw new IOException("EPG too large");
            return n;
        }
    }
}
