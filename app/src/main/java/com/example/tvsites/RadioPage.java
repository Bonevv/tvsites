package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

/** The station that is playing: its card, the song when the stream sends it, the buttons and below them all other stations. */
@android.annotation.SuppressLint("ViewConstructor")
final class RadioPage extends FrameLayout {
    private final float unit;
    private final TextView state, name, song, genre;
    private final LinearLayout buttons;
    private final View card;
    private final Bars bars;
    private final TvShelf stations;
    private RadioStation station;

    RadioPage(Context context, float unit, TvHero.Plate plate, TvShelf stations, View... actions) {
        super(context);
        this.unit = unit; this.stations = stations;
        setClipChildren(false);
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL); column.setClipChildren(false); column.setClipToPadding(false);
        column.setPadding(0, px(116), 0, 0);

        LinearLayout top = new LinearLayout(context); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(px(54), 0, px(54), 0);
        final RectF edges = new RectF();
        card = new View(context) {
            @Override protected void onDraw(Canvas canvas) { edges.set(0, 0, getWidth(), getHeight()); if (station != null) plate.draw(canvas, edges, 16 * RadioPage.this.unit, station.id, this); }
        };
        top.addView(card, new LinearLayout.LayoutParams(px(486), px(270)));
        LinearLayout texts = new LinearLayout(context); texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout live = new LinearLayout(context); live.setGravity(Gravity.CENTER_VERTICAL);
        bars = new Bars(context, unit); live.addView(bars, new LinearLayout.LayoutParams(px(30), px(24)));
        state = TvTheme.line(context, unit, "", 21, TvTheme.PLAYING, true);
        LinearLayout.LayoutParams after = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT); after.leftMargin = px(12); live.addView(state, after);
        texts.addView(live);
        name = TvTheme.line(context, unit, "", 58, TvTheme.TEXT, true); texts.addView(name, top(4));
        song = TvTheme.text(context, unit, "", 32, TvTheme.BLUE_LIGHT, false);
        song.setMaxLines(2); song.setEllipsize(TextUtils.TruncateAt.END); song.setLineSpacing(0, 0.98f); texts.addView(song, top(8));
        genre = TvTheme.line(context, unit, "", 21, TvTheme.MUTED, false); texts.addView(genre, top(12));
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); right.leftMargin = px(44);
        top.addView(texts, right);
        column.addView(top, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, px(270)));

        buttons = TvTheme.buttons(context); buttons.setPadding(px(54), 0, px(54), 0);
        for (int i = 0; i < actions.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(60), 1f); if (i > 0) lp.leftMargin = px(14);
            buttons.addView(actions[i], lp);
        }
        column.addView(buttons, top(56));
        column.addView(stations, top(46));
        addView(column, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        TextClock clock = new TextClock(context);
        clock.setFormat12Hour("HH:mm"); clock.setFormat24Hour("HH:mm");
        clock.setTypeface(TvTheme.font(true)); clock.setTextColor(TvTheme.TEXT); clock.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 32 * unit);
        LayoutParams corner = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END); corner.topMargin = px(36); corner.rightMargin = px(54);
        addView(clock, corner);
    }
    private int px(float value) { return Math.round(value * unit); }
    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT); lp.topMargin = px(margin); return lp;
    }

    void show(RadioStation value) {
        station = value;
        name.setText(value.name); genre.setText(value.genre); setSong("");
        card.invalidate(); stations.select(value.id);
        // The light in the corner has the colour of the station.
        int near = mix(TvTheme.BACKGROUND, value.color, 0.42f), middle = mix(TvTheme.BACKGROUND, value.color, 0.12f);
        setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{near, middle, TvTheme.BACKGROUND, TvTheme.BACKGROUND}));
    }
    private static int mix(int a, int b, float part) {
        return Color.rgb(Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * part), Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * part),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * part));
    }
    void setState(String text, int color, boolean playing) { state.setText(text); state.setTextColor(color); bars.set(playing, color); }
    void setSong(String text) { if (!text.contentEquals(song.getText())) song.setText(text); song.setVisibility(text.isEmpty() ? GONE : VISIBLE); }
    void focusFirst() { buttons.getChildAt(0).requestFocusFromTouch(); }

    /** Four small bars that move while something is heard. */
    private static final class Bars extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float unit;
        private boolean moving;
        private final Runnable next = this::invalidate;
        Bars(Context context, float unit) { super(context); this.unit = unit; }
        void set(boolean playing, int color) { moving = playing; paint.setColor(color); invalidate(); }
        @Override protected void onDraw(Canvas canvas) {
            float w = 5 * unit, gap = 3.4f * unit, h = getHeight();
            double time = android.os.SystemClock.uptimeMillis() / 1000.0;
            for (int i = 0; i < 4; i++) {
                float part = moving ? (float) (0.55 + 0.45 * Math.sin(time * (5.1 + i * 1.7) + i * 1.9)) : 0.16f, x = i * (w + gap);
                canvas.drawRoundRect(x, h - Math.max(w, h * part), x + w, h, w / 2, w / 2, paint);
            }
            removeCallbacks(next);
            if (moving && isShown()) postDelayed(next, 110);
        }
        @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); removeCallbacks(next); }
    }
}
