package com.example.tvsites;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.GZIPOutputStream;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class EpgLoaderTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private final List<String> requests = Collections.synchronizedList(new ArrayList<>());
    private ServerSocket server;
    private Thread serving;

    private static byte[] file(String channel, String title) throws IOException {
        SimpleDateFormat time = new SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US);
        long hour = 3600000L, start = System.currentTimeMillis() / hour * hour;
        StringBuilder xml = new StringBuilder("<tv><channel id='c'><display-name>" + channel + "</display-name></channel>");
        for (int i = 0; i < 30; i++) xml.append("<programme channel='c' start='").append(time.format(new Date(start + i * hour))).append("' stop='")
                .append(time.format(new Date(start + (i + 1) * hour))).append("'><title>").append(title).append(' ').append(i).append("</title></programme>");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream zip = new GZIPOutputStream(out)) { zip.write(xml.append("</tv>").toString().getBytes(StandardCharsets.UTF_8)); }
        return out.toByteArray();
    }
    @Before public void serve() throws Exception {
        final byte[] bg = file("BG - bTV", "Предаване"), tr = file("TR - Kanal D", "Dizi");
        server = new ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"));
        serving = new Thread(() -> { while (!server.isClosed()) try (Socket s = server.accept()) {
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream())); String path = in.readLine().split(" ")[1];
            for (String line; (line = in.readLine()) != null && !line.isEmpty(); ) { }
            requests.add(path); byte[] body = path.equals("/bg") ? bg : path.equals("/tr") ? tr : new byte[0];
            OutputStream out = s.getOutputStream();
            out.write(("HTTP/1.1 " + (body.length > 0 ? "200 OK" : "404 Not Found") + "\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            out.write(body); out.flush();
        } catch (IOException closed) { return; } });
        serving.setDaemon(true); serving.start();
    }
    /** Waits for the server to end: until then it may still answer one more request. */
    @After public void stop() throws Exception { server.close(); serving.join(); }

    private static final class Answer { EpgGuide guide; String error; boolean last; }
    private interface Work { void run(EpgLoader loader, EpgLoader.Callback callback); }
    private List<Answer> answers(String turkish, Work work) throws Exception {
        String base = "http://127.0.0.1:" + server.getLocalPort();
        BlockingQueue<Answer> queue = new LinkedBlockingQueue<>(); List<Answer> all = new ArrayList<>();
        work.run(new EpgLoader(base + "/bg", base + turkish), (guide, error, last) -> { Answer a = new Answer(); a.guide = guide; a.error = error; a.last = last; queue.add(a); });
        do { Answer a = queue.poll(10, TimeUnit.SECONDS); assertNotNull("no answer", a); all.add(a); } while (!all.get(all.size() - 1).last);
        return all;
    }

    @Test public void bulgarianGuideComesFirstThenTurkishAndTheSmallFilesAreReused() throws Exception {
        List<String> names = Arrays.asList("bTV", "Kanal D"); long now = System.currentTimeMillis();
        List<Answer> first = answers("/tr", (loader, done) -> loader.load(folder.getRoot(), names, done));
        assertEquals(2, first.size());
        assertNotNull(first.get(0).guide.current("bTV", now)); assertNull(first.get(0).guide.current("Kanal D", now));
        assertEquals("Dizi 0", first.get(1).guide.current("Kanal D", now).title); assertNull(first.get(1).error);
        assertEquals(EpgGuide.SHORT, first.get(1).guide.all("bTV").size());
        assertEquals(Arrays.asList("/bg", "/tr"), requests);
        List<Answer> second = answers("/tr", (loader, done) -> loader.load(folder.getRoot(), names, done));
        assertEquals(1, second.size()); assertNotNull(second.get(0).guide.current("Kanal D", now)); assertEquals(2, requests.size());
        List<Answer> days = answers("/tr", (loader, done) -> loader.loadDays(folder.getRoot(), done));
        assertEquals(30, days.get(0).guide.all("Kanal D").size());
        assertEquals(EpgGuide.SHORT, answers("/tr", (loader, done) -> loader.loadMini(folder.getRoot(), done)).get(0).guide.all("bTV").size());
    }
    @Test public void missingTurkishGuideDoesNotSpoilTheBulgarianOne() throws Exception {
        List<String> names = Arrays.asList("bTV", "Kanal D");
        List<Answer> all = answers("/missing", (loader, done) -> loader.load(folder.getRoot(), names, done));
        Answer last = all.get(all.size() - 1); assertNull(last.error); assertNotNull(last.guide.current("bTV", System.currentTimeMillis()));
        assertEquals(1, answers("/missing", (loader, done) -> loader.load(folder.getRoot(), names, done)).size());
        assertEquals("one attempt is enough until the next download", 2, requests.size());
    }
    @Test public void onlyBulgarianChannelsNeedOneFile() throws Exception {
        assertEquals(1, answers("/tr", (loader, done) -> loader.load(folder.getRoot(), Collections.singletonList("bTV"), done)).size());
        assertEquals(Collections.singletonList("/bg"), requests);
    }
    @Test public void noNetworkAndNoFileIsReportedInWords() throws Exception {
        stop();
        List<Answer> all = answers("/tr", (loader, done) -> loader.load(folder.getRoot(), Collections.singletonList("bTV"), done));
        assertNull(all.get(0).guide); assertNotNull(all.get(0).error);
        assertNull(answers("/tr", (loader, done) -> loader.loadMini(folder.getRoot(), done)).get(0).guide);
    }
    @Test public void storedGuideIsShownWhileANewOneIsDownloaded() throws Exception {
        List<String> names = Collections.singletonList("bTV"); File bg = new File(folder.getRoot(), "epg-bg.xml.gz");
        answers("/tr", (loader, done) -> loader.load(folder.getRoot(), names, done));
        for (String file : new String[]{"epg-bg.xml.gz", "epg-mini.txt", "epg-days.txt"}) assertTrue(new File(folder.getRoot(), file).setLastModified(System.currentTimeMillis() - 7 * 3600000L));
        List<Answer> all = answers("/tr", (loader, done) -> loader.load(folder.getRoot(), names, done));
        assertEquals(2, all.size()); assertNotNull(all.get(0).guide.current("bTV", System.currentTimeMillis())); assertEquals(2, requests.size());
        // Without a network the stored programme stays, with a note.
        stop(); assertTrue(bg.setLastModified(System.currentTimeMillis() - 7 * 3600000L));
        all = answers("/tr", (loader, done) -> loader.load(folder.getRoot(), names, done));
        assertNotNull(all.get(all.size() - 1).guide.current("bTV", System.currentTimeMillis())); assertNotNull(all.get(all.size() - 1).error);
    }
}
