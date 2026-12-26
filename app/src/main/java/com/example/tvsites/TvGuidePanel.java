package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * List of channels with what is on now, and one panel with the details of the selected channel.
 * Over a playing channel only the list is shown, so that the picture stays visible; the details open with the right key.
 */
@android.annotation.SuppressLint("ViewConstructor")
final class TvGuidePanel extends LinearLayout {
    static final class Channel {
        final String id, name;
        final boolean favourite;
        final int number;
        Channel(String id, String name, boolean favourite, int number) {
            this.id = id; this.name = name; this.favourite = favourite; this.number = number;
        }
    }
    interface Actions {
        void watch(String id);
        void sources(String id);
        void favourite(String id);
        void programme(String id, EpgGuide.Event event);
        void timeline();
        void retry();
        /** The left key in the list. */
        void menu();
        void logo(Canvas canvas, RectF edges, float radius, String name, View waiter);
    }
    private final float unit;
    private final Actions actions;
    private final boolean overVideo;
    private final ListView list;
    private final ArrayList<Channel> channels = new ArrayList<>();
    private final Map<String, Channel> byId = new HashMap<>();
    private final LinearLayout details;
    private final ScrollView detailScroll;
    private final BaseAdapter adapter;
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private EpgGuide guide, displayedGuide;
    private EpgGuide.Event displayedEvent;
    private String guideError, displayedError, selectedId, displayedId, returnId, playingId;
    private boolean displayedFavourite;
    private int returnTop;
    private ProgressBar detailProgress;
    private TextView detailTime;
    private View detailAction;
    private final Runnable render = this::renderDetails;

    TvGuidePanel(Context context, float unit, Actions actions, boolean overVideo) {
        super(context);
        this.unit = unit; this.actions = actions; this.overVideo = overVideo;
        setOrientation(HORIZONTAL); setClipChildren(false); setClipToPadding(false);
        list = new ListView(context) {
            // The light around the selected row may leave the list at its sides, but not above and below it.
            @Override protected void dispatchDraw(Canvas canvas) {
                int saved = canvas.save(); canvas.clipRect(-px(30), 0, getWidth() + px(30), getHeight());
                super.dispatchDraw(canvas); canvas.restoreToCount(saved);
            }
        };
        list.setPadding(0, px(14), 0, px(14)); list.setClipToPadding(false);
        list.setId(View.generateViewId()); list.setFocusable(true); list.setFocusableInTouchMode(true);
        list.setDivider(null); list.setDividerHeight(0); list.setVerticalScrollBarEnabled(false);
        list.setClipChildren(false); list.setItemsCanFocus(false); list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        list.setSelector(new ColorDrawable(0)); list.setVerticalFadingEdgeEnabled(true); list.setFadingEdgeLength(px(40));
        adapter = new BaseAdapter() {
            @Override public int getCount() { return channels.size(); }
            @Override public Object getItem(int position) { return channels.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convert, ViewGroup parent) {
                Row row = convert instanceof Row ? (Row) convert : new Row();
                row.bind(channels.get(position)); return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnFocusChangeListener((v, focused) -> highlight());
        list.setOnKeyListener((v, key, event) -> {
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) { if (down && event.getRepeatCount() == 0) actions.menu(); return true; }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) { if (down && event.getRepeatCount() == 0) openDetails(); return true; }
            // ↑ from the first row leads to the chosen filter, ↓ from the last one does not jump to the buttons beside the list.
            int at = list.getSelectedItemPosition();
            if (key == KeyEvent.KEYCODE_DPAD_UP && at <= 0) { if (down && event.getRepeatCount() == 0 && !overVideo) actions.menu(); return true; }
            if (key == KeyEvent.KEYCODE_DPAD_DOWN && at >= channels.size() - 1) return true;
            // The list is long: page keys and channel keys jump over a whole screen.
            boolean back = key == KeyEvent.KEYCODE_PAGE_UP || key == KeyEvent.KEYCODE_CHANNEL_UP, on = key == KeyEvent.KEYCODE_PAGE_DOWN || key == KeyEvent.KEYCODE_CHANNEL_DOWN;
            if (back || on) {
                int step = Math.max(1, list.getHeight() / rowHeight() - 1), to = at + (back ? -step : step);
                if (down && !channels.isEmpty()) list.setSelectionFromTop(Math.max(0, Math.min(channels.size() - 1, to)), rowHeight());
                return true;
            }
            return false;
        });
        list.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < channels.size()) select(channels.get(position).id);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        list.setOnItemClickListener((parent, view, position, id) -> actions.watch(channels.get(position).id));
        list.setOnItemLongClickListener((parent, view, position, id) -> { actions.sources(channels.get(position).id); return true; });
        addView(list, overVideo ? new LayoutParams(px(690), LayoutParams.MATCH_PARENT) : new LayoutParams(0, LayoutParams.MATCH_PARENT, 1.42f));
        detailScroll = new ScrollView(context) {
            /** What does not fit fades out at the edge of the panel and is not drawn below it. */
            @Override protected void dispatchDraw(Canvas canvas) {
                int saved = canvas.save(); canvas.clipRect(getScrollX(), getScrollY(), getScrollX() + getWidth(), getScrollY() + getHeight());
                super.dispatchDraw(canvas); canvas.restoreToCount(saved);
            }
            /** The arrows move inside the details. The ways out: ← from the left edge back to the list, ↑ from the top to the filters. */
            @Override public View focusSearch(View focused, int direction) { return FocusFinder.getInstance().findNextFocus(this, focused, direction); }
            @Override public boolean dispatchKeyEvent(KeyEvent event) {
                int key = event.getKeyCode();
                if (key == KeyEvent.KEYCODE_BACK && !overVideo) { if (event.getAction() == KeyEvent.ACTION_UP) closeDetails(); return true; }
                if (super.dispatchKeyEvent(event)) return true;
                int way = key == KeyEvent.KEYCODE_DPAD_LEFT ? FOCUS_LEFT : key == KeyEvent.KEYCODE_DPAD_RIGHT ? FOCUS_RIGHT
                        : key == KeyEvent.KEYCODE_DPAD_UP ? FOCUS_UP : key == KeyEvent.KEYCODE_DPAD_DOWN ? FOCUS_DOWN : 0;
                View focused = findFocus();
                if (way == 0 || focused == null || focused.focusSearch(way) != null) return false;
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    if (way == FOCUS_LEFT) focusChannels();
                    if (way == FOCUS_UP && !overVideo) actions.menu();
                }
                return true;
            }
        };
        detailScroll.setVerticalScrollBarEnabled(false); detailScroll.setVerticalFadingEdgeEnabled(true); detailScroll.setFadingEdgeLength(px(56));
        detailScroll.setBackground(TvTheme.panel(px(14), overVideo ? 0xE60F151C : 0xB3131A22, 0, 0));
        details = new LinearLayout(context); details.setOrientation(VERTICAL); details.setClipChildren(false); details.setClipToPadding(false);
        details.setPadding(px(28), px(26), px(28), px(26));
        detailScroll.addView(details, new ScrollView.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        LayoutParams right = overVideo ? new LayoutParams(px(560), LayoutParams.WRAP_CONTENT) : new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f);
        right.leftMargin = px(20);
        addView(detailScroll, right);
        if (overVideo) detailScroll.setVisibility(INVISIBLE);
    }

    void setChannels(List<Channel> values, String preferredId) {
        removeCallbacks(render); channels.clear(); channels.addAll(values); byId.clear();
        for (Channel c : channels) byId.put(c.id, c);
        displayedId = null; adapter.notifyDataSetChanged();
        int chosen = 0;
        for (int i = 0; i < channels.size(); i++) if (channels.get(i).id.equals(preferredId)) chosen = i;
        if (!channels.isEmpty()) { list.setSelectionFromTop(chosen, chosen > 2 ? 2 * rowHeight() : 0); select(channels.get(chosen).id); renderDetails(); }
        else {
            selectedId = null; detailAction = null; details.removeAllViews();
            details.addView(text("Няма канали в този списък", 30, TvTheme.TEXT, true));
            details.addView(text("Задръж OK върху канал и избери „Любим“.", 20, TvTheme.MUTED, false), top(16));
        }
    }
    void setGuide(EpgGuide value, String error) { guide = value; guideError = error; refresh(); }
    /** The channel that is playing gets a mark in the list. */
    void setPlaying(String id) { playingId = id; highlight(); }
    void refresh() {
        for (int i = 0; i < list.getChildCount(); i++) if (list.getChildAt(i) instanceof Row) ((Row) list.getChildAt(i)).update();
        if (selectedId != null && !details.hasFocus()) renderDetails();
        else updateProgress(System.currentTimeMillis());
    }
    void rememberPosition() {
        returnId = selectedId;
        int index = list.getSelectedItemPosition();
        if (index >= 0 && index < channels.size()) returnId = channels.get(index).id;
        View row = list.getSelectedView(); returnTop = row == null ? 0 : row.getTop() - list.getPaddingTop();
    }
    void focusChannels() {
        if (returnId == null && list.getSelectedView() != null) rememberPosition(); // the list stays as it was
        String id = returnId != null ? returnId : selectedId;
        int position = 0;
        for (int i = 0; i < channels.size(); i++) if (channels.get(i).id.equals(id)) { position = i; break; }
        final int target = position, offset = returnId != null ? returnTop : position > 2 ? 2 * rowHeight() : 0;
        returnId = null;
        list.requestFocusFromTouch(); list.setSelectionFromTop(target, offset);
        list.post(() -> { if (list.hasFocus() && target < channels.size() && list.getSelectedItemPosition() == target) list.setSelectionFromTop(target, offset); });
    }
    String selection() { return selectedId; }
    boolean detailsOpen() { return overVideo && detailScroll.getVisibility() == VISIBLE; }
    void closeDetails() {
        if (overVideo) detailScroll.setVisibility(INVISIBLE);
        rememberPosition(); focusChannels();
    }
    private void openDetails() {
        if (selectedId == null) return;
        removeCallbacks(render); renderDetails(); detailScroll.setVisibility(VISIBLE);
        if (detailAction != null) detailAction.requestFocus();
    }
    private void highlight() {
        for (int i = 0; i < list.getChildCount(); i++) list.getChildAt(i).invalidate();
    }
    private void select(String id) {
        if (id.equals(selectedId)) return;
        selectedId = id;
        highlight(); // moving over the list is not a change of data
        removeCallbacks(render);
        if (!overVideo || detailsOpen()) postDelayed(render, 110);
    }
    @Override protected void onDetachedFromWindow() { removeCallbacks(render); super.onDetachedFromWindow(); }

    private void renderDetails() {
        final Channel channel = byId.get(selectedId);
        if (channel == null) return;
        long now = System.currentTimeMillis();
        final EpgGuide.Event current = guide == null ? null : guide.current(channel.name, now);
        if (channel.id.equals(displayedId) && current == displayedEvent && guide == displayedGuide
                && Objects.equals(guideError, displayedError) && channel.favourite == displayedFavourite) {
            updateProgress(now); return;
        }
        displayedId = channel.id; displayedEvent = current; displayedGuide = guide;
        displayedError = guideError; displayedFavourite = channel.favourite;
        details.removeAllViews(); detailProgress = null; detailTime = null; detailScroll.scrollTo(0, 0);
        LinearLayout heading = new LinearLayout(getContext()); heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(new Logo(channel.name), new LayoutParams(px(146), px(82)));
        LinearLayout labels = new LinearLayout(getContext()); labels.setOrientation(VERTICAL);
        labels.addView(text("Канал " + channel.number, 18, TvTheme.MUTED, false));
        labels.addView(line(channel.name, 32, TvTheme.TEXT, true));
        LayoutParams labelLp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); labelLp.leftMargin = px(20);
        heading.addView(labels, labelLp); details.addView(heading);
        if (!overVideo && current != null && !current.image.isEmpty()) {
            TvArtwork artwork = new TvArtwork(getContext(), 10 * unit);
            LayoutParams art = new LayoutParams(LayoutParams.MATCH_PARENT, px(170)); art.topMargin = px(20);
            details.addView(artwork, art); artwork.show(current.image);
        }
        TextView title = text(current == null ? "Телевизия на живо" : current.title, 33, TvTheme.TEXT, true);
        title.setMaxLines(2); title.setEllipsize(TextUtils.TruncateAt.END); details.addView(title, top(22));
        detailTime = line("", 20, TvTheme.BLUE_LIGHT, false); details.addView(detailTime, top(6));
        if (current == null) detailTime.setText(guide == null && guideError == null ? "Програмата се зарежда…" : "Няма програма за този канал");
        else {
            detailProgress = new ProgressBar(getContext(), null, android.R.attr.progressBarStyleHorizontal);
            detailProgress.setMax(1000); detailProgress.setProgressDrawable(TvTheme.progress(unit));
            LayoutParams bar = new LayoutParams(LayoutParams.MATCH_PARENT, px(6)); bar.topMargin = px(12);
            details.addView(detailProgress, bar); updateProgress(now);
            if (!current.description.isEmpty()) {
                TextView description = text(current.description, 19, TvTheme.MUTED, false);
                description.setLineSpacing(0, 1.08f); description.setMaxLines(4); description.setEllipsize(TextUtils.TruncateAt.END);
                details.addView(description, top(14));
            }
        }
        detailAction = button("▶  Гледай", () -> actions.watch(channel.id), true);
        details.addView(detailAction, row(22));
        LinearLayout more = TvTheme.buttons(getContext());
        more.addView(button(channel.favourite ? "★  Любим" : "☆  Любим", () -> actions.favourite(channel.id), false), new LayoutParams(0, px(54), 1f));
        LayoutParams second = new LayoutParams(0, px(54), 1f); second.leftMargin = px(12);
        more.addView(button("Програма", actions::timeline, false), second);
        LayoutParams third = new LayoutParams(0, px(54), 1f); third.leftMargin = px(12);
        more.addView(button("Още…", () -> actions.sources(channel.id), false), third);
        details.addView(more, row(12));
        int count = 0;
        if (guide != null) for (final EpgGuide.Event event : guide.forChannel(channel.name, now)) {
            if (event == current) continue;
            if (count == 0) details.addView(text("Следва", 22, TvTheme.TEXT, true), top(24));
            LinearLayout next = new LinearLayout(getContext()); next.setGravity(Gravity.CENTER_VERTICAL);
            next.setPadding(px(12), 0, px(12), 0); next.setFocusable(true); next.setClickable(true); next.setBackground(TvTheme.navigation(unit, false));
            next.addView(text(clock.format(new Date(event.start)), 20, TvTheme.BLUE_LIGHT, true), new LayoutParams(px(66), LayoutParams.WRAP_CONTENT));
            next.addView(line(event.title, 20, TvTheme.TEXT, false), new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            next.setContentDescription(clock.format(new Date(event.start)) + ", " + event.title);
            next.setOnClickListener(v -> actions.programme(channel.id, event));
            LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, px(42)); lp.topMargin = px(count == 0 ? 8 : 2);
            details.addView(next, lp);
            if (++count == (overVideo ? 4 : 6)) break;
        }
        if (guideError != null) details.addView(button("Обнови програмата", actions::retry, false), row(16));
    }
    private void updateProgress(long now) {
        if (displayedEvent == null) return;
        if (detailProgress != null) detailProgress.setProgress(Math.round(1000 * part(displayedEvent, now)));
        if (detailTime != null) detailTime.setText(times(displayedEvent) + "   ·   " + TvTheme.left(displayedEvent.end - now));
    }
    private static float part(EpgGuide.Event event, long now) {
        return Math.max(0f, Math.min(1f, (now - event.start) / (float) Math.max(1, event.end - event.start)));
    }
    private View button(String label, Runnable action, boolean primary) {
        TextView b = TvTheme.button(getContext(), unit, label, primary, action);
        b.setPadding(0, 0, 0, 0); return b;
    }
    private String times(EpgGuide.Event event) { return clock.format(new Date(event.start)) + " – " + clock.format(new Date(event.end)); }
    private int px(float n) { return Math.round(n * unit); }
    private int rowHeight() { return px(overVideo ? 90 : 100); }
    private LayoutParams top(int margin) { LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT); lp.topMargin = px(margin); return lp; }
    private LayoutParams row(int margin) { LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, px(54)); lp.topMargin = px(margin); return lp; }
    private TextView text(String value, float size, int color, boolean bold) {
        return TvTheme.text(getContext(), unit, value, size, color, bold);
    }
    private TextView line(String value, float size, int color, boolean bold) {
        return TvTheme.line(getContext(), unit, value, size, color, bold);
    }

    private final class Logo extends View {
        private final String name;
        private final RectF edges = new RectF();
        Logo(String name) { super(TvGuidePanel.this.getContext()); this.name = name; }
        @Override protected void onDraw(Canvas canvas) { edges.set(0, 0, getWidth(), getHeight()); actions.logo(canvas, edges, 10 * unit, name, this); }
    }

    /** One channel, drawn at once: number, logo, name, what is on now and how much of it has passed. */
    private final class Row extends View {
        private final TextPaint number = paint(21, true), name = paint(25, true), programme = paint(20, false), time = paint(17, false);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF(), logo = new RectF();
        private Channel channel;
        private EpgGuide.Event event;
        private String cutName = "", cutTitle = "", hours = "";
        private int cutFor = -1;
        Row() { super(TvGuidePanel.this.getContext()); setLayoutParams(new AbsListView.LayoutParams(LayoutParams.MATCH_PARENT, rowHeight())); }
        private TextPaint paint(float size, boolean bold) { TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG); p.setTextSize(size * unit); p.setTypeface(TvTheme.font(bold)); return p; }
        void bind(Channel value) { channel = value; cutFor = -1; event = null; update(); }
        void update() {
            if (channel == null) return;
            EpgGuide.Event now = guide == null ? null : guide.current(channel.name, System.currentTimeMillis());
            if (now != event) { event = now; cutFor = -1; }
            setContentDescription("Канал " + channel.number + ", " + channel.name + (event == null ? "" : ", " + event.title));
            invalidate();
        }
        @Override protected void onDraw(Canvas canvas) {
            if (channel == null) return;
            boolean chosen = channel.id.equals(selectedId), focused = chosen && list.hasFocus();
            float left = px(20), right = getWidth() - px(20), top = px(5), bottom = getHeight() - px(5), radius = 12 * unit;
            box.set(left, top, right, bottom);
            if (focused) TvTheme.light(canvas, fill, box, radius, unit);
            fill.setColor(focused ? TvTheme.FILL : chosen ? TvTheme.SURFACE_ALT : overVideo ? 0x66151D26 : 0x80151D26);
            canvas.drawRoundRect(box, radius, radius, fill);
            boolean playing = channel.id.equals(playingId);
            if (playing) { fill.setColor(TvTheme.PLAYING); canvas.drawRoundRect(left, top + px(16), left + px(5), bottom - px(16), px(3), px(3), fill); }
            float middle = (top + bottom) / 2f, x = left + px(18);
            number.setColor(focused ? 0xFFDCEEFB : TvTheme.MUTED);
            canvas.drawText(String.valueOf(channel.number), x, middle + 7 * unit, number);
            x += px(46);
            float h = bottom - top - px(20); logo.set(x, top + px(10), x + h * 1.72f, bottom - px(10));
            actions.logo(canvas, logo, 8 * unit, channel.name, this);
            x = logo.right + px(20);
            float end = right - px(22);
            if (cutFor != getWidth()) {
                cutFor = getWidth(); hours = event == null ? "" : times(event);
                cutName = TvShelf.cut(channel.name, name, end - x - time.measureText(hours) - px(channel.favourite ? 44 : 18));
                cutTitle = event == null ? "" : TvShelf.cut(event.title, programme, end - x);
            }
            float base = event == null ? middle + 9 * unit : top + px(32);
            name.setColor(TvTheme.TEXT); canvas.drawText(cutName, x, base, name);
            if (channel.favourite) { name.setColor(TvTheme.WARNING); canvas.drawText("★", x + name.measureText(cutName) + px(9), base, name); }
            if (event == null) return;
            time.setColor(focused ? 0xFFDCEEFB : TvTheme.MUTED); time.setTextAlign(Paint.Align.RIGHT); canvas.drawText(hours, end, base - unit, time);
            programme.setColor(focused ? 0xFFEAF5FE : 0xFFC3CDD8); canvas.drawText(cutTitle, x, base + 27 * unit, programme);
            float bar = bottom - px(14), width = end - x;
            fill.setColor(focused ? 0x55FFFFFF : 0x26FFFFFF); canvas.drawRoundRect(x, bar, end, bar + 4 * unit, 2 * unit, 2 * unit, fill);
            fill.setColor(focused ? Color.WHITE : TvTheme.BLUE); canvas.drawRoundRect(x, bar, x + width * part(event, System.currentTimeMillis()), bar + 4 * unit, 2 * unit, 2 * unit, fill);
        }
    }
}
