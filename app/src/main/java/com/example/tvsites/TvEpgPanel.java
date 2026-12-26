package com.example.tvsites;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** The programme of all channels by hours: buttons for the day, the selected programme and the table below. */
@android.annotation.SuppressLint("ViewConstructor")
final class TvEpgPanel extends LinearLayout {
    interface Actions {
        void watch(String id);
        void programme(String id, EpgGuide.Event event);
        boolean reminded(String id, EpgGuide.Event event);
        void logo(Canvas canvas, RectF edges, float radius, String name, View waiter);
    }
    private static final long MINUTE = 60000, HOUR = 60 * MINUTE, HALF = 30 * MINUTE, WINDOW = 3 * HOUR;
    private static final Locale BG = new Locale("bg");

    private static final class Row {
        final TvGuidePanel.Channel channel;
        final List<EpgGuide.Event> events;
        Row(TvGuidePanel.Channel channel, List<EpgGuide.Event> events) { this.channel = channel; this.events = events; }
    }
    private final float unit;
    private final Actions actions;
    private final LinearLayout chips;
    private final TextView title, times, about;
    private final TvArtwork picture;
    private final Table table;
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final List<TvGuidePanel.Channel> channels = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private EpgGuide guide;
    private String error;
    private boolean days, favourites;
    private final Runnable showPicture = this::showPicture;

    TvEpgPanel(Context context, float unit, Actions actions) {
        super(context);
        this.unit = unit; this.actions = actions;
        setOrientation(VERTICAL); setClipChildren(false); setClipToPadding(false);
        chips = TvTheme.buttons(context); chips.setPadding(px(54), 0, px(54), 0);
        addView(chips, new LayoutParams(LayoutParams.MATCH_PARENT, px(50)));
        LinearLayout head = new LinearLayout(context); head.setGravity(Gravity.CENTER_VERTICAL); head.setPadding(px(54), 0, px(54), 0);
        LinearLayout copy = new LinearLayout(context); copy.setOrientation(VERTICAL);
        title = TvTheme.line(context, unit, "", 34, TvTheme.TEXT, true); copy.addView(title);
        times = TvTheme.line(context, unit, "", 20, TvTheme.BLUE_LIGHT, false); copy.addView(times);
        about = TvTheme.text(context, unit, "", 19, TvTheme.MUTED, false); about.setMaxLines(2); about.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams al = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT); al.topMargin = px(4); copy.addView(about, al);
        head.addView(copy, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        picture = new TvArtwork(context, 10 * unit); picture.setVisibility(INVISIBLE);
        LayoutParams pl = new LayoutParams(px(214), px(120)); pl.leftMargin = px(30); head.addView(picture, pl);
        LayoutParams hl = new LayoutParams(LayoutParams.MATCH_PARENT, px(130)); hl.topMargin = px(12); hl.bottomMargin = px(12);
        addView(head, hl);
        table = new Table(context);
        addView(table, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
    }

    // ---- content ----

    void setChannels(List<TvGuidePanel.Channel> values, String preferredId) {
        channels.clear(); channels.addAll(values);
        fill(preferredId);
    }
    void setGuide(EpgGuide value, String error) { guide = value; this.error = error; fill(null); }
    /** The complete guide for three days replaces the short one. */
    void setDays(EpgGuide value) { days = true; setGuide(value, null); }
    boolean hasDays() { return days; }
    void refresh() { if (guide != null) { table.settle(); table.invalidate(); showSelection(); showChips(); } }
    /** Only channels that have a programme get a row. */
    private void fill(String preferredId) {
        String id = preferredId != null ? preferredId : table.row < rows.size() ? rows.get(table.row).channel.id : table.wanted;
        rows.clear();
        long now = System.currentTimeMillis();
        for (TvGuidePanel.Channel c : channels) {
            if (favourites && !c.favourite) continue;
            List<EpgGuide.Event> list = guide == null ? Collections.<EpgGuide.Event>emptyList() : guide.all(c.name);
            if (EpgGuide.indexAt(list, now) < list.size()) rows.add(new Row(c, list));
        }
        table.wanted = id; table.row = 0;
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).channel.id.equals(id)) table.row = i;
        table.settle(); table.place(false); table.describe(); showChips(); showSelection();
    }
    void focusEvents() { table.requestFocusFromTouch(); }
    void focusFilters() {
        for (int i = 0; i < chips.getChildCount(); i++) if (chips.getChildAt(i).isSelected()) { chips.getChildAt(i).requestFocusFromTouch(); return; }
        if (chips.getChildCount() > 0) chips.getChildAt(0).requestFocusFromTouch(); else focusEvents();
    }

    // ---- buttons for the day ----

    static String day(long time, long now) {
        Calendar a = Calendar.getInstance(), b = Calendar.getInstance();
        a.setTimeInMillis(time); b.setTimeInMillis(now);
        if (sameDay(a, b)) return "днес";
        b.add(Calendar.DAY_OF_MONTH, 1);
        return sameDay(a, b) ? "утре" : new SimpleDateFormat("EEEE", BG).format(new Date(time));
    }
    private static boolean sameDay(Calendar a, Calendar b) { return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR); }
    private static long at(long now, int days, int hour) {
        Calendar c = Calendar.getInstance(); c.setTimeInMillis(now); c.add(Calendar.DAY_OF_MONTH, days);
        c.set(Calendar.HOUR_OF_DAY, hour); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
    private void showChips() {
        long now = System.currentTimeMillis(), last = table.last();
        List<String> labels = new ArrayList<>(); List<Long> starts = new ArrayList<>();
        labels.add("Сега"); starts.add(0L);
        if (now < at(now, 0, 19)) { labels.add("Довечера"); starts.add(at(now, 0, 20)); }
        for (int d = 1; d <= 3; d++) for (int hour : new int[]{8, 20}) {
            long start = at(now, d, hour);
            if (start + HOUR > last) break;
            String name = day(start, now);
            labels.add(name.substring(0, 1).toUpperCase(BG) + name.substring(1) + (hour == 20 ? " вечер" : "")); starts.add(start);
        }
        boolean anyFavourite = favourites;
        for (TvGuidePanel.Channel c : channels) anyFavourite |= c.favourite;
        if (anyFavourite) { labels.add("★  Любими"); starts.add(-1L); }
        String signature = labels.toString();
        boolean other = !signature.equals(chips.getTag());
        if (other) {
            View focused = chips.getFocusedChild(); Object pressed = focused == null ? null : focused.getTag();
            chips.setTag(signature); chips.removeAllViews();
            for (int i = 0; i < labels.size(); i++) {
                final long start = starts.get(i);
                TextView chip = TvTheme.button(getContext(), unit, labels.get(i), false, () -> { if (start < 0) { favourites = !favourites; fill(null); } else table.jump(start); });
                chip.setTag(start);
                chip.setOnKeyListener((v, key, event) -> {
                    if (key != KeyEvent.KEYCODE_DPAD_DOWN) return false;
                    if (event.getAction() == KeyEvent.ACTION_DOWN) focusEvents();
                    return true;
                });
                LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, px(48)); if (i > 0) lp.leftMargin = px(start < 0 ? 30 : 10);
                chips.addView(chip, lp);
            }
            if (focused != null) { View same = chips.findViewWithTag(pressed); if (same == null) focusFilters(); else same.requestFocusFromTouch(); }
        }
        for (int i = 0; i < chips.getChildCount(); i++) {
            TextView chip = (TextView) chips.getChildAt(i); long start = (Long) chip.getTag();
            boolean chosen = start < 0 ? favourites : table.shows(start);
            if (chip.isSelected() != chosen || other) { chip.setSelected(chosen); TvTheme.chip(chip, unit, chosen); }
        }
    }

    // ---- the selected programme ----

    private void showSelection() {
        removeCallbacks(showPicture);
        if (rows.isEmpty()) {
            title.setText(guide != null ? favourites ? "Любимите канали нямат програма" : "Няма програма за каналите ти" : error == null ? "Програмата се зарежда…" : "Програмата не е достъпна");
            times.setText(error == null ? "" : error); about.setText(""); picture.setVisibility(INVISIBLE); return;
        }
        Row row = rows.get(table.row);
        EpgGuide.Event event = table.selected();
        long now = System.currentTimeMillis();
        if (event == null) { title.setText(row.channel.name); times.setText("Няма програма за този час"); about.setText(""); }
        else {
            title.setText(event.title); about.setText(event.description);
            String when = event.start <= now ? TvTheme.left(event.end - now) : (event.end - event.start) / MINUTE + " мин";
            times.setText(row.channel.name + "   ·   " + day(event.start, now) + ", " + clock.format(new Date(event.start)) + " – " + clock.format(new Date(event.end)) + "   ·   " + when
                    + (actions.reminded(row.channel.id, event) ? "   ·   ще ти напомня" : ""));
        }
        postDelayed(showPicture, 220);
    }
    private void showPicture() {
        EpgGuide.Event event = table.selected();
        picture.setVisibility(event == null || event.image.isEmpty() ? INVISIBLE : VISIBLE);
        picture.show(event == null ? "" : event.image);
    }
    @Override protected void onDetachedFromWindow() { removeCallbacks(showPicture); super.onDetachedFromWindow(); }
    private int px(float value) { return Math.round(value * unit); }

    // ---- the table ----

    private final class Table extends View {
        int row;
        String wanted;
        private long anchor, from, target; // what time is selected and what time is at the left edge
        private float scroll;
        private ValueAnimator movement;
        private boolean held;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint name = paint(21, true), time = paint(16, false), hour = paint(18, true);
        private final RectF box = new RectF();
        private final Map<EpgGuide.Event, String> cut = new IdentityHashMap<>();
        private final Map<EpgGuide.Event, Integer> cutTo = new IdentityHashMap<>();
        private float downX, downY;

        Table(Context context) {
            super(context);
            setFocusable(true); setFocusableInTouchMode(true); setClickable(true);
            if (android.os.Build.VERSION.SDK_INT >= 26) setDefaultFocusHighlightEnabled(false);
            anchor = System.currentTimeMillis(); from = target = first();
        }
        private TextPaint paint(float size, boolean bold) { TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG); p.setTextSize(size * unit); p.setTypeface(TvTheme.font(bold)); return p; }

        long first() { return System.currentTimeMillis() / HALF * HALF; }
        long last() { long end = 0; for (Row r : rows) end = Math.max(end, r.events.get(r.events.size() - 1).end); return end; }
        boolean shows(long start) { return start == 0 ? target <= first() : target == start; }
        EpgGuide.Event selected() {
            if (row >= rows.size()) return null;
            List<EpgGuide.Event> list = rows.get(row).events; int i = EpgGuide.indexAt(list, anchor);
            return i < list.size() && list.get(i).start <= anchor ? list.get(i) : null;
        }
        /** Time has passed or the guide is new: nothing before now can be selected. */
        void settle() {
            anchor = Math.max(anchor, System.currentTimeMillis());
            if (target < first()) from = target = first();
        }
        void jump(long start) {
            anchor = start == 0 ? System.currentTimeMillis() : start + 5 * MINUTE;
            target = Math.max(first(), start); place(true); changed();
        }
        private void changed() { showSelection(); showChips(); describe(); }
        void describe() { EpgGuide.Event e = selected(); setContentDescription(rows.isEmpty() ? "" : rows.get(row).channel.name + (e == null ? "" : ", " + clock.format(new Date(e.start)) + ", " + e.title)); }

        private int rowHeight() { return px(76); }
        private int ruler() { return px(38); }
        private float side() { return px(214); }
        private float scale() { return (getWidth() - side() - px(54)) / (float) WINDOW; }
        private float limit() { return Math.max(0, rows.size() * rowHeight() - (getHeight() - ruler())); }
        /** Moves the window to the selected row and hour. */
        void place(boolean animate) {
            final float top = Math.max(0, Math.min(limit(), row * rowHeight() - (getHeight() - ruler() - rowHeight()) / 2f)), oldTop = scroll;
            final long oldFrom = from, to = target;
            if (movement != null) movement.cancel();
            if (!animate || !isAttachedToWindow()) { scroll = top; from = to; invalidate(); return; }
            movement = ValueAnimator.ofFloat(0f, 1f);
            movement.setDuration(170); movement.setInterpolator(new DecelerateInterpolator());
            movement.addUpdateListener(a -> { float part = (Float) a.getAnimatedValue(); scroll = oldTop + (top - oldTop) * part; from = part == 1f ? to : oldFrom + (long) ((to - oldFrom) * (double) part); invalidate(); });
            movement.start();
        }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); cut.clear(); cutTo.clear(); place(false); }
        @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); if (movement != null) movement.cancel(); }
        @Override protected void onFocusChanged(boolean focused, int direction, Rect previous) { super.onFocusChanged(focused, direction, previous); invalidate(); }

        // ---- moving ----

        private void vertical(int step) {
            if (rows.isEmpty()) return;
            row = Math.max(0, Math.min(rows.size() - 1, row + step)); wanted = rows.get(row).channel.id;
            place(true); changed();
        }
        private void horizontal(int step) {
            if (rows.isEmpty()) return;
            List<EpgGuide.Event> list = rows.get(row).events;
            EpgGuide.Event event = selected();
            long begin = first(), end = target + WINDOW;
            if (step > 0) {
                // A long programme is passed hour by hour, so that the other channels are not skipped.
                if (event != null && event.end > end) target = Math.min(target + HOUR, event.end - HOUR) / HALF * HALF;
                else {
                    int next = EpgGuide.indexAt(list, event == null ? anchor : event.end);
                    if (next >= list.size()) return;
                    event = list.get(next); anchor = event.start + Math.min(MINUTE, (event.end - event.start) / 2);
                    if (event.start >= end - HALF) target = event.start / HALF * HALF - HOUR;
                }
            } else {
                if (event != null && event.start < target && target > begin) target = Math.max(begin, Math.max(target - HOUR, event.start / HALF * HALF));
                else {
                    int before = EpgGuide.indexAt(list, event == null ? anchor : event.start) - 1;
                    if (before < 0 || list.get(before).end <= System.currentTimeMillis()) return;
                    event = list.get(before); anchor = Math.max(System.currentTimeMillis(), event.start + Math.min(MINUTE, (event.end - event.start) / 2));
                    if (event.start < target) target = Math.max(begin, Math.max(event.start / HALF * HALF, target - 2 * HOUR));
                }
            }
            // The selected moment always stays inside the window.
            if (anchor < target) anchor = target + MINUTE; else if (anchor >= target + WINDOW) anchor = target + WINDOW - MINUTE;
            place(true); changed();
        }
        private void open() {
            if (rows.isEmpty()) return;
            Row r = rows.get(row); EpgGuide.Event event = selected();
            if (event == null || event.start <= System.currentTimeMillis()) actions.watch(r.channel.id); else actions.programme(r.channel.id, event);
        }
        private boolean ok(int key) { return key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER; }
        @Override public boolean onKeyDown(int key, KeyEvent event) {
            int page = Math.max(1, (getHeight() - ruler()) / rowHeight() - 1);
            switch (key) {
                case KeyEvent.KEYCODE_DPAD_UP: if (row == 0) { if (event.getRepeatCount() == 0) focusFilters(); } else vertical(-1); return true;
                case KeyEvent.KEYCODE_DPAD_DOWN: vertical(1); return true;
                case KeyEvent.KEYCODE_DPAD_LEFT: horizontal(-1); return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT: horizontal(1); return true;
                case KeyEvent.KEYCODE_PAGE_UP: case KeyEvent.KEYCODE_CHANNEL_UP: vertical(-page); return true;
                case KeyEvent.KEYCODE_PAGE_DOWN: case KeyEvent.KEYCODE_CHANNEL_DOWN: vertical(page); return true;
                default: break;
            }
            if (!ok(key)) return super.onKeyDown(key, event);
            if (event.getRepeatCount() == 0) { held = false; event.startTracking(); }
            else if (!held && (event.isLongPress() || event.getRepeatCount() == 10) && !rows.isEmpty()) { held = true; actions.programme(rows.get(row).channel.id, selected()); }
            return true;
        }
        @Override public boolean onKeyUp(int key, KeyEvent event) {
            if (!ok(key)) return super.onKeyUp(key, event);
            if (!held && event.isTracking() && !event.isCanceled()) open();
            held = false; return true;
        }
        @android.annotation.SuppressLint("ClickableViewAccessibility") // the table has its own meaning of a tap
        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) { downX = event.getX(); downY = event.getY(); return true; }
            if (event.getActionMasked() != MotionEvent.ACTION_UP || rows.isEmpty()) return true;
            float dx = event.getX() - downX, dy = event.getY() - downY, slop = px(24);
            requestFocusFromTouch();
            if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) { target = Math.max(first(), target - Math.round(dx / scale() / HALF) * HALF); anchor = Math.max(System.currentTimeMillis(), target + MINUTE); place(true); changed(); }
            else if (Math.abs(dy) > slop) vertical(-Math.round(dy / rowHeight()));
            else {
                int hit = (int) ((event.getY() - ruler() + scroll) / rowHeight());
                if (event.getY() < ruler() || hit >= rows.size()) return true;
                row = hit; if (event.getX() > side()) anchor = Math.max(System.currentTimeMillis(), from + (long) ((event.getX() - side()) / scale()));
                changed(); invalidate(); open();
            }
            return true;
        }

        // ---- drawing ----

        @Override protected void onDraw(Canvas canvas) {
            if (rows.isEmpty()) return;
            float left = side(), right = getWidth() - px(54), scale = scale();
            long now = System.currentTimeMillis();
            int height = rowHeight(), begin = Math.max(0, (int) (scroll / height)), end = Math.min(rows.size(), begin + (getHeight() - ruler()) / height + 2);
            canvas.save(); canvas.clipRect(0, ruler(), getWidth(), getHeight());
            for (int i = begin; i < end; i++) {
                float top = ruler() + i * height - scroll;
                box.set(px(54), top + px(5), left - px(16), top + height - px(5));
                actions.logo(canvas, box, 8 * unit, rows.get(i).channel.name, this);
                if (i == row) { fill.setColor(TvTheme.FOCUS); canvas.drawRoundRect(px(40), top + px(14), px(45), top + height - px(14), px(3), px(3), fill); }
            }
            canvas.clipRect(left - px(4), ruler(), right + px(4), getHeight());
            EpgGuide.Event chosen = selected();
            for (int i = begin; i < end; i++) {
                List<EpgGuide.Event> list = rows.get(i).events;
                for (int k = EpgGuide.indexAt(list, from); k < list.size() && list.get(k).start < from + WINDOW; k++)
                    if (i != row || list.get(k) != chosen) cell(canvas, rows.get(i), list.get(k), i, now, false);
            }
            canvas.restore(); canvas.save(); canvas.clipRect(left - px(20), ruler() - px(20), right + px(20), getHeight() + px(20));
            if (row >= begin && row < end) {
                if (chosen != null && chosen.end > from && chosen.start < from + WINDOW) cell(canvas, rows.get(row), chosen, row, now, true);
            }
            canvas.restore();
            hour.setColor(TvTheme.MUTED);
            for (long t = (from + HALF - 1) / HALF * HALF; t < from + WINDOW; t += HALF) {
                float x = left + (t - from) * scale;
                if (x + px(60) < right) canvas.drawText(clock.format(new Date(t)), x, px(22), hour);
            }
            if (now >= from && now < from + WINDOW) {
                float x = left + (now - from) * scale;
                fill.setColor(TvTheme.LIVE); canvas.drawCircle(x, px(32), 5 * unit, fill);
                fill.setColor(TvTheme.LIVE & 0x66FFFFFF); canvas.drawRect(x - unit, px(37), x + unit, getHeight(), fill); // the text under it stays readable
            }
        }
        private void cell(Canvas canvas, Row r, EpgGuide.Event event, int index, long now, boolean focus) {
            float left = side(), right = getWidth() - px(54), scale = scale(), top = ruler() + index * rowHeight() - scroll;
            float x1 = Math.max(left, left + (event.start - from) * scale), x2 = Math.min(right, left + (event.end - from) * scale) - px(4);
            if (x2 - x1 < px(3)) return;
            boolean live = event.start <= now && event.end > now, active = focus && isFocused();
            box.set(x1, top + px(5), x2, top + rowHeight() - px(5));
            float radius = 8 * unit;
            if (active) TvTheme.light(canvas, fill, box, radius, unit);
            fill.setColor(active ? TvTheme.FILL : focus ? 0xFF24405A : live ? 0xFF1D2B3A : TvTheme.SURFACE);
            canvas.drawRoundRect(box, radius, radius, fill);
            float pad = px(13), room = x2 - x1 - 2 * pad;
            if (room < px(20)) return;
            boolean bell = actions.reminded(r.channel.id, event);
            if (bell) { fill.setColor(TvTheme.WARNING); canvas.drawCircle(x2 - px(12), box.top + px(13), 5 * unit, fill); }
            int width = Math.round(room / 8) * 8;
            Integer old = cutTo.get(event);
            if (old == null || old != width) {
                if (cut.size() > 600) { cut.clear(); cutTo.clear(); }
                cut.put(event, TvShelf.cut(event.title, name, room)); cutTo.put(event, width);
            }
            name.setColor(TvTheme.TEXT); canvas.drawText(cut.get(event), x1 + pad, box.top + px(28), name);
            String hours = clock.format(new Date(event.start)) + " – " + clock.format(new Date(event.end));
            if (time.measureText(hours) > room) hours = clock.format(new Date(event.start));
            if (time.measureText(hours) > room) return;
            time.setColor(active ? 0xFFDCEEFB : TvTheme.MUTED); canvas.drawText(hours, x1 + pad, box.top + px(51), time);
        }
    }
}
