package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

/** The bar with the sections, the time and the search; absent during playback and website browsing. */
@android.annotation.SuppressLint("ViewConstructor")
final class AppNavigation extends FrameLayout {
    interface Listener { void select(int section); }
    /** Not a page of its own: the programme opens over the television page. */
    static final int GUIDE = 6;
    private static final int[] SECTIONS = {5, 0, GUIDE, 1, 2, 3, 4}, ICONS = {5, 0, 7, 1, 2, 3, 4};
    private static final String[] NAMES = {"Начало", "Телевизия", "Програма", "Видеотека", "Радио", "Сайтове", "Настройки"};
    private final float unit;
    private final Tab[] tabs = new Tab[SECTIONS.length];
    private final View shade;
    private int selected;
    private Runnable contentAction, searchAction;

    AppNavigation(Context context, float unit, Listener listener) {
        super(context);
        this.unit = unit;
        setClipChildren(false); setClipToPadding(false); setElevation(px(24));
        // Under the bar the page is dark only while something is scrolled beneath it.
        shade = new View(context);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{TvTheme.BACKGROUND, TvTheme.BACKGROUND, 0xF20A0E13, 0x000A0E13}));
        shade.setAlpha(0f);
        addView(shade, new LayoutParams(LayoutParams.MATCH_PARENT, px(124), Gravity.TOP));
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL); header.setClipChildren(false); header.setClipToPadding(false);
        header.setPadding(px(54), 0, px(48), 0);
        addView(header, new LayoutParams(LayoutParams.MATCH_PARENT, px(96), Gravity.TOP));

        ImageView logo = new ImageView(context);
        int icon = context.getResources().getIdentifier("app_icon", "drawable", context.getPackageName());
        if (icon != 0) logo.setImageResource(icon);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        header.addView(logo, new LinearLayout.LayoutParams(px(50), px(50)));
        LinearLayout.LayoutParams brand = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        brand.leftMargin = px(12); brand.rightMargin = px(34);
        header.addView(label("TVsites", 30, true), brand);

        for (int i = 0; i < SECTIONS.length; i++) {
            final int section = SECTIONS[i];
            Tab tab = new Tab(context, ICONS[i], NAMES[i]);
            tab.setTag("nav:" + section);
            tab.setOnClickListener(v -> listener.select(section));
            tab.setOnKeyListener(this::down);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, px(52));
            lp.rightMargin = px(4);
            header.addView(tab, lp);
            tabs[i] = tab;
        }
        header.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1));
        TextClock clock = new TextClock(context);
        clock.setFormat24Hour("HH:mm"); clock.setFormat12Hour("HH:mm");
        clock.setTextColor(TvTheme.TEXT); clock.setTypeface(TvTheme.font(true));
        clock.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(28));
        LinearLayout.LayoutParams time = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        time.rightMargin = px(20);
        header.addView(clock, time);
        FrameLayout search = new FrameLayout(context) {
            @Override public boolean requestFocus(int direction, Rect from) {
                return direction == FOCUS_UP ? tabs[selected].requestFocus(direction, from) : !aside(direction) && super.requestFocus(direction, from);
            }
        };
        search.setId(View.generateViewId()); search.setFocusable(true); search.setClickable(true);
        search.setContentDescription("Търсене"); search.setBackground(TvTheme.navigation(unit, false));
        search.addView(new NavigationIcon(context, 6), new LayoutParams(px(26), px(26), Gravity.CENTER));
        search.setOnClickListener(v -> { if (searchAction != null) searchAction.run(); });
        search.setOnKeyListener(this::down);
        header.addView(search, new LinearLayout.LayoutParams(px(52), px(52)));
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].setNextFocusLeftId(tabs[Math.max(0, i - 1)].getId());
            tabs[i].setNextFocusRightId(i + 1 < tabs.length ? tabs[i + 1].getId() : search.getId());
        }
        search.setNextFocusLeftId(tabs[tabs.length - 1].getId());

        setSection(5);
    }
    private boolean down(View view, int key, KeyEvent event) {
        if (key != KeyEvent.KEYCODE_DPAD_DOWN || contentAction == null) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN) contentAction.run();
        return true;
    }
    /** From the page only ↑ leads to the bar: ← and → at the end of a row do not jump up here. */
    private boolean aside(int direction) { return (direction == FOCUS_LEFT || direction == FOCUS_RIGHT) && !hasFocus(); }
    void setSearchAction(Runnable action) { searchAction = action; }
    void setContentAction(Runnable action) { contentAction = action; }
    void setSection(int section) {
        selected = 0;
        for (int i = 0; i < SECTIONS.length; i++) if (SECTIONS[i] == section) selected = i;
        for (int i = 0; i < tabs.length; i++) tabs[i].mark(i == selected);
    }
    /** How far the page below is scrolled, in pixels. */
    void setScrolled(int pixels) { shade.setAlpha(Math.min(1f, pixels / (60f * unit))); }
    void focusSelected() { tabs[selected].requestFocusFromTouch(); }
    private TextView label(String value, int size, boolean bold) {
        return TvTheme.line(getContext(), unit, value, size, TvTheme.TEXT, bold);
    }
    private int px(float value) { return Math.round(value * unit); }

    /** The open section has white text and a blue line below; the one under the remote is a blue button. */
    private final class Tab extends LinearLayout {
        final NavigationIcon icon;
        final TextView caption;
        final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean open;
        Tab(Context context, int kind, String name) {
            super(context);
            setGravity(Gravity.CENTER_VERTICAL); setPadding(px(14), 0, px(16), 0);
            setId(View.generateViewId()); setFocusable(true); setFocusableInTouchMode(true); setClickable(true); setContentDescription(name);
            setBackground(TvTheme.navigation(unit, false)); setWillNotDraw(false);
            icon = new NavigationIcon(context, kind);
            addView(icon, new LayoutParams(px(23), px(23)));
            caption = label(name, 22, true);
            LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT); lp.leftMargin = px(9);
            addView(caption, lp);
        }
        // The way up from a page leads to the open section, not to the nearest tab.
        @Override public boolean requestFocus(int direction, Rect from) {
            return direction == FOCUS_UP && !open ? tabs[selected].requestFocus(direction, from) : !aside(direction) && super.requestFocus(direction, from);
        }
        void mark(boolean value) { open = value; setSelected(value); colours(); invalidate(); }
        private void colours() {
            int color = open || isFocused() ? TvTheme.TEXT : TvTheme.MUTED;
            caption.setTextColor(color); icon.tint = color; icon.invalidate();
        }
        @Override protected void onFocusChanged(boolean focused, int direction, Rect from) { super.onFocusChanged(focused, direction, from); colours(); invalidate(); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (!open || isFocused()) return;
            line.setColor(TvTheme.BLUE);
            canvas.drawRoundRect(px(16), getHeight() - px(4), getWidth() - px(16), getHeight(), px(2), px(2), line);
        }
    }
    static final class NavigationIcon extends View {
        final int kind;int tint=TvTheme.TEXT;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        NavigationIcon(Context c,int kind){super(c);this.kind=kind;}
        @Override protected void onDraw(Canvas c){c.save();c.scale(getWidth()/24f,getHeight()/24f);p.setColor(tint);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setStrokeCap(Paint.Cap.ROUND);
            if(kind==5){android.graphics.Path path=new android.graphics.Path();path.moveTo(2,11);path.lineTo(12,2);path.lineTo(22,11);path.moveTo(5,9);path.lineTo(5,22);path.lineTo(19,22);path.lineTo(19,9);c.drawPath(path,p);}
            else if(kind==0){c.drawRoundRect(2,4,22,18,3,3,p);c.drawLine(8,22,16,22,p);c.drawLine(9,1,12,4,p);c.drawLine(15,1,12,4,p);}
            else if(kind==1){c.drawRoundRect(3,3,21,21,3,3,p);c.drawLine(3,9,21,9,p);c.drawLine(9,3,9,9,p);c.drawLine(16,3,16,9,p);android.graphics.Path path=new android.graphics.Path();path.moveTo(10,12);path.lineTo(15,15);path.lineTo(10,18);path.close();c.drawPath(path,p);}
            else if(kind==2){c.drawRoundRect(3,8,21,21,3,3,p);c.drawLine(5,8,18,2,p);c.drawCircle(9,14,3,p);c.drawLine(15,13,18,13,p);c.drawLine(15,17,18,17,p);}
            else if(kind==3){c.drawCircle(12,12,10,p);c.drawOval(7,2,17,22,p);c.drawLine(2,12,22,12,p);}
            else if(kind==6){c.drawCircle(10,10,6,p);c.drawLine(15,15,21,21,p);}
            else if(kind==7){c.drawRoundRect(3,4,21,21,3,3,p);c.drawLine(3,9,21,9,p);c.drawLine(8,2,8,6,p);c.drawLine(16,2,16,6,p);c.drawLine(7,13,13,13,p);c.drawLine(10,17,17,17,p);}
            else{for(int i=0;i<3;i++){float y=5+i*7;c.drawLine(3,y,21,y,p);c.drawCircle(i==1?9:15,y,2,p);}}
            c.restore();}
    }
}
