package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** The bar over a playing channel: its logo, what is on now, what follows and, after OK, the buttons. The picture stays visible above it. */
@android.annotation.SuppressLint("ViewConstructor")
final class TvPlayerBar extends FrameLayout {
    private final float unit;
    private final LinearLayout following, times, buttons;
    private final TextView channel, title, start, end, left, nextTitle, nextTime, status, hint, clock;
    private final ProgressBar progress;
    private final View logo;
    private final SimpleDateFormat hours = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private String name = "";

    TvPlayerBar(Context context, float unit, TvHero.Plate plate, View... actions) {
        super(context);
        this.unit = unit;
        setClipChildren(false);
        LinearLayout bottom = new LinearLayout(context);
        bottom.setOrientation(LinearLayout.VERTICAL); bottom.setClipChildren(false); bottom.setClipToPadding(false);
        bottom.setPadding(px(54), px(120), px(54), px(32));
        bottom.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{TvTheme.BACKGROUND & 0xFFFFFF, 0xD90A0E13, 0xF70A0E13}));

        LinearLayout info = new LinearLayout(context); info.setGravity(Gravity.CENTER_VERTICAL);
        final RectF edges = new RectF();
        logo = new View(context) {
            @Override protected void onDraw(Canvas canvas) { edges.set(0, 0, getWidth(), getHeight()); if (!name.isEmpty()) plate.draw(canvas, edges, 12 * TvPlayerBar.this.unit, name, this); }
        };
        info.addView(logo, new LinearLayout.LayoutParams(px(206), px(116)));
        LinearLayout now = new LinearLayout(context); now.setOrientation(LinearLayout.VERTICAL);
        channel = TvTheme.line(context, unit, "", 21, TvTheme.BLUE_LIGHT, true); now.addView(channel);
        title = TvTheme.line(context, unit, "", 40, TvTheme.TEXT, true); now.addView(title, top(0));
        times = new LinearLayout(context); times.setGravity(Gravity.CENTER_VERTICAL);
        start = TvTheme.line(context, unit, "", 19, 0xFFD5DCE5, false); times.addView(start);
        progress = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000); progress.setProgressDrawable(TvTheme.progress(unit));
        LinearLayout.LayoutParams bar = new LinearLayout.LayoutParams(0, px(6), 1f); bar.leftMargin = bar.rightMargin = px(14); times.addView(progress, bar);
        end = TvTheme.line(context, unit, "", 19, 0xFFD5DCE5, false); times.addView(end);
        left = TvTheme.line(context, unit, "", 19, TvTheme.MUTED, false);
        LinearLayout.LayoutParams room = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT); room.leftMargin = px(20); times.addView(left, room);
        now.addView(times, top(8));
        LinearLayout.LayoutParams middle = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); middle.leftMargin = px(30);
        info.addView(now, middle);
        following = new LinearLayout(context); following.setOrientation(LinearLayout.VERTICAL);
        following.addView(TvTheme.line(context, unit, "СЛЕДВА", 17, TvTheme.MUTED, true));
        nextTitle = TvTheme.text(context, unit, "", 25, 0xFFE3E9F0, true); nextTitle.setMaxLines(2); nextTitle.setEllipsize(TextUtils.TruncateAt.END); nextTitle.setLineSpacing(0, 0.98f);
        following.addView(nextTitle, top(6));
        nextTime = TvTheme.line(context, unit, "", 19, TvTheme.MUTED, false); following.addView(nextTime, top(4));
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(px(330), LayoutParams.WRAP_CONTENT); right.leftMargin = px(56);
        info.addView(following, right);
        bottom.addView(info, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        status = TvTheme.line(context, unit, "", 20, TvTheme.BLUE_LIGHT, false); bottom.addView(status, top(18));
        buttons = new LinearLayout(context); buttons.setClipChildren(false); buttons.setClipToPadding(false);
        for (int i = 0; i < actions.length; i++) {
            View button = actions[i];
            if (button.getId() == NO_ID) button.setId(generateViewId());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(58), 1f); if (i > 0) lp.leftMargin = px(14);
            buttons.addView(button, lp);
        }
        // The focus stays in the row: up and down do nothing, the ends do not jump.
        for (int i = 0; i < actions.length; i++) {
            actions[i].setNextFocusUpId(actions[i].getId()); actions[i].setNextFocusDownId(actions[i].getId());
            actions[i].setNextFocusLeftId(actions[Math.max(0, i - 1)].getId()); actions[i].setNextFocusRightId(actions[Math.min(actions.length - 1, i + 1)].getId());
        }
        LinearLayout.LayoutParams row = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT); row.topMargin = px(24); bottom.addView(buttons, row);
        hint = TvTheme.line(context, unit, "OK  Управление     ↑ ↓  Канал     ←  Друг поток     →  Друг сайт     0–9  Номер", 17, TvTheme.MUTED, false);
        bottom.addView(hint, top(20));
        addView(bottom, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        clock = TvTheme.line(context, unit, "", 32, TvTheme.TEXT, true); clock.setShadowLayer(8 * unit, 0, 0, 0xE6000000);
        clock.setPadding(px(16), px(10), px(16), px(10)); // room for the shadow
        LayoutParams corner = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END); corner.topMargin = px(26); corner.rightMargin = px(38);
        addView(clock, corner);
        setControls(false);
    }
    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT); lp.topMargin = px(margin); return lp;
    }
    private int px(float value) { return Math.round(value * unit); }

    /** Any of the two events may be missing. */
    void show(int number, String channelName, boolean favourite, EpgGuide.Event event, EpgGuide.Event next, long now) {
        if (!channelName.equals(name)) { name = channelName; logo.invalidate(); }
        put(clock, hours.format(new Date(now)));
        put(channel, (number > 0 ? number + "   " : "") + (event == null ? "НА ЖИВО" : channelName) + (favourite ? "   ★" : ""));
        put(title, event == null ? channelName : event.title);
        times.setVisibility(event == null ? GONE : VISIBLE);
        if (event != null) {
            put(start, hours.format(new Date(event.start))); put(end, hours.format(new Date(event.end)));
            put(left, TvTheme.left(event.end - now));
            progress.setProgress((int) Math.max(0, Math.min(1000, (now - event.start) * 1000 / Math.max(1, event.end - event.start))));
        }
        following.setVisibility(next == null ? GONE : VISIBLE);
        if (next != null) { put(nextTitle, next.title); put(nextTime, hours.format(new Date(next.start)) + " – " + hours.format(new Date(next.end))); }
    }
    private static void put(TextView view, String value) { if (!value.contentEquals(view.getText())) view.setText(value); }
    void setStatus(String text, int color) { put(status, text); status.setTextColor(color); status.setVisibility(text.isEmpty() ? GONE : VISIBLE); }
    /** With the buttons the bar takes the arrows and OK; without them they change the channel. */
    void setControls(boolean open) { buttons.setVisibility(open ? VISIBLE : GONE); hint.setVisibility(open ? GONE : VISIBLE); }
    void focusFirst() { buttons.getChildAt(0).requestFocusFromTouch(); }
}
