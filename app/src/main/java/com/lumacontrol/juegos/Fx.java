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

    // ---------- springs, and the «+» that hangs from one ----------
    static final class Spring implements android.view.Choreographer.FrameCallback {
        /** Stiffness and brake: with these it swings about twice. */
        static final float K = 420, C = 17;
        float pos, vel, goal; private final float still; private final Runnable draw; private boolean on; private long last;
        Spring(float at, float still, Runnable draw) { pos = goal = at; this.still = still; this.draw = draw; }
        void to(float g) { goal = g; go(); }
        /** Pushed out of place, but never further than «max». */
        void push(float d, float max) { pos = Math.max(goal - max, Math.min(goal + max, pos + d)); go(); }
        private void go() { if (!moves()) { pos = goal; vel = 0; draw.run(); return; } if (on) return; on = true; last = 0; android.view.Choreographer.getInstance().postFrameCallback(this); }
        /** True once it has stopped. */
        boolean step(float sec) { for (int i = 0; i < 4; i++) { float t = sec / 4; vel += ((goal - pos) * K - vel * C) * t; pos += vel * t; } if (Math.abs(goal - pos) > still || Math.abs(vel) > still * 20) return false; pos = goal; vel = 0; return true; }
        @Override public void doFrame(long now) {
            boolean end = step(last == 0 ? .016f : Math.min(.032f, (now - last) / 1e9f)); last = now; draw.run();
            if (end) on = false; else android.view.Choreographer.getInstance().postFrameCallback(this);
        }
    }
    static final class Plus {
        private final View f; private final float far; private final Spring size, lag, turn; private final android.widget.ScrollView sv; private int y; private boolean open, gone;
        Plus(View f, android.widget.ScrollView sv) {
            this.f = f; this.sv = sv; far = 12 * dp(f); size = new Spring(moves() ? 0 : 1, .002f, this::draw); lag = new Spring(0, .3f, this::draw); turn = new Spring(0, .2f, this::draw);
            draw(); f.postDelayed(() -> size.to(gone ? 0 : 1), 260);
            f.setOnTouchListener((v, e) -> { int a = e.getActionMasked(); if (gone) return true; if (a == MotionEvent.ACTION_DOWN) size.to(.82f); else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) size.to(1); return false; });
            sv.getViewTreeObserver().addOnScrollChangedListener(() -> { int d = sv.getScrollY() - y; y += d; if (d != 0 && !open) lag.push(-d * .2f, far); end(); });
        }
        /** At the very bottom it leaves, so the page needs no hole for it; it comes back as soon as you go up. Where nothing scrolls, it stays. */
        private void end() {
            boolean g = !open && sv.getScrollY() > 0 && sv.getChildAt(0) != null && sv.getScrollY() + sv.getHeight() >= sv.getChildAt(0).getHeight() + sv.getPaddingTop() + sv.getPaddingBottom() - 4 * dp(f);
            if (g != gone) { gone = g; f.setClickable(!g); size.to(g ? 0 : 1); }
        }
        void open(boolean o) { open = o; turn.to(o ? 45 : 0); }
        private void draw() { float k = Math.abs(lag.pos) / far; f.setTranslationY(lag.pos); float z = Math.max(0, size.pos); f.setScaleX(z * (1 - .08f * k)); f.setScaleY(z * (1 + .08f * k)); f.setRotation(turn.pos); }
    }

    /** How far along «v» is between two points, from 0 to 1. */
    static float part(float v, float a, float b) { return Math.max(0, Math.min(1, (v - a) / (b - a))); }
}
