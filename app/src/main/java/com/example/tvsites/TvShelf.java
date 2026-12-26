package com.example.tvsites;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.text.TextPaint;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import java.util.*;

/**
 * One row of cards with a heading, or a grid of them, drawn by a single view. Only what is visible costs anything,
 * so long rows of films, channels or stations stay light on weak boxes.
 */
@android.annotation.SuppressLint("ViewConstructor")
final class TvShelf extends View {
    static final class Card {
        final String id, title, subtitle;
        /** Short text over the picture, in the corner. */
        String badge = "";
        /** Address of the picture or name of the channel: only the painter knows which. */
        String image = "";
        /** 0 to 1, or less than 0 without a line. */
        float progress = -1;
        boolean favourite;
        Object data;
        private String[] lines;
        private String cutSubtitle;
        Card(String id, String title, String subtitle) { this.id = id; this.title = title; this.subtitle = subtitle; }
    }
    interface Painter { void picture(Canvas canvas, RectF edges, float radius, Card card, View row); }
    interface Actions {
        void open(Card card);
        /** OK held down. */
        default void hold(Card card) {}
        /** The last cards are being looked at: more can be loaded. */
        default void nearEnd() {}
    }

    private final float unit;
    private final int width, height, titleLines, side, headingHeight;
    private final Painter painter;
    private final Actions actions;
    private final List<Card> cards = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint heading = new TextPaint(Paint.ANTI_ALIAS_FLAG), title = new TextPaint(Paint.ANTI_ALIAS_FLAG),
            subtitle = new TextPaint(Paint.ANTI_ALIAS_FLAG), badge = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF edges = new RectF(), chip = new RectF();
    private final Path starPath = new Path();
    private String name;
    private int columns, selected, previous = -1;
    private float gap, scroll, grown = 1f;
    private ValueAnimator movement;
    private float downX, downY, downScroll;
    private boolean dragging, held, subtitles;

    /** Sizes are in layout units. titleLines is 0, 1 or 2; without a name there is no heading. */
    TvShelf(Context context, float unit, String name, float width, float height, int titleLines, Painter painter, Actions actions) {
        super(context);
        this.unit = unit; this.name = name; this.width = px(width); this.height = px(height); this.titleLines = titleLines;
        this.painter = painter; this.actions = actions;
        gap = px(20); side = px(54); headingHeight = name.isEmpty() ? px(26) : px(54);
        setFocusable(true); setFocusableInTouchMode(true); setClickable(true); setLongClickable(true);
        text(heading, 27, true); text(title, 20, true); text(subtitle, 17, false); text(badge, 15, true);
        if (android.os.Build.VERSION.SDK_INT >= 26) setDefaultFocusHighlightEnabled(false);
    }
    /** A grid fills the height it is given and scrolls up and down inside it. */
    TvShelf grid(int count) { columns = count; return this; }
    private void text(TextPaint p, float size, boolean bold) { p.setTextSize(size * unit); p.setTypeface(TvTheme.font(bold)); }
    private int px(float v) { return Math.round(v * unit); }

    void setName(String value) { if (!value.equals(name)) { name = value; describe(); invalidate(); } }
    /** New content: the selected card stays selected, wherever it is now. */
    void setCards(List<Card> values) {
        String id = selected < cards.size() ? cards.get(selected).id : null;
        boolean longer = !cards.isEmpty() && values.size() >= cards.size(), texts = subtitles;
        cards.clear(); cards.addAll(values);
        subtitles = false; for (Card c : cards) subtitles |= !c.subtitle.isEmpty();
        int at = -1;
        for (int i = 0; id != null && i < cards.size(); i++) if (cards.get(i).id.equals(id)) { at = i; break; }
        // Nobody has moved yet: the row begins with what is newest.
        int next = selected == 0 ? 0 : at >= 0 ? at : longer ? selected : 0;
        previous = -1; selected = Math.max(0, Math.min(cards.size() - 1, next)); grown = 1f;
        if (movement != null) movement.cancel();
        scroll = target();
        describe(); invalidate();
        if (texts != subtitles) requestLayout();
    }
    /** The cards have changed only inside (time, progress, a picture). */
    List<Card> cards() { return Collections.unmodifiableList(cards); }
    Card selection() { return selected >= 0 && selected < cards.size() ? cards.get(selected) : null; }
    void select(String id) {
        for (int i = 0; i < cards.size(); i++) if (cards.get(i).id.equals(id)) { jump(i); return; }
    }
    void jump(int index) {
        if (movement != null) movement.cancel();
        previous = -1; grown = 1f; selected = Math.max(0, Math.min(cards.size() - 1, index)); scroll = target(); describe(); invalidate();
    }

    // ---- places ----

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int rowOnly = headingHeight + rowHeight() + px(6);
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), columns > 0 && MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED ? MeasureSpec.getSize(heightSpec) : rowOnly);
    }
    private int rowHeight() { return height + (titleLines == 0 ? 0 : px(12 + titleLines * 23) + (subtitles ? px(21) : 0)) + px(16); }
    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (columns > 1) gap = (w - 2f * side - columns * width) / (columns - 1);
        scroll = target();
    }
    private float left(int index) { return columns > 0 ? side + index % columns * (width + gap) : side + index * (width + gap) - scroll; }
    private float top(int index) { return columns > 0 ? headingHeight + index / columns * rowHeight() - scroll : headingHeight; }
    private float target() {
        if (columns > 0) {
            int row = rowHeight(), rows = (cards.size() + columns - 1) / columns;
            float limit = Math.max(0, headingHeight + rows * row - getHeight());
            return Math.max(0, Math.min(limit, headingHeight + selected / columns * row - (getHeight() - row) / 2f));
        }
        float all = 2 * side + cards.size() * (width + gap) - gap;
        return Math.max(0, Math.min(Math.max(0, all - getWidth()), (selected - 1) * (width + gap)));
    }
    /** The chosen card. While an arrow from elsewhere looks for its next place, a row counts with its whole width, however far it is scrolled. */
    @Override public void getFocusedRect(Rect r) {
        if (cards.isEmpty() || !isFocused()) { super.getFocusedRect(r); return; }
        int left = Math.round(left(selected)), top = Math.round(top(selected));
        r.set(left, top, left + width, top + height);
    }

    // ---- moving ----

    private boolean move(int to) {
        if (to < 0 || to >= cards.size() || to == selected) return false;
        previous = selected; selected = to;
        if (movement != null) movement.cancel();
        final float from = scroll, target = target();
        movement = ValueAnimator.ofFloat(0f, 1f);
        movement.setDuration(170); movement.setInterpolator(new DecelerateInterpolator());
        movement.addUpdateListener(a -> { grown = (Float) a.getAnimatedValue(); scroll = from + (target - from) * grown; invalidate(); });
        movement.start();
        describe();
        if (selected >= cards.size() - Math.max(6, 2 * columns)) actions.nearEnd();
        return true;
    }
    private void describe() {
        Card card = selection();
        setContentDescription(card == null ? name : (name.isEmpty() ? "" : name + ". ") + card.title + (card.subtitle.isEmpty() ? "" : ", " + card.subtitle));
    }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); if (movement != null) movement.cancel(); }
    @Override protected void onFocusChanged(boolean focused, int direction, Rect from) {
        super.onFocusChanged(focused, direction, from);
        previous = -1; grown = 1f;
        // A grid is entered from above at the card below the last button, not at an old place.
        if (focused && columns > 0 && direction == FOCUS_DOWN && from != null && scroll == 0) {
            int nearest = 0;
            for (int i = 0; i < Math.min(columns, cards.size()); i++) if (Math.abs(left(i) + width / 2f - from.centerX()) < Math.abs(left(nearest) + width / 2f - from.centerX())) nearest = i;
            selected = nearest; describe();
        }
        invalidate();
    }

    // ---- drawing ----

    @Override protected void onDraw(Canvas canvas) {
        boolean active = isFocused();
        if (!name.isEmpty()) {
            heading.setColor(active ? TvTheme.TEXT : 0xFFD5DCE5);
            canvas.drawText(name, side, px(33) - (columns > 0 ? scroll : 0), heading);
        }
        int first, last;
        if (columns > 0) {
            canvas.save(); canvas.clipRect(0, 0, getWidth(), getHeight());
            int row = rowHeight();
            first = Math.max(0, (int) ((scroll - headingHeight) / row)) * columns; last = first + (getHeight() / row + 3) * columns;
        } else {
            first = Math.max(0, (int) ((scroll - side) / (width + gap)) - 1); last = first + (int) (getWidth() / (width + gap)) + 4;
        }
        for (int i = first; i < Math.min(cards.size(), last); i++) if (i != selected || !active) card(canvas, i, active && i == previous ? 1f - grown : 0f);
        if (active && selected < cards.size()) card(canvas, selected, grown);
        if (columns > 0) canvas.restore();
    }
    private void card(Canvas canvas, int index, float focus) {
        Card card = cards.get(index);
        float left = left(index), top = top(index), radius = 10 * unit;
        if (left > getWidth() || left + width < 0 || columns > 0 && (top > getHeight() || top + rowHeight() < 0)) return;
        float grow = 0.035f * focus;
        edges.set(left - width * grow, top - height * grow, left + width * (1 + grow), top + height * (1 + grow));
        if (focus > 0) TvTheme.light(canvas, paint, edges, radius, unit * focus);
        painter.picture(canvas, edges, radius, card, this);
        paint.setStyle(Paint.Style.FILL);
        if (card.progress >= 0) {
            float line = 5 * unit, inset = 12 * unit, y = edges.bottom - 14 * unit;
            chip.set(edges.left + inset, y, edges.right - inset, y + line);
            paint.setColor(0xB3202A35); canvas.drawRoundRect(chip, line / 2, line / 2, paint);
            chip.right = chip.left + chip.width() * Math.min(1f, card.progress);
            paint.setColor(TvTheme.BLUE); canvas.drawRoundRect(chip, line / 2, line / 2, paint);
        }
        if (!card.badge.isEmpty()) {
            float x = edges.left + 9 * unit, y = edges.top + 9 * unit;
            chip.set(x, y, x + badge.measureText(card.badge) + 16 * unit, y + 27 * unit);
            paint.setColor(0xD90A0E13); canvas.drawRoundRect(chip, 6 * unit, 6 * unit, paint);
            badge.setColor(TvTheme.BLUE_LIGHT); canvas.drawText(card.badge, x + 8 * unit, y + 19 * unit, badge);
        }
        if (card.favourite) star(canvas, edges.right - 23 * unit, edges.top + 22 * unit, 10 * unit);
        if (focus > 0) {
            float half = 1.75f * unit;
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2 * half);
            paint.setColor(TvTheme.FOCUS & 0xFFFFFF | Math.round(255 * focus) << 24);
            canvas.drawRoundRect(edges.left + half, edges.top + half, edges.right - half, edges.bottom - half, radius - half, radius - half, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        if (titleLines == 0) return;
        if (card.lines == null) { card.lines = lines(card.title, title, width, titleLines); card.cutSubtitle = cut(card.subtitle, subtitle, width); }
        float y = top + height + 31 * unit;
        title.setColor(focus > 0.5f ? TvTheme.TEXT : 0xFFDCE2EA);
        for (String line : card.lines) { canvas.drawText(line, left, y, title); y += 23 * unit; }
        if (!card.cutSubtitle.isEmpty()) { subtitle.setColor(focus > 0.5f ? TvTheme.BLUE_LIGHT : TvTheme.MUTED); canvas.drawText(card.cutSubtitle, left, y - unit, subtitle); }
    }
    private void star(Canvas canvas, float x, float y, float r) {
        starPath.reset();
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI * (i / 5.0 - 0.5), length = i % 2 == 0 ? r : r * 0.45;
            float sx = (float) (x + Math.cos(angle) * length), sy = (float) (y + Math.sin(angle) * length);
            if (i == 0) starPath.moveTo(sx, sy); else starPath.lineTo(sx, sy);
        }
        starPath.close();
        paint.setColor(0x990A0E13); canvas.drawCircle(x, y, r * 1.5f, paint);
        paint.setColor(TvTheme.WARNING); canvas.drawPath(starPath, paint);
    }

    /** Text divided at spaces into at most the given number of lines; the last one is cut with dots. */
    static String[] lines(String text, TextPaint paint, float width, int count) {
        List<String> result = new ArrayList<>();
        String rest = text.trim();
        while (result.size() < count - 1 && paint.measureText(rest) > width) {
            int space = rest.lastIndexOf(' ', paint.breakText(rest, true, width, null));
            if (space <= 0) break;
            result.add(rest.substring(0, space).trim()); rest = rest.substring(space + 1).trim();
        }
        result.add(cut(rest, paint, width));
        return result.toArray(new String[0]);
    }
    /** The beginning that fits, with dots when something is left out. */
    static String cut(String text, TextPaint paint, float width) {
        if (paint.measureText(text) <= width) return text;
        return text.substring(0, paint.breakText(text, true, Math.max(0, width - paint.measureText("…")), null)).trim() + "…";
    }

    // ---- remote control and touch ----

    private static boolean ok(int key) {
        return key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER;
    }
    @Override public boolean onKeyDown(int key, KeyEvent event) {
        if (key == KeyEvent.KEYCODE_DPAD_LEFT) { if (columns == 0 || selected % columns > 0) move(selected - 1); return true; }
        if (key == KeyEvent.KEYCODE_DPAD_RIGHT) { if (columns == 0 || selected % columns < columns - 1) move(selected + 1); return true; }
        if (columns > 0 && key == KeyEvent.KEYCODE_DPAD_UP && selected >= columns) return move(selected - columns);
        if (columns > 0 && key == KeyEvent.KEYCODE_DPAD_DOWN) {
            // From the last full row down to a shorter one: its last card.
            if (selected / columns < (cards.size() - 1) / columns) move(Math.min(cards.size() - 1, selected + columns));
            return true;
        }
        if (ok(key)) {
            if (event.getRepeatCount() == 0) { held = false; event.startTracking(); }
            else if (!held && (event.isLongPress() || event.getRepeatCount() == 10)) hold();
            return true;
        }
        return super.onKeyDown(key, event);
    }
    @Override public boolean onKeyUp(int key, KeyEvent event) {
        if (ok(key)) {
            if (!held && event.isTracking() && !event.isCanceled()) performClick();
            held = false; return true;
        }
        return super.onKeyUp(key, event);
    }
    private void hold() { held = true; Card card = selection(); if (card != null) actions.hold(card); }
    @Override public boolean performClick() {
        super.performClick();
        Card card = selection(); if (card != null) actions.open(card);
        return true;
    }
    @Override public boolean performLongClick() { hold(); return true; }
    @android.annotation.SuppressLint("ClickableViewAccessibility") // a tap ends in performClick()
    @Override public boolean onTouchEvent(MotionEvent event) {
        float slop = 14 * unit, dx = event.getX() - downX, dy = event.getY() - downY;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: downX = event.getX(); downY = event.getY(); downScroll = scroll; dragging = false; return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && Math.abs(columns > 0 ? dy : dx) > slop && Math.abs(columns > 0 ? dy : dx) > Math.abs(columns > 0 ? dx : dy)) {
                    dragging = true; if (movement != null) movement.cancel(); getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) {
                    float all = columns > 0 ? headingHeight + (cards.size() + columns - 1) / columns * rowHeight() - getHeight() : 2 * side + cards.size() * (width + gap) - gap - getWidth();
                    scroll = Math.max(0, Math.min(Math.max(0, all), downScroll - (columns > 0 ? dy : dx))); invalidate();
                    if (scroll > all - getWidth()) actions.nearEnd();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!dragging && Math.abs(dx) < slop && Math.abs(dy) < slop) for (int i = 0; i < cards.size(); i++) {
                    float left = left(i), top = top(i);
                    if (event.getX() < left || event.getX() > left + width || event.getY() < top || event.getY() > top + rowHeight()) continue;
                    requestFocusFromTouch(); previous = -1; selected = i; grown = 1f; describe(); invalidate(); performClick(); break;
                }
                return true;
            default: return true;
        }
    }
}
