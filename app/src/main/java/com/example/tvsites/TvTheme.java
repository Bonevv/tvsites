package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The look shared by all screens: almost black background, blue for what is selected, condensed type, few frames. */
final class TvTheme {
    static final int BACKGROUND = 0xFF0A0E13;
    static final int SURFACE = 0xFF131A22;
    static final int SURFACE_ALT = 0xFF1E2935;
    static final int BUTTON = 0xFF1A232D;
    static final int TEXT = 0xFFF4F6F9;
    static final int MUTED = 0xFFA5B1BF;
    static final int OUTLINE = 0xFF2A3644;
    /** Frame and light around the selected item. */
    static final int FOCUS = 0xFF41B9FF;
    /** Filling of the selected button; dark enough for white text. */
    static final int FILL = 0xFF0B74C4;
    static final int BLUE = 0xFF2FA9F5;
    static final int BLUE_LIGHT = 0xFF8FD3FF;
    static final int PRESSED = 0xFF095E9F;
    static final int PLAYING = 0xFF27D3A0;
    static final int WARNING = 0xFFFFC166;
    static final int FAILURE = 0xFFFF6576;
    static final int LIVE = 0xFFFF4D5E;

    private static final Typeface REGULAR = Typeface.create("sans-serif-condensed", Typeface.NORMAL);
    private static final Typeface BOLD = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    static Typeface font(boolean bold) { return bold ? BOLD : REGULAR; }

    static GradientDrawable panel(float radius, int color, int stroke, float width) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        if (stroke != 0) d.setStroke(Math.max(1, Math.round(width)), stroke);
        return d;
    }
    static GradientDrawable background() {
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF13212E, 0xFF0C1218, BACKGROUND, BACKGROUND});
    }
    /** The wide picture area at the top of a page: light comes from the left and disappears to the right. */
    static GradientDrawable hero(float radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF123A59, 0xFF10273B, 0xFF0F1720});
        d.setCornerRadius(radius);
        return d;
    }
    static StateListDrawable control(float unit, boolean selected) {
        return states(unit, 10, selected ? 0xFF16364F : BUTTON);
    }
    /** Control with a coloured accent when idle (danger, warning...). */
    static StateListDrawable tinted(float unit, int idleFill, int idleStroke) {
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_focused}, new Glow(unit, 10, FILL, 0));
        d.addState(new int[]{}, panel(10 * unit, idleFill, idleStroke, unit));
        return d;
    }
    static StateListDrawable navigation(float unit, boolean selected) {
        return states(unit, 10, 0);
    }
    private static StateListDrawable states(float unit, float radius, int idle) {
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed}, new Glow(unit, radius, PRESSED, 0));
        d.addState(new int[]{android.R.attr.state_focused}, new Glow(unit, radius, FILL, 0));
        d.addState(new int[]{}, panel(radius * unit, idle, 0, 0));
        return d;
    }
    static void focus(View view, boolean focused) {
        view.animate().scaleX(focused ? 1.04f : 1f).scaleY(focused ? 1.04f : 1f).setDuration(130).start();
        view.setTranslationZ(focused ? 1f : 0f); // above its neighbours, without a shadow of its own
    }
    static LayerDrawable progress(float unit) {
        Drawable track = panel(3 * unit, 0x33FFFFFF, 0, 0);
        Drawable fill = new ClipDrawable(panel(3 * unit, BLUE, 0, 0), Gravity.START, ClipDrawable.HORIZONTAL);
        LayerDrawable drawable = new LayerDrawable(new Drawable[]{track, fill});
        drawable.setId(0, android.R.id.background);
        drawable.setId(1, android.R.id.progress);
        return drawable;
    }

    /** Soft blue light around a rounded rectangle. Half of it falls inside of the edges, so what it surrounds is drawn afterwards. */
    static void light(Canvas canvas, Paint paint, RectF edges, float radius, float unit) {
        final int steps = 8;
        paint.setStyle(Paint.Style.STROKE);
        for (int i = steps; i > 0; i--) { // the strokes lie on top of each other: no seams between them
            paint.setStrokeWidth(2 * i * 18f / steps * unit);
            paint.setColor(FOCUS & 0xFFFFFF | Math.round(100f * (2 * (steps - i) + 1) / (steps * steps)) << 24);
            canvas.drawRoundRect(edges, radius, radius, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    /** Background of the selected control: filled, with light around it. The parent must not clip its children. */
    static final class Glow extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF edges = new RectF();
        private final float unit, radius;
        private final int fill, line;
        Glow(float unit, float radius, int fill, int line) { this.unit = unit; this.radius = radius * unit; this.fill = fill; this.line = line; }
        @Override public void draw(Canvas canvas) {
            edges.set(getBounds());
            light(canvas, paint, edges, radius, unit);
            if (fill != 0) { paint.setColor(fill); canvas.drawRoundRect(edges, radius, radius, paint); }
            if (line != 0) {
                float half = 1.5f * unit;
                edges.inset(half, half);
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2 * half); paint.setColor(line);
                canvas.drawRoundRect(edges, radius - half, radius - half, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }
        @Override public void getOutline(Outline outline) { outline.setRoundRect(getBounds(), radius); outline.setAlpha(0f); }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
    /** Plain text in the shared type. Sizes are in layout units. */
    static TextView text(Context context, float unit, String value, float size, int color, boolean bold) {
        TextView t = new TextView(context);
        t.setText(value); t.setTextColor(color); t.setTypeface(font(bold));
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit);
        return t;
    }
    /** The same on one line, cut with dots. */
    static TextView line(Context context, float unit, String value, float size, int color, boolean bold) {
        TextView t = text(context, unit, value, size, color, bold);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }
    /** Coloured text of a button; almost white on the blue of the selected one. */
    static TextView tint(TextView view, int color) {
        view.setTextColor(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_focused}, {}}, new int[]{0xFFE3F1FD, color}));
        return view;
    }
    /** The same for a text inside of a button. Call it before the text is added to its parent. */
    static TextView soft(TextView view, int color) { view.setDuplicateParentStateEnabled(true); return tint(view, color); }
    static TextView button(Context context, float unit, String label, boolean primary, Runnable action) {
        TextView b = line(context, unit, label, 21, TEXT, true);
        b.setGravity(Gravity.CENTER); b.setPadding(Math.round(24 * unit), 0, Math.round(24 * unit), 0);
        b.setId(View.generateViewId()); b.setFocusable(true); b.setClickable(true);
        b.setBackground(control(unit, primary)); b.setOnClickListener(v -> action.run());
        return b;
    }
    /** Buttons side by side. A sign from another font must not move its button down: ↑ would then go to the neighbour instead of out of the row. */
    static LinearLayout buttons(Context context) {
        LinearLayout row = new LinearLayout(context) {
            /** ← and → move only among them: after the last one the choice must not jump to something higher or lower. */
            @Override public View focusSearch(View focused, int direction) {
                return direction == FOCUS_LEFT || direction == FOCUS_RIGHT ? FocusFinder.getInstance().findNextFocus(this, focused, direction) : super.focusSearch(focused, direction);
            }
        };
        row.setBaselineAligned(false); row.setClipChildren(false); row.setClipToPadding(false);
        return row;
    }
    /** Scrolling list whose selected row may shine into the edge, while the rows scrolled away stay hidden. */
    static ScrollView scroll(Context context, ViewGroup content, int edge) {
        ScrollView view = new ScrollView(context) {
            @Override protected void dispatchDraw(Canvas canvas) {
                int saved = canvas.save();
                canvas.clipRect(getScrollX(), getScrollY(), getScrollX() + getWidth(), getScrollY() + getHeight());
                super.dispatchDraw(canvas);
                canvas.restoreToCount(saved);
            }
            /** The light around the chosen row is shown as well, and from the last row one press leads to the buttons below. */
            @Override protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect) {
                if (getChildCount() == 0) return 0;
                int y = getScrollY(), target = y, limit = Math.max(0, getChildAt(0).getHeight() + 2 * edge - getHeight());
                if (rect.top - edge < y) target = rect.top - edge;
                else if (rect.bottom + edge > y + getHeight()) target = rect.bottom + edge - getHeight();
                return Math.max(0, Math.min(limit, target)) - y;
            }
        };
        view.setVerticalScrollBarEnabled(false); view.setClipToPadding(false); view.setClipChildren(false);
        view.setPadding(edge, edge, edge, edge);
        content.setClipChildren(false); content.setClipToPadding(false);
        view.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return view;
    }
    /** „остават 45 мин“, „остават 2 ч 18 мин“. */
    static String left(long milliseconds) {
        long minutes = Math.max(1, (milliseconds + 59999) / 60000), hours = minutes / 60;
        return "остават " + (hours == 0 ? "" : hours + " ч") + (hours > 0 && minutes % 60 > 0 ? " " : "") + (hours > 0 && minutes % 60 == 0 ? "" : minutes % 60 + " мин");
    }
    /** Turns a text button into a round filter button. */
    static void chip(TextView view, float unit, boolean chosen) {
        view.setTextColor(chosen ? TEXT : 0xFFC6D0DB);
        view.setBackground(states(unit, 24, chosen ? 0xFF1C4A6E : BUTTON));
    }
    private TvTheme() {}
}
