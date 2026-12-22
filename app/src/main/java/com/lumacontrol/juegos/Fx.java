package com.lumacontrol.juegos;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

/** Small effects drawn by hand (no libraries). With Android's animations switched off everything stays still. */
final class Fx {
    private Fx() { }
    static boolean moves() { return ValueAnimator.areAnimatorsEnabled(); }
    private static float dp(View v) { return v.getResources().getDisplayMetrics().density; }
    private static int alpha(int color, float a) { return color & 0xFFFFFF | Math.round(Math.max(0, Math.min(1, a)) * 255) << 24; }

    // ---------- jelly under the finger ----------
    static void gel(View v) { v.setOnTouchListener((x, e) -> { gel(x, e); return false; }); }
    static void gel(View v, MotionEvent e) {
        if (!moves()) return;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) { v.animate().cancel(); v.animate().scaleX(1.1f).scaleY(.86f).setDuration(90).start(); }
        else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) wobble(v);
    }
    static void wobble(View v) {
        v.animate().cancel(); float sx = v.getScaleX() - 1, sy = v.getScaleY() - 1;
        ValueAnimator k = ValueAnimator.ofFloat(0, 1).setDuration(620); k.setInterpolator(null);
        k.addUpdateListener(q -> { float t = q.getAnimatedFraction(), s = (float) (Math.exp(-5 * t) * Math.cos(t * 19)) * (1 - t); v.setScaleX(1 + sx * s); v.setScaleY(1 + sy * s); });
        k.start();
    }

    // ---------- pixels that jump out of a button ----------
    static void burst(View from, int... colors) { over(from, 750, (c, p, t, x, y, d) -> {
        java.util.Random r = new java.util.Random(5);
        for (int i = 0; i < 46; i++) {
            double an = r.nextDouble() * Math.PI * 2; float v = (50 + 130 * r.nextFloat()) * d, s = (3 + 6 * r.nextFloat()) * d * (1 - t * .7f), go = 1 - (1 - t) * (1 - t);
            p.setColor(alpha(colors[i % colors.length], 1.4f * (1 - t))); float px = x + (float) Math.cos(an) * v * go, py = y + ((float) Math.sin(an) * v - 95 * d) * go + 170 * d * t * t;
            c.drawRect(px - s / 2, py - s / 2, px + s / 2, py + s / 2, p);
        }
    }); }
    private interface Art { void draw(Canvas c, Paint p, float t, float x, float y, float d); }
    private static void over(View from, int ms, Art art) {
        Context k = from.getContext(); if (!moves() || !(k instanceof Activity)) return;
        ViewGroup root = (ViewGroup) ((Activity) k).getWindow().getDecorView(); int[] a = new int[2], b = new int[2]; from.getLocationInWindow(a); root.getLocationInWindow(b);
        float x = a[0] - b[0] + from.getWidth() / 2f, y = a[1] - b[1] + from.getHeight() / 2f, d = dp(from); float[] t = {0};
        View v = new View(k) { final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); @Override protected void onDraw(Canvas c) { art.draw(c, p, t[0], x, y, d); } };
        root.addView(v, new ViewGroup.LayoutParams(-1, -1));
        ValueAnimator n = ValueAnimator.ofFloat(0, 1).setDuration(ms); n.setInterpolator(null); n.addUpdateListener(q -> { t[0] = q.getAnimatedFraction(); v.invalidate(); });
        n.addListener(new android.animation.AnimatorListenerAdapter() { @Override public void onAnimationEnd(android.animation.Animator q) { root.post(() -> root.removeView(v)); } }); n.start();
    }
}
