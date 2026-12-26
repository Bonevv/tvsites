package com.example.tvsites;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** One picture with round corners. Until it is there, only its place is drawn. */
@android.annotation.SuppressLint("ViewConstructor")
final class TvArtwork extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF edges = new RectF();
    private final float radius;
    private String source = "";

    TvArtwork(Context context, float radius) { super(context); this.radius = radius; }
    void show(String url) { if (!source.equals(url)) { source = url; invalidate(); } }
    @Override protected void onDraw(Canvas canvas) {
        edges.set(0, 0, getWidth(), getHeight());
        MovieArtwork.Picture picture = MovieArtwork.get(getContext()).get(source, getWidth(), this);
        if (picture != null) { picture.draw(canvas, paint, edges, radius); return; }
        paint.setColor(TvTheme.SURFACE_ALT); canvas.drawRoundRect(edges, radius, radius, paint);
    }
}
