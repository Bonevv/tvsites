package com.example.tvsites;

import android.graphics.*;
import android.text.TextPaint;
import android.view.View;
import java.util.*;

/** Draws the cards of radio stations and of websites: their own colour, the icon of the site when it is there, and the name. */
final class ModuleBrowser implements TvShelf.Painter {
    /** Icon of a website from memory, or null; the view is drawn again when it arrives. */
    interface Icons { Bitmap icon(String host, View waiter); }
    /** Size of a card in layout units; bigger ones are the same card enlarged. */
    static final float WIDTH = 270, HEIGHT = 150;
    private static final int[] TONES = {0xFF22527A, 0xFF1F5F66, 0xFF4A3A78, 0xFF6A3A50, 0xFF5F5230, 0xFF2F5A42};

    private final Icons icons;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint name = new TextPaint(Paint.ANTI_ALIAS_FLAG), line = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Shader shade = new LinearGradient(0, 0, WIDTH, HEIGHT, new int[]{0x30FFFFFF, 0x00000000, 0x80000000}, new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP);
    private final Map<String, String[]> texts = new HashMap<>();

    ModuleBrowser(Icons icons) {
        this.icons = icons;
        name.setTypeface(TvTheme.font(true)); name.setTextSize(28); name.setColor(TvTheme.TEXT);
        line.setTypeface(TvTheme.font(false)); line.setTextSize(17); line.setColor(0xCCF4F6F9);
    }

    /** Card of a website: {name, address, …}. */
    static TvShelf.Card site(String[] site, String address, String subtitle) {
        TvShelf.Card card = new TvShelf.Card(site[1], site[0], subtitle);
        card.image = address; card.data = site;
        return card;
    }
    static TvShelf.Card station(RadioStation station, String address, boolean favourite) {
        TvShelf.Card card = new TvShelf.Card(station.id, station.name, "");
        card.image = address; card.data = station; card.favourite = favourite;
        return card;
    }

    @Override public void picture(Canvas canvas, RectF edges, float radius, TvShelf.Card card, View row) {
        boolean radio = card.data instanceof RadioStation;
        int color = radio ? ((RadioStation) card.data).color : TONES[(card.image.hashCode() & 0x7fffffff) % TONES.length];
        draw(canvas, edges, radius, card.title, card.subtitle, card.image, color, radio, row);
    }
    void draw(Canvas canvas, RectF edges, float radius, RadioStation station, String host, View waiter) {
        draw(canvas, edges, radius, station.name, "", host, station.color, true, waiter);
    }
    private void draw(Canvas canvas, RectF edges, float radius, String title, String subtitle, String host, int color, boolean radio, View waiter) {
        float scale = edges.width() / WIDTH, height = edges.height() / scale, corner = radius / scale;
        canvas.save();
        canvas.translate(edges.left, edges.top); canvas.scale(scale, scale);
        box.set(0, 0, WIDTH, height);
        paint.setStyle(Paint.Style.FILL); paint.setColor(color); canvas.drawRoundRect(box, corner, corner, paint);
        paint.setColor(0xFFFFFFFF); paint.setShader(shade); canvas.drawRoundRect(box, corner, corner, paint); paint.setShader(null);
        if (radio) {
            // Waves from the corner; they end exactly at the edges of the card.
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(9); paint.setColor(0x17FFFFFF);
            for (float r = 38; r < height - 12; r += 30) { box.set(WIDTH - r, height - r, WIDTH + r, height + r); canvas.drawArc(box, 180, 90, false, paint); }
            paint.setStyle(Paint.Style.FILL);
        }
        Bitmap icon = host.isEmpty() ? null : icons.icon(host, waiter);
        if (icon != null) {
            box.set(16, 16, 62, 62); paint.setColor(0xFFF4F7FB); canvas.drawRoundRect(box, 10, 10, paint);
            box.inset(6, 6); paint.setColor(0xFFFFFFFF); canvas.drawBitmap(icon, null, box, paint);
        }
        String[] lines = texts.get(title);
        if (lines == null) { if (texts.size() > 300) texts.clear(); texts.put(title, lines = TvShelf.lines(title, name, WIDTH - 34, 2)); }
        float y = height - (subtitle.isEmpty() ? 20 : 42) - (lines.length - 1) * 30;
        for (String part : lines) { canvas.drawText(part, 17, y, name); y += 30; }
        if (!subtitle.isEmpty()) canvas.drawText(TvShelf.cut(subtitle, line, WIDTH - 34), 17, height - 17, line);
        canvas.restore();
    }
}
