package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

/** The wide banner at the top of a page: what it is about on the left, its picture fading in from the right. */
@android.annotation.SuppressLint("ViewConstructor")
final class TvHero extends FrameLayout {
    interface Plate { void draw(Canvas canvas, RectF edges, float radius, String name, View waiter); }
    private static final int BASE = 0xFF101A24;
    private final float unit;
    private final Plate plate;
    private final LinearLayout buttons;
    private final TextView caption, title, line, text;
    private final ProgressBar progress;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final RectF edges = new RectF(), side = new RectF();
    private Shader light, shade;
    private String image = "", name = "";

    TvHero(Context context, float unit, Plate plate) {
        super(context);
        this.unit = unit; this.plate = plate;
        setWillNotDraw(false); setClipChildren(false); setClipToPadding(false);
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL); column.setGravity(Gravity.CENTER_VERTICAL);
        column.setClipChildren(false); column.setClipToPadding(false);
        column.setPadding(px(40), px(20), 0, px(22));
        caption = TvTheme.line(context, unit, "", 18, TvTheme.BLUE_LIGHT, true); column.addView(caption);
        title = TvTheme.text(context, unit, "", 44, TvTheme.TEXT, true);
        title.setMaxLines(2); title.setEllipsize(TextUtils.TruncateAt.END); title.setLineSpacing(0, 0.95f);
        column.addView(title, top(6));
        line = TvTheme.line(context, unit, "", 21, TvTheme.TEXT, false); column.addView(line, top(6));
        progress = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000); progress.setProgressDrawable(TvTheme.progress(unit));
        LinearLayout.LayoutParams bar = new LinearLayout.LayoutParams(px(430), px(6)); bar.topMargin = px(12); column.addView(progress, bar);
        text = TvTheme.text(context, unit, "", 19, TvTheme.MUTED, false);
        text.setMaxLines(2); text.setEllipsize(TextUtils.TruncateAt.END); column.addView(text, top(12));
        buttons = TvTheme.buttons(context);
        column.addView(buttons, top(18));
        addView(column, new LayoutParams(px(760), LayoutParams.MATCH_PARENT, Gravity.START));
    }
    void set(String captionText, String titleText, String lineText, float part, String description) {
        put(caption, captionText); put(title, titleText); put(line, lineText); put(text, description);
        title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(titleText.length() > 42 ? 34 : 44));
        progress.setVisibility(part < 0 ? GONE : VISIBLE);
        if (part >= 0) progress.setProgress(Math.round(part * 1000));
    }
    private static void put(TextView view, String value) {
        if (!value.contentEquals(view.getText())) view.setText(value);
        view.setVisibility(value.isEmpty() ? GONE : VISIBLE);
    }
    /** Picture of the programme (may be empty) and name of the channel for its logo. */
    void setPicture(String url, String channel) { if (!url.equals(image) || !channel.equals(name)) { image = url; name = channel; invalidate(); } }
    TextView addButton(String label, boolean primary, Runnable action) {
        TextView b = TvTheme.button(getContext(), unit, label, primary, action);
        b.setOnFocusChangeListener(TvTheme::focus);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, px(56));
        b.setMinWidth(px(190)); if (buttons.getChildCount() > 0) lp.leftMargin = px(16);
        buttons.addView(b, lp); return b;
    }
    private int px(float v) { return Math.round(v * unit); }
    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT); lp.topMargin = px(margin); return lp;
    }
    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        light = new LinearGradient(0, 0, w * 0.5f, 0, 0xFF17405F, BASE, Shader.TileMode.CLAMP);
        shade = new LinearGradient(w * 0.46f, 0, w * 0.78f, 0, BASE, BASE & 0xFFFFFF, Shader.TileMode.CLAMP);
    }
    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), radius = 16 * unit;
        edges.set(0, 0, w, h);
        paint.setColor(0xFFFFFFFF); paint.setShader(light); canvas.drawRoundRect(edges, radius, radius, paint); paint.setShader(null);
        side.set(w * 0.46f, 0, w, h);
        MovieArtwork.Picture picture = MovieArtwork.get(getContext()).get(image, Math.round(side.width()), this);
        if (picture != null) {
            picture.draw(canvas, paint, side, radius);
            paint.setColor(0xFFFFFFFF); paint.setShader(shade); canvas.drawRect(w * 0.46f - 1, 0, w * 0.78f, h, paint); paint.setShader(null);
        }
        if (name.isEmpty()) return;
        float pw = picture == null ? 352 * unit : 150 * unit, ph = pw * 0.5625f, gap = picture == null ? 64 * unit : 22 * unit;
        side.set(w - gap - pw, picture == null ? (h - ph) / 2f : h - gap - ph, w - gap, picture == null ? (h + ph) / 2f : h - gap);
        plate.draw(canvas, side, 12 * unit, name, this);
    }
}
