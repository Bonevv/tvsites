package com.example.tvsites;

import android.content.SharedPreferences;
import java.util.*;

/** Programmes the user wants to be reminded of. They are kept on the box, but the reminder comes only while the app is open. */
final class TvReminders {
    static final class Item {
        final long start, end;
        final String id, channel, title;
        Item(long start, long end, String id, String channel, String title) { this.start = start; this.end = end; this.id = id; this.channel = channel; this.title = title; }
    }
    private static final String KEY = "tvreminders";
    /** The card appears a minute before the beginning, or later when the app was closed at that moment. */
    static final long BEFORE = 60000, LATEST = 10 * 60000;
    private final SharedPreferences prefs;
    private final List<Item> items = new ArrayList<>();

    TvReminders(SharedPreferences prefs) {
        this.prefs = prefs;
        for (String line : prefs.getString(KEY, "").split("\n")) {
            String[] f = line.split("\t", -1);
            if (f.length == 5) try { items.add(new Item(Long.parseLong(f[0]), Long.parseLong(f[1]), f[2], f[3], f[4])); } catch (NumberFormatException ignored) { }
        }
    }
    List<Item> list() { return Collections.unmodifiableList(items); }
    boolean has(String id, long start) { for (Item item : items) if (item.start == start && item.id.equals(id)) return true; return false; }
    /** Adds the programme, or removes it when it is already there. */
    void toggle(String id, String channel, EpgGuide.Event event) {
        if (!items.removeIf(item -> item.start == event.start && item.id.equals(id))) items.add(new Item(event.start, event.end, id, clean(channel), clean(event.title)));
        items.sort(Comparator.comparingLong(item -> item.start));
        save();
    }
    /** The programme that starts now. It is returned once; what is long past is forgotten. */
    Item due(long now) {
        Item found = null;
        for (Iterator<Item> it = items.iterator(); it.hasNext(); ) {
            Item item = it.next();
            if (item.start - BEFORE > now) break;
            if (found != null) break; // the next one waits for the following check
            it.remove();
            if (now < Math.min(item.end, item.start + LATEST)) found = item;
        }
        if (found != null || prefs.getString(KEY, "").length() > 0 && items.isEmpty()) save();
        return found;
    }
    private static String clean(String text) { return text.replace('\t', ' ').replace('\n', ' '); }
    private void save() {
        StringBuilder out = new StringBuilder();
        for (Item item : items) out.append(item.start).append('\t').append(item.end).append('\t').append(item.id).append('\t').append(item.channel).append('\t').append(item.title).append('\n');
        prefs.edit().putString(KEY, out.toString()).apply();
    }
}
