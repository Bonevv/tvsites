package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.util.*;
import android.view.View;
import java.io.*;
import java.lang.ref.WeakReference;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

/** Posters and programme pictures: two downloads at a time, every picture only once, bounded memory and disk. */
final class MovieArtwork {
    private static MovieArtwork shared;
    static synchronized MovieArtwork get(Context context) { if (shared == null) shared = new MovieArtwork(context.getApplicationContext()); return shared; }

    /** A picture ready to be drawn. */
    static final class Picture {
        final Bitmap bitmap;
        private final BitmapShader shader;
        private final Matrix matrix = new Matrix();
        Picture(Bitmap bitmap) { this.bitmap = bitmap; shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); }
        /** Fills the rounded edges; what does not fit is cut equally on both sides. */
        void draw(Canvas canvas, Paint paint, RectF edges, float radius) {
            float scale = Math.max(edges.width() / bitmap.getWidth(), edges.height() / bitmap.getHeight());
            matrix.setScale(scale, scale);
            matrix.postTranslate(edges.centerX() - bitmap.getWidth() * scale / 2f, edges.centerY() - bitmap.getHeight() * scale / 2f);
            shader.setLocalMatrix(matrix);
            paint.setColor(0xFFFFFFFF); paint.setFilterBitmap(true); paint.setShader(shader);
            canvas.drawRoundRect(edges, radius, radius, paint);
            paint.setShader(null);
        }
    }

    /** Widths in which pictures are kept, and the ones in which the film database offers its posters. */
    private static final int[] WIDTHS = {230, 342, 500, 780, 1280}, OFFERED = {342, 500, 780, 1280};
    private static final int QUEUE = 48, DOWNLOAD_LIMIT = 3 * 1024 * 1024;
    private static final long RETRY_MS = 120000, DISK_LIMIT = 24L * 1024 * 1024;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final File directory;
    private final LruCache<String, Picture> memory = new LruCache<String, Picture>((int) Math.min(12L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 12)) {
        @Override protected int sizeOf(String key, Picture picture) { return picture.bitmap.getByteCount(); }
    };
    // The two maps are used only on the main thread.
    private final Map<String, Task> pending = new HashMap<>();
    private final Map<String, Long> failures = new HashMap<>();
    /** The newest request comes first: it belongs to what is on the screen now. */
    private final LinkedBlockingDeque<Runnable> queue = new LinkedBlockingDeque<Runnable>() {
        @Override public boolean offer(Runnable task) { return offerFirst(task); }
    };
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(2, 2, 20, TimeUnit.SECONDS, queue, task -> {
        Thread thread = new Thread(task, "artwork"); thread.setDaemon(true); thread.setPriority(Thread.MIN_PRIORITY); return thread;
    });
    private int saved;

    private MovieArtwork(Context context) { directory = new File(context.getCacheDir(), "movie-posters"); worker.allowCoreThreadTimeOut(true); }

    /** The picture when it is ready. Otherwise it is fetched, and the view is drawn again as soon as it is there; until then the same picture in another size is used if there is one. */
    Picture get(String url, int width, View waiter) {
        if (url.isEmpty() || width <= 0) return null;
        int size = nearest(WIDTHS, width / 1.15f);
        String key = size + " " + url;
        Picture ready = memory.get(key);
        if (ready != null) return ready;
        for (int w : WIDTHS) if (ready == null && w != size) ready = memory.get(w + " " + url);
        Long failed = failures.get(url);
        if (failed != null && SystemClock.uptimeMillis() - failed < RETRY_MS) return ready;
        Task task = pending.get(key);
        if (task == null) {
            if (queue.size() >= QUEUE) { Runnable oldest = queue.pollLast(); if (oldest instanceof Task) pending.remove(((Task) oldest).key); }
            task = new Task(key, url, size);
            pending.put(key, task); worker.execute(task);
        }
        for (WeakReference<View> view : task.waiters) if (view.get() == waiter) return ready;
        task.waiters.add(new WeakReference<>(waiter));
        return ready;
    }
    private static int nearest(int[] sizes, float width) { for (int size : sizes) if (size >= width) return size; return sizes[sizes.length - 1]; }
    /** Frees the memory, for example before a video starts. The files stay on the box. */
    void clear() {
        for (Task task : pending.values()) task.cancelled = true;
        pending.clear(); queue.clear(); memory.evictAll();
    }

    private final class Task implements Runnable {
        final String key, url;
        final int width;
        final List<WeakReference<View>> waiters = new ArrayList<>();
        volatile boolean cancelled;
        Task(String key, String url, int width) { this.key = key; this.url = url; this.width = width; }
        @Override public void run() {
            Bitmap result = null;
            try {
                File file = new File(directory, name(key) + ".jpg");
                if (file.isFile()) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inPreferredConfig = Bitmap.Config.RGB_565;
                    result = BitmapFactory.decodeFile(file.getPath(), options);
                    if (result != null) file.setLastModified(System.currentTimeMillis());
                }
                if (result == null && !cancelled) {
                    result = decode(download(), width);
                    if (result != null) save(file, result);
                }
            } catch (Exception | OutOfMemoryError ignored) {
                // A missing picture is replaced by a drawn one.
            }
            final Bitmap bitmap = result;
            ui.post(() -> {
                if (pending.get(key) != this) return;
                pending.remove(key);
                if (bitmap == null) { if (failures.size() > 200) failures.clear(); failures.put(url, SystemClock.uptimeMillis()); return; }
                memory.put(key, new Picture(bitmap));
                for (WeakReference<View> waiter : waiters) { View view = waiter.get(); if (view != null && view.isAttachedToWindow()) view.invalidate(); }
            });
        }
        private byte[] download() throws IOException {
            // The film database keeps every poster in several sizes.
            String address = url.replaceFirst("(image\\.tmdb\\.org/t/p/)[^/]+/", "$1w" + nearest(OFFERED, width) + "/");
            HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setConnectTimeout(6000); connection.setReadTimeout(8000);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (InputStream in = connection.getInputStream()) {
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) != -1; ) {
                    if (cancelled || bytes.size() + n > DOWNLOAD_LIMIT) throw new IOException("picture");
                    bytes.write(buffer, 0, n);
                }
            } finally { connection.disconnect(); }
            return bytes.toByteArray();
        }
    }
    private static Bitmap decode(byte[] data, int width) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) return null;
        options.inSampleSize = 1;
        while (options.outWidth / (options.inSampleSize * 2) >= width) options.inSampleSize *= 2;
        options.inJustDecodeBounds = false; options.inPreferredConfig = Bitmap.Config.RGB_565;
        Bitmap image = BitmapFactory.decodeByteArray(data, 0, data.length, options);
        if (image == null || image.getWidth() <= width * 1.2f) return image;
        return Bitmap.createScaledBitmap(image, width, Math.max(1, Math.round(image.getHeight() * width / (float) image.getWidth())), true);
    }
    private void save(File file, Bitmap image) {
        directory.mkdirs();
        AtomicFile target = new AtomicFile(file);
        FileOutputStream out = null;
        try { out = target.startWrite(); image.compress(Bitmap.CompressFormat.JPEG, 82, out); target.finishWrite(out); }
        catch (IOException e) { if (out != null) target.failWrite(out); }
        synchronized (this) { if (saved++ % 25 != 0) return; } // the folder is checked now and then, not after every picture
        File[] files = directory.listFiles();
        if (files == null) return;
        long total = 0;
        for (File f : files) total += f.length();
        if (total <= DISK_LIMIT) return;
        final Map<File, Long> used = new HashMap<>(); // the times may change while the files are being sorted
        for (File f : files) used.put(f, f.lastModified());
        Arrays.sort(files, Comparator.comparing(used::get));
        for (File f : files) { long size = f.length(); if (f.delete()) total -= size; if (total <= DISK_LIMIT * 3 / 4) break; }
    }
    private static String name(String key) throws Exception {
        StringBuilder name = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(key.getBytes("UTF-8"))) name.append(String.format(Locale.ROOT, "%02x", b & 255));
        return name.toString();
    }
}
