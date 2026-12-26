package com.example.tvsites;

import android.content.Context;
import android.graphics.Rect;
import android.view.View;
import android.widget.ScrollView;

/** Page under the top bar: a selected row of cards always stops at the same place below the bar. */
@android.annotation.SuppressLint("ViewConstructor")
final class TvPage extends ScrollView {
    private final float unit;
    TvPage(Context context, float unit) {
        super(context);
        this.unit = unit;
        setFillViewport(true);
        setClipChildren(false);
        setClipToPadding(false);
        setVerticalScrollBarEnabled(false);
    }
    @Override protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect) {
        if (getChildCount() == 0) return 0;
        View page = getChildAt(0);
        int bar = Math.round(104 * unit), edge = Math.round(44 * unit), visible = getHeight() - bar - edge;
        int limit = Math.max(0, page.getHeight() - getHeight()), y = getScrollY(), target = y;
        // Rows of cards are as wide as the page. The focus cannot tell it: with an arrow key the page is asked before the focus has moved.
        if (rect.width() > page.getWidth() * 0.9f) target = rect.top - bar;
        else if (rect.bottom <= getHeight() - edge) target = 0; // buttons of the first screen are shown together with everything above them
        else if (rect.height() > visible || rect.top < y + bar) target = rect.top - bar;
        else if (rect.bottom > y + getHeight() - edge) target = rect.bottom - getHeight() + edge;
        // The first controls of a page show its heading as well.
        if (target < Math.round(150 * unit)) target = 0;
        return Math.max(0, Math.min(limit, target)) - y;
    }
    private AppNavigation bar;
    void setBar(AppNavigation value) { bar = value; }
    @Override protected void onScrollChanged(int l, int t, int oldl, int oldt) {
        super.onScrollChanged(l, t, oldl, oldt);
        if (bar != null) bar.setScrolled(t);
    }
}
