package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;

/** One film or series over the whole screen: poster, facts, description, buttons and, for a series, seasons and episodes. */
@android.annotation.SuppressLint("ViewConstructor")
final class MoviePage extends FrameLayout {
    interface Actions {
        void play();
        void restart();
        void sources();
        void season(int number);
        void episode(MovieEpisodes.Choice choice);
        void episodeOptions(MovieEpisodes.Choice choice);
    }
    private final float unit;
    private final Actions actions;
    private final MovieHistory history;
    private final TextView title, original, facts, about, note, play, restart, sources;
    private final HorizontalScrollView seasonBar;
    private final LinearLayout seasons;
    private final TvShelf episodes;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final TextPaint letters = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF edges = new RectF();
    private final boolean series;
    private String poster = "", name = "";
    private Shader shade;

    MoviePage(Context context, float unit, boolean series, MovieHistory history, Actions actions) {
        super(context);
        this.unit = unit; this.series = series; this.history = history; this.actions = actions;
        letters.setTypeface(TvTheme.font(true));
        setWillNotDraw(false); setClipChildren(false); setClipToPadding(false);
        LinearLayout copy = new LinearLayout(context); copy.setOrientation(LinearLayout.VERTICAL); copy.setClipChildren(false); copy.setClipToPadding(false);
        title = TvTheme.text(context, unit, "", series ? 46 : 54, TvTheme.TEXT, true); title.setMaxLines(2); title.setEllipsize(TextUtils.TruncateAt.END); title.setLineSpacing(0, 0.95f); copy.addView(title);
        original = TvTheme.line(context, unit, "", 24, TvTheme.MUTED, false); copy.addView(original, top(4));
        facts = TvTheme.line(context, unit, "", 22, TvTheme.BLUE_LIGHT, true); copy.addView(facts, top(12));
        about = TvTheme.text(context, unit, "", 22, 0xFFCBD4DE, false); about.setMaxLines(series ? 3 : 7); about.setEllipsize(TextUtils.TruncateAt.END); about.setLineSpacing(0, 1.12f); copy.addView(about, top(16));
        LinearLayout buttons = TvTheme.buttons(context);
        play = button(buttons, "▶  Гледай", true, actions::play);
        restart = button(buttons, "Отначало", false, actions::restart);
        sources = button(buttons, "Източници", false, actions::sources);
        copy.addView(buttons, top(series ? 20 : 30));
        note = TvTheme.text(context, unit, "", 20, TvTheme.MUTED, false); copy.addView(note, top(16));
        LayoutParams place = new LayoutParams(px(960), LayoutParams.WRAP_CONTENT, series ? Gravity.TOP : Gravity.CENTER_VERTICAL);
        place.leftMargin = px(series ? 410 : 530); place.topMargin = series ? px(64) : 0; addView(copy, place);
        seasonBar = new HorizontalScrollView(context); seasonBar.setHorizontalScrollBarEnabled(false); seasonBar.setClipChildren(false); seasonBar.setClipToPadding(false); seasonBar.setPadding(px(54), px(12), px(54), px(12));
        seasons = TvTheme.buttons(context); seasonBar.addView(seasons);
        episodes = new TvShelf(context, unit, "", 236, 132, 1, this::episode, new TvShelf.Actions() {
            @Override public void open(TvShelf.Card card) { if (card.data != null) actions.episode((MovieEpisodes.Choice) card.data); }
            @Override public void hold(TvShelf.Card card) { if (card.data != null) actions.episodeOptions((MovieEpisodes.Choice) card.data); }
        });
        if (series) {
            LayoutParams bar = new LayoutParams(LayoutParams.MATCH_PARENT, px(72)); bar.topMargin = px(566); addView(seasonBar, bar);
            LayoutParams list = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT); list.topMargin = px(634); addView(episodes, list);
        } else { seasonBar.setVisibility(GONE); episodes.setVisibility(GONE); }
        setBackgroundColor(TvTheme.BACKGROUND);
    }
    private TextView button(LinearLayout row, String label, boolean primary, Runnable action) {
        TextView b = TvTheme.button(getContext(), unit, label, primary, action); b.setFocusableInTouchMode(true); b.setOnFocusChangeListener(TvTheme::focus);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, px(60)); b.setMinWidth(px(190)); if (row.getChildCount() > 0) lp.leftMargin = px(16);
        row.addView(b, lp); return b;
    }
    private LinearLayout.LayoutParams top(int margin) { LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT); lp.topMargin = px(margin); return lp; }
    private int px(float value) { return Math.round(value * unit); }

    /** What is known about the title now. While it is loading the page is already usable. */
    void show(MovieCatalog.Movie movie, String playLabel, boolean canRestart, int versions, String message) {
        name = movie.title(); poster = movie.poster();
        put(title, name); title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(name.length() > 44 ? 38 : series ? 46 : 54));
        put(original, movie.original());
        List<String> list = new ArrayList<>();
        if (movie.year() > 0) list.add("" + movie.year());
        if (series) list.add("Сериал");
        int shown = 0; for (String genre : movie.genres()) if (shown++ < 3) list.add(genre);
        if (!movie.languages().startsWith("Езикът")) list.add(movie.languages());
        put(facts, String.join("   ·   ", list)); put(about, movie.description());
        play.setText(playLabel); restart.setVisibility(canRestart ? VISIBLE : GONE);
        sources.setText(versions == 1 ? "1 източник" : versions + " източника"); sources.setVisibility(versions > 0 ? VISIBLE : GONE);
        put(note, message); invalidate();
    }
    private static void put(TextView view, String text) { if (!text.contentEquals(view.getText())) view.setText(text); view.setVisibility(text.isEmpty() ? GONE : VISIBLE); }
    void setNote(String text) { put(note, text); }
    void focusPlay() { play.requestFocusFromTouch(); }

    /** The seasons that exist and the one whose episodes are shown. */
    void setSeasons(Collection<Integer> numbers, int chosen) {
        List<Integer> shown = new ArrayList<>(); for (int i = 0; i < seasons.getChildCount(); i++) shown.add((Integer) seasons.getChildAt(i).getTag());
        if (!shown.equals(new ArrayList<>(numbers))) {
            boolean focused = seasons.hasFocus(); seasons.removeAllViews();
            for (final int number : numbers) {
                TextView chip = TvTheme.button(getContext(), unit, MovieEpisodes.seasonLabel(number), false, () -> actions.season(number));
                chip.setTag(number); chip.setFocusableInTouchMode(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, px(48)); if (seasons.getChildCount() > 0) lp.leftMargin = px(10);
                seasons.addView(chip, lp);
            }
            if (focused && seasons.getChildCount() > 0) seasons.getChildAt(0).requestFocus();
        }
        for (int i = 0; i < seasons.getChildCount(); i++) TvTheme.chip((TextView) seasons.getChildAt(i), unit, seasons.getChildAt(i).getTag().equals(chosen));
    }
    /** null: they are on the way. */
    void setEpisodes(List<MovieEpisodes.Choice> list, String current) {
        List<TvShelf.Card> cards = new ArrayList<>();
        if (list == null) for (int i = 0; i < 8; i++) cards.add(new TvShelf.Card("wait:" + i, "", ""));
        else for (MovieEpisodes.Choice choice : list) {
            long position = history.position(choice.movie); boolean watched = history.watched(choice.movie);
            TvShelf.Card card = new TvShelf.Card(choice.key, choice.name, watched ? "✓  гледан" : position >= 30000 ? "спрян на " + time(position) : "");
            card.data = choice; if (watched) card.progress = 1f; cards.add(card);
        }
        episodes.setCards(cards); episodes.setVisibility(cards.isEmpty() ? INVISIBLE : VISIBLE);
        if (current != null) episodes.select(current);
        if (cards.isEmpty() && episodes.isFocused()) focusPlay();
    }
    static String time(long milliseconds) {
        long seconds = milliseconds / 1000;
        return seconds >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60) : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
    private void episode(Canvas canvas, RectF box, float radius, TvShelf.Card card, View row) {
        MovieEpisodes.Choice choice = (MovieEpisodes.Choice) card.data;
        paint.setShader(null); paint.setColor(choice == null ? 0xFF121921 : 0xFF1A2A39); canvas.drawRoundRect(box, radius, radius, paint);
        if (choice == null) return;
        letters.setTextAlign(Paint.Align.CENTER); letters.setColor(card.progress >= 1f ? 0xFF7F93A6 : TvTheme.TEXT);
        String text = choice.number > 0 ? "" + choice.number : "▶"; letters.setTextSize(box.height() * 0.46f);
        canvas.drawText(text, box.centerX(), box.centerY() + letters.getTextSize() * 0.35f, letters);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        shade = new LinearGradient(0, 0, 0, h, new int[]{0xC40A0E13, 0xE60A0E13, TvTheme.BACKGROUND}, new float[]{0f, 0.5f, series ? 0.66f : 1f}, Shader.TileMode.CLAMP);
    }
    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), pw = px(series ? 300 : 416), ph = pw * 1.5f, left = px(54), top = series ? px(64) : (h - ph) / 2;
        MovieArtwork.Picture small = MovieArtwork.get(getContext()).get(poster, Math.round(pw), this);
        if (small != null) { edges.set(0, 0, w, h); small.draw(canvas, paint, edges, 0); } // the poster as soft light behind everything
        paint.setColor(0xFFFFFFFF); paint.setShader(shade); canvas.drawRect(0, 0, w, h, paint); paint.setShader(null);
        edges.set(left, top, left + pw, top + ph);
        if (small != null) small.draw(canvas, paint, edges, 14 * unit); else MovieBrowser.placeholder(canvas, paint, letters, edges, 14 * unit, name, unit);
    }
}
