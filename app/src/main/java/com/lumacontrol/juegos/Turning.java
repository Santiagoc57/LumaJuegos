package com.lumacontrol.juegos;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.util.List;

/** Wide cards side by side. Every few seconds the next one comes; under your finger, or with Android's animations off, they stay. */
final class Turning extends HorizontalScrollView {
    static final int EVERY = 5000, AFTER = 8000;
    private final int step;
    private final LinearLayout row;
    private ObjectAnimator going;
    private final Runnable next = this::next;

    Turning(Activity a, List<JSONObject> l) {
        super(a);
        setHorizontalScrollBarEnabled(false);
        int w = a.getResources().getDisplayMetrics().widthPixels * 82 / 100, gap = Ui.dp(a, 10);
        step = w + gap;
        row = new LinearLayout(a);
        row.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16) - gap, 0);
        addView(row);
        for (JSONObject g : l) row.addView(card(a, g, w, w * 9 / 16), Ui.lp(a, -2, -2, 0, 0, 10, 0));
    }

    private static View card(Activity a, JSONObject g, int w, int h) {
        FrameLayout c = new FrameLayout(a), marks = new FrameLayout(a);
        // first the marks (Ui.redecorate looks for them there), drawn over a clear picture; the image goes under them
        ImageView clear = new ImageView(a), iv = Ui.pic(a, 14), fade = new ImageView(a);
        marks.addView(clear, new FrameLayout.LayoutParams(w, h));
        fade.setBackgroundResource(R.drawable.shade);
        c.addView(iv, new FrameLayout.LayoutParams(w, h));
        c.addView(fade, new FrameLayout.LayoutParams(w, h));
        LinearLayout t = Ui.col(a);
        t.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 46), Ui.dp(a, 12));
        t.addView(Ui.over(Ui.one(Ui.bold(a, g.optString("title"), 20))));
        String kind = g.optJSONArray("genres") == null ? "" : g.optJSONArray("genres").optString(0), y = g.optString("year");
        t.addView(Ui.one(Ui.text(a, y + (y.isEmpty() || kind.isEmpty() ? "" : "  ·  ") + kind, 14, 0xE6FFFFFF)));
        c.addView(t, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        c.addView(marks, new FrameLayout.LayoutParams(w, h));
        Ui.decorate(a, marks, g);
        c.setTag(R.id.marks, g);
        String img = g.optString("wide");
        Ui.cover(iv, img.isEmpty() ? g.optString("poster") : img, img.isEmpty() ? "cover_big" : "screenshot_big", w);
        c.setContentDescription(g.optString("title"));
        c.setOnClickListener(v -> Ui.open(a, g));
        c.setOnLongClickListener(v -> { Sheet.quick(a, g); return true; });
        return c;
    }

    /** Your marks may have changed. */
    void again() { for (int i = 0; i < row.getChildCount(); i++) { FrameLayout c = (FrameLayout) row.getChildAt(i); Ui.decorate(getContext(), (FrameLayout) c.getChildAt(3), (JSONObject) c.getTag(R.id.marks)); } }

    private void wait(int ms) { removeCallbacks(next); if (Fx.moves()) postDelayed(next, ms); }

    private void next() {
        int end = row.getWidth() - getWidth(), x = (getScrollX() + step / 2) / step * step + step;
        if (end <= 0) return;
        if (isShown() && hasWindowFocus()) {
            going = ObjectAnimator.ofInt(this, "scrollX", getScrollX() >= end - 2 ? 0 : Math.min(x, end)).setDuration(650);
            going.start();
        }
        wait(EVERY);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (going != null) going.cancel();
        wait(AFTER);
        return super.dispatchTouchEvent(e);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); wait(EVERY); }

    @Override protected void onDetachedFromWindow() { removeCallbacks(next); super.onDetachedFromWindow(); }
}
