package com.example.tvsites;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Non-focusable confirmation, so typing never moves D-pad focus. */
@android.annotation.SuppressLint("ViewConstructor")
final class ChannelNumberOverlay extends LinearLayout {
    private final TextView number, channel;

    ChannelNumberOverlay(Context context, float unit) {
        super(context);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(Math.round(28 * unit), Math.round(16 * unit), Math.round(30 * unit), Math.round(18 * unit));
        setBackground(TvTheme.panel(14 * unit, 0xF2131A22, 0, 0));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        number = TvTheme.line(context, unit, "", 64, TvTheme.TEXT, true);
        addView(number);
        LinearLayout labels = new LinearLayout(context); labels.setOrientation(VERTICAL);
        channel = TvTheme.line(context, unit, "", 27, TvTheme.TEXT, true); labels.addView(channel);
        labels.addView(TvTheme.line(context, unit, "OK  Гледай     Назад  Отказ", 17, TvTheme.MUTED, false));
        LayoutParams lp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); lp.leftMargin = Math.round(26 * unit);
        addView(labels, lp);
    }

    void show(String digits, String name) {
        number.setText(digits);
        channel.setText(name == null ? "Няма такъв канал" : name);
        channel.setTextColor(name == null ? TvTheme.WARNING : TvTheme.TEXT);
        setContentDescription("Канал " + digits + ". " + channel.getText());
        setVisibility(VISIBLE);
    }
}
