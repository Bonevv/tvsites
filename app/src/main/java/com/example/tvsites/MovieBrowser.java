package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.text.TextPaint;
import android.view.*;
import android.widget.*;
import java.util.*;

/** The library: rows by kind and genre, or one grid with the result of a search and the filters above it. */
@android.annotation.SuppressLint("ViewConstructor")
final class MovieBrowser extends LinearLayout {
    static final class State {
        String query = "", genre = "";
        /** kind: 0 all, 1 films, 2 series; sort: 0 as on the sites, 1 by name, 2 by year. */
        int language, kind, year, sort;
        /** Where the user was, for when the page is built again. */
        String row = "", card = "";
        boolean filtered() { return !query.isEmpty() || !genre.isEmpty() || language != 0 || kind != 0 || year != 0 || sort != 0; }
        void clear() { query = genre = ""; language = kind = year = sort = 0; card = ""; }
        MovieStore.Query question() { return new MovieStore.Query(query, language, genre, kind, year); }
    }
    interface Pick { void picked(int index); }
    interface Typed { void typed(String text); }
    interface Actions {
        /** language: the versions the user has asked for, 0 is any. */
        void open(MovieCatalog.Movie movie, int language);
        void hold(MovieHistory.Recent recent);
        void choose(String title, List<String> labels, int selected, Pick pick);
        void search(String text, Typed typed);
    }
    private static final class Row {
        final String name; final MovieStore.Query question; TvShelf shelf;
        Row(String name, MovieStore.Query question) { this.name = name; this.question = question; }
    }
    private static final String[] GENRES = {"Екшън", "Комедия", "Анимация", "Драма", "Трилър", "Ужаси", "Фантастика", "Приключенски", "Криминален", "Семейни"};
    private static final int ROW_CARDS = 30, COLUMNS = 8;
    private static final String CONTINUE = "Продължи гледането", ALL = "all";
    private final float unit;
    private final State state;
    private final MovieStore store;
    private final MovieHistory history;
    private final Actions actions;
    private final int gridHeight;
    private final LinearLayout filters, content;
    private final TextView status;
    private final List<Row> rows = new ArrayList<>();
    private final Posters posters;
    private TvShelf continued, grid;
    private TextView empty;
    private int asked = 2; // how many rows have been asked for from the sites

    /** gridHeight is the room for the results in pixels. */
    MovieBrowser(Context context, float unit, int gridHeight, State state, MovieStore store, MovieHistory history, Actions actions) {
        super(context);
        this.unit = unit; this.gridHeight = gridHeight; this.state = state; this.store = store; this.history = history; this.actions = actions;
        setOrientation(VERTICAL); setClipChildren(false); setClipToPadding(false);
        posters = new Posters(context, unit);
        HorizontalScrollView bar = new HorizontalScrollView(context);
        bar.setHorizontalScrollBarEnabled(false); bar.setClipChildren(false); bar.setClipToPadding(false); bar.setPadding(px(54), px(12), px(54), px(12));
        filters = TvTheme.buttons(context); filters.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(filters); addView(bar, new LayoutParams(LayoutParams.MATCH_PARENT, px(72)));
        status = TvTheme.line(context, unit, "", 18, TvTheme.MUTED, false);
        content = new LinearLayout(context); content.setOrientation(VERTICAL); content.setClipChildren(false); content.setClipToPadding(false);
        addView(content, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        rows.add(new Row("Нови филми", new MovieStore.Query("", 0, "", 1, 0)));
        rows.add(new Row("Филми с БГ аудио", new MovieStore.Query("", MovieCatalog.BG_AUDIO, "", 1, 0)));
        rows.add(new Row("Сериали", new MovieStore.Query("", 0, "", 2, 0)));
        for (String genre : GENRES) rows.add(new Row(genre, new MovieStore.Query("", 0, genre, 0, 0)));
        build();
    }

    // ---- the page ----

    private void build() {
        content.removeAllViews(); continued = grid = null; empty = null;
        for (Row row : rows) row.shelf = null;
        if (state.filtered()) {
            grid = new TvShelf(getContext(), unit, "", 166, 249, 1, posters, new TvShelf.Actions() {
                @Override public void open(TvShelf.Card card) { MovieBrowser.this.open(card, "", state.language); }
                @Override public void nearEnd() { if (!store.busy() && store.hasMore(state.question())) store.request(state.question(), true); }
            }).grid(COLUMNS);
            grid.setCards(waiting(2 * COLUMNS)); content.addView(grid, new LayoutParams(LayoutParams.MATCH_PARENT, gridHeight));
            empty = TvTheme.text(getContext(), unit, "Няма намерени заглавия. Промени филтрите или търси с друга дума.", 24, TvTheme.MUTED, false);
            empty.setGravity(Gravity.CENTER); empty.setVisibility(GONE); content.addView(empty, new LayoutParams(LayoutParams.MATCH_PARENT, px(300)));
        } else {
            continued = shelf(CONTINUE, new TvShelf.Actions() {
                @Override public void open(TvShelf.Card card) { state.row = CONTINUE; state.card = card.id; actions.open(((MovieHistory.Recent) card.data).movie, 0); }
                @Override public void hold(TvShelf.Card card) { actions.hold((MovieHistory.Recent) card.data); }
            });
            for (int i = 0; i < rows.size(); i++) {
                final Row row = rows.get(i); final int index = i;
                row.shelf = shelf(row.name, card -> open(card, row.name, row.question.language));
                row.shelf.setCards(waiting(10));
                row.shelf.setOnFocusChangeListener((v, focused) -> { if (focused && index + 3 > asked) { asked = index + 3; prepare(); } });
            }
            showHistory();
        }
        showFilters(); prepare(); refresh();
    }
    private TvShelf shelf(String name, TvShelf.Actions onCard) {
        TvShelf shelf = new TvShelf(getContext(), unit, name, 172, 258, 1, posters, onCard);
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT); lp.bottomMargin = px(6);
        content.addView(shelf, lp); return shelf;
    }
    private static List<TvShelf.Card> waiting(int count) { List<TvShelf.Card> out = new ArrayList<>(); for (int i = 0; i < count; i++) out.add(new TvShelf.Card("wait:" + i, "", "")); return out; }
    /** Loads what is old: the filtered list at once, the rows one after another as far as the user has gone. */
    private void prepare() {
        if (grid != null) { if (store.stale(state.question())) store.request(state.question(), false); return; }
        List<MovieStore.Query> list = new ArrayList<>();
        for (int i = 0; i < Math.min(rows.size(), Math.max(asked, 3)); i++) list.add(rows.get(i).question);
        store.prepare(list);
    }
    void showHistory() {
        if (continued == null) return;
        List<TvShelf.Card> cards = cards(history.recent());
        continued.setCards(cards); continued.setVisibility(cards.isEmpty() ? GONE : VISIBLE);
    }
    /** What was being watched, as cards with a line for the time; their data is the record itself. */
    static List<TvShelf.Card> cards(List<MovieHistory.Recent> list) {
        List<TvShelf.Card> cards = new ArrayList<>();
        for (MovieHistory.Recent recent : list) {
            TvShelf.Card card = new TvShelf.Card(recent.movie.main().page, recent.movie.title(), recent.label());
            card.image = recent.movie.poster(); card.progress = recent.part(); card.data = recent; cards.add(card);
        }
        return cards;
    }
    /** The catalogue has changed. */
    void refresh() {
        if (grid != null) {
            final TvShelf target = grid;
            store.show(Collections.singletonList(state.question()), Integer.MAX_VALUE, state.sort, answers -> { if (grid == target) fillGrid(answers.get(0)); });
        } else {
            List<MovieStore.Query> questions = new ArrayList<>(); for (Row row : rows) questions.add(row.question);
            store.show(questions, ROW_CARDS, 0, this::fillRows);
        }
        showStatus(-1);
    }
    private void fillRows(List<MovieStore.Answer> answers) {
        if (grid != null) return;
        for (int i = 0; i < answers.size(); i++) {
            Row row = rows.get(i); List<TvShelf.Card> cards = new ArrayList<>();
            for (MovieCatalog.Movie m : answers.get(i).titles) cards.add(card(m, row.question.language == 0));
            boolean pending = cards.isEmpty() && (i >= Math.max(asked, 3) || answers.get(i).loading);
            if (!cards.isEmpty()) cards.add(new TvShelf.Card(ALL, "Виж всички", ""));
            row.shelf.setCards(pending ? waiting(10) : cards);
            row.shelf.setVisibility(cards.isEmpty() && !pending ? GONE : VISIBLE);
            if (row.name.equals(state.row) && !cards.isEmpty()) { row.shelf.select(state.card); state.row = ""; }
        }
    }
    private void fillGrid(MovieStore.Answer answer) {
        List<TvShelf.Card> cards = new ArrayList<>(); Map<String, TvShelf.Card> fresh = new LinkedHashMap<>();
        for (MovieCatalog.Movie m : answer.titles) { TvShelf.Card card = card(m, state.language != MovieCatalog.BG_AUDIO); fresh.put(card.id, card); }
        // While the user looks through the list, what is on the screen keeps its place and the new titles follow it.
        TvShelf.Card at = grid.selection();
        if (state.sort == 0 && at != null && at.data != null && at != grid.cards().get(0)) for (TvShelf.Card old : grid.cards()) { TvShelf.Card same = fresh.remove(old.id); if (same != null) cards.add(same); }
        cards.addAll(fresh.values());
        boolean pending = cards.isEmpty() && answer.loading;
        grid.setCards(pending ? waiting(2 * COLUMNS) : cards);
        if (!state.card.isEmpty() && !cards.isEmpty()) { grid.select(state.card); state.card = ""; }
        boolean none = cards.isEmpty() && !pending;
        if (none && grid.isFocused()) filters.getChildAt(0).requestFocus();
        grid.setVisibility(none ? GONE : VISIBLE); empty.setVisibility(none ? VISIBLE : GONE);
        showStatus(cards.size());
    }
    private void showStatus(int count) {
        String text = store.busy() ? "Зареждане…" : store.status();
        if (count > 0) text = count + (count == 1 ? " заглавие" : " заглавия") + (text.isEmpty() ? "" : "   ·   " + text);
        if (count >= 0 || grid == null || store.busy()) status.setText(text);
    }
    static TvShelf.Card card(MovieCatalog.Movie m, boolean language) {
        boolean audio = false; for (MovieCatalog.Entry e : m.sources) audio |= e.bgAudio;
        List<String> facts = new ArrayList<>();
        if (m.year() > 0) facts.add("" + m.year());
        if (m.main().series) facts.add("Сериал"); else for (String genre : m.genres()) if (genre.length() < 14) { facts.add(genre); break; }
        TvShelf.Card card = new TvShelf.Card(m.main().page, m.title(), String.join("  ·  ", facts));
        card.image = m.poster(); card.data = m; if (audio && language) card.badge = "БГ аудио";
        return card;
    }
    private void open(TvShelf.Card card, String row, int language) {
        if (ALL.equals(card.id)) {
            for (Row r : rows) if (r.name.equals(row)) { state.clear(); state.genre = r.question.genre; state.language = r.question.language; state.kind = r.question.kind; }
            build(); post(() -> { if (grid != null) grid.requestFocusFromTouch(); });
        } else if (card.data != null) { state.row = row; state.card = card.id; actions.open((MovieCatalog.Movie) card.data, language); }
    }
    /** The view that takes the focus when the page opens. */
    View first() {
        if (grid != null) return grid;
        if (state.row.equals(CONTINUE) && continued.selection() != null) { continued.select(state.card); return continued; }
        for (Row row : rows) if (row.name.equals(state.row)) return row.shelf;
        return continued.getVisibility() == VISIBLE ? continued : rows.get(0).shelf;
    }
    /** BACK first removes the filters. Returns whether there were any. */
    boolean back() {
        if (!state.filtered()) return false;
        state.clear(); build(); first().requestFocusFromTouch(); return true;
    }

    // ---- search and filters ----

    private void showFilters() {
        View focused = filters.findFocus(); Object tag = focused == null ? null : focused.getTag();
        filters.removeAllViews();
        chip("search", state.query.isEmpty() ? "⌕  Търсене" : "⌕  " + state.query, !state.query.isEmpty(), this::search);
        chip("films", "Филми", state.kind == 1, () -> { state.kind = state.kind == 1 ? 0 : 1; changed(); });
        chip("series", "Сериали", state.kind == 2, () -> { state.kind = state.kind == 2 ? 0 : 2; changed(); });
        chip("audio", "БГ аудио", state.language == MovieCatalog.BG_AUDIO, () -> { state.language = state.language == MovieCatalog.BG_AUDIO ? 0 : MovieCatalog.BG_AUDIO; changed(); });
        chip("subs", "БГ субтитри", state.language == MovieCatalog.BG_SUBS, () -> { state.language = state.language == MovieCatalog.BG_SUBS ? 0 : MovieCatalog.BG_SUBS; changed(); });
        chip("genre", state.genre.isEmpty() ? "Жанр" : state.genre, !state.genre.isEmpty(), this::chooseGenre);
        chip("year", state.year == 0 ? "Година" : "" + state.year, state.year != 0, this::chooseYear);
        chip("sort", new String[]{"Подредба", "По име", "По година"}[state.sort], state.sort != 0, () -> actions.choose("Подредба", Arrays.asList("Както е в сайтовете", "По име", "Най-новите първо"), state.sort, i -> { state.sort = i; changed(); }));
        if (state.filtered()) chip("clear", "×  Изчисти", false, () -> { state.clear(); changed(); });
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT); lp.leftMargin = px(26);
        filters.addView(status, lp);
        if (tag != null) { View same = filters.findViewWithTag(tag); (same == null ? filters.getChildAt(0) : same).requestFocus(); }
    }
    private void chip(String tag, String label, boolean chosen, Runnable action) {
        TextView chip = TvTheme.button(getContext(), unit, label, false, action);
        chip.setTag(tag); chip.setFocusableInTouchMode(true); chip.setMaxWidth(px(330)); TvTheme.chip(chip, unit, chosen);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, px(48)); if (filters.getChildCount() > 0) lp.leftMargin = px(10);
        filters.addView(chip, lp);
    }
    private void changed() { state.card = state.row = ""; build(); }
    void search() { actions.search(state.query, text -> { state.query = text.trim(); changed(); }); }
    private void chooseGenre() {
        List<String> values = store.genres(); if (values.isEmpty()) values = new ArrayList<>(MovieSources.COMMON_GENRES);
        final List<String> genres = values; genres.add(0, "Всички жанрове");
        actions.choose("Жанр", genres, Math.max(0, genres.indexOf(state.genre)), i -> { state.genre = i == 0 ? "" : genres.get(i); changed(); });
    }
    private void chooseYear() {
        final List<Integer> years = store.years(); List<String> labels = new ArrayList<>(); labels.add("Всички години"); for (int year : years) labels.add("" + year);
        actions.choose("Година", labels, years.indexOf(state.year) + 1, i -> { state.year = i == 0 ? 0 : years.get(i - 1); changed(); });
    }

    // ---- posters ----

    /** Draws the picture of a card, or its title until the picture is there. */
    static final class Posters implements TvShelf.Painter {
        private final Context context; private final float unit;
        private final TextPaint letters = new TextPaint(Paint.ANTI_ALIAS_FLAG); private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Posters(Context context, float unit) { this.context = context; this.unit = unit; letters.setTypeface(TvTheme.font(true)); }
        @Override public void picture(Canvas canvas, RectF edges, float radius, TvShelf.Card card, View row) {
            MovieArtwork.Picture picture = MovieArtwork.get(context).get(card.image, Math.round(edges.width()), row);
            if (picture != null) picture.draw(canvas, paint, edges, radius);
            else placeholder(canvas, paint, letters, edges, radius, ALL.equals(card.id) ? "Виж\nвсички\n→" : card.title, unit);
        }
    }
    /** What is in place of a poster that is missing or still on the way: a dark plate with the title. */
    static void placeholder(Canvas canvas, Paint paint, TextPaint letters, RectF edges, float radius, String title, float unit) {
        paint.setShader(null); paint.setColor(title.isEmpty() ? 0xFF121921 : 0xFF1A2632); canvas.drawRoundRect(edges, radius, radius, paint);
        if (title.isEmpty()) return;
        letters.setTextSize(edges.width() * 0.125f); letters.setColor(0xFFC3CEDA); letters.setTextAlign(Paint.Align.CENTER);
        String[] lines = title.indexOf('\n') >= 0 ? title.split("\n") : TvShelf.lines(title, letters, edges.width() * 0.84f, 5);
        float step = letters.getTextSize() * 1.2f, y = edges.centerY() - (lines.length - 1) * step / 2 + letters.getTextSize() * 0.35f;
        for (String line : lines) { canvas.drawText(line, edges.centerX(), y, letters); y += step; }
    }
    private int px(float value) { return Math.round(value * unit); }
}
