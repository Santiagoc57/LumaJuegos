package com.lumacontrol.juegos;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Shared bits of the dark Luma look, built in code. */
final class Ui {
    /** Over a photo or on the purple: the same in light and dark. */
    static final int WHITE = 0xFFF4F4F5, DEEP = 0xFF6D28D9;
    /** The palette in use. HOLE: where a picture will be · BOX: a card inside a panel · TINT: soft purple fill · EDGE and LINE: thin borders and hairlines · WELL: inside of outlined boxes · INK: on top of a bright fill. */
    static int BG, FG, SOFT, DIM, CARD, PANEL, LIVE, INK, HOLE, BOX, TINT, EDGE, LINE, WELL, NOTE, GOLD, PINK, BAD, GOOD, FIRE, BAND;
    static boolean light;
    /** Goes up every time the palette changes: the screens drawn before know they're old. */
    static int painted = -1;
    static final String[] THEMES = {"dark", "light", "auto"}, THEME_NAMES = {"Oscuro", "Claro", "Como el teléfono"};

    static { paint(false); }

    static boolean wantsLight(Context c) {
        String t = Store.s(c, "theme", "dark");
        return t.equals("light") || t.equals("auto") && (c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) != android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    static void paint(boolean l) {
        if (painted >= 0 && l == light) return;
        light = l;
        painted++;
        BG = l ? 0xFFF6F5F9 : 0xFF08060D;
        FG = l ? 0xFF1B1626 : 0xFFF4F4F5;
        SOFT = l ? 0xFF433B54 : 0xFFD4D4D8;
        DIM = l ? 0xFF655E75 : 0xFFA1A1AA;
        CARD = l ? 0xFFFFFFFF : 0xFF17121F;
        PANEL = l ? 0xFFFFFFFF : 0xFF211A2D;
        LIVE = l ? 0xFF6D28D9 : 0xFFB07CFF;
        INK = l ? 0xFFFFFFFF : 0xFF0B0B0C;
        HOLE = l ? 0xFFDAD6E4 : 0xFF1F1929;
        BAND = l ? 0xFFEAE7F1 : 0xFF120F18;
        BOX = l ? 0xFFF3F1F8 : 0xFF17121F;
        TINT = l ? 0xFFEDE4FF : 0xFF35215A;
        EDGE = l ? 0x261B1626 : 0x33B794F6;
        LINE = l ? 0x331B1626 : 0x40FFFFFF;
        WELL = l ? 0xFFFFFFFF : 0xFF120E19;
        NOTE = l ? 0xFFFFFFFF : 0xFF2A2139;
        GOLD = l ? 0xFFA16207 : 0xFFFACC15;
        PINK = l ? 0xFFDB2777 : 0xFFF472B6;
        BAD = l ? 0xFFB91C1C : 0xFFF87171;
        GOOD = l ? 0xFF15803D : 0xFF4ADE80;
        FIRE = l ? 0xFFC2410C : 0xFFFB923C;
    }

    /** Tells the phone too (its flash while the app opens is of the same colour). */
    static void tell(Context c) {
        if (android.os.Build.VERSION.SDK_INT < 31) return;
        String t = Store.s(c, "theme", "dark");
        c.getSystemService(android.app.UiModeManager.class).setApplicationNightMode(t.equals("light") ? android.app.UiModeManager.MODE_NIGHT_NO : t.equals("auto") ? android.app.UiModeManager.MODE_NIGHT_AUTO : android.app.UiModeManager.MODE_NIGHT_YES);
    }

    static int sheet() { return light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar; }

    static int alert() { return R.style.Alert; }

    static int plain() { return R.style.Plain; }

    static TextView over(TextView t) { t.setTextColor(WHITE); return t; }

    /** The colour of a state where it's read on the page; on covers it's Store.COLOR. */
    static int tone(int i) { return light ? new int[]{0xFF2563EB, 0xFF9333EA, 0xFFA16207, 0xFF5B5468}[i] : Store.COLOR[i]; }
    /** Chakra Petch, the squared letter of the app; loaded in App. */
    static Typeface font = Typeface.DEFAULT, strong = Typeface.DEFAULT_BOLD;
    static final ExecutorService IMGS = Executors.newFixedThreadPool(4), WORK = Executors.newFixedThreadPool(3);
    static final Handler H = new Handler(Looper.getMainLooper());

    static int dp(Context c, float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()); }

    /** Every letter of the app goes through here: 15 % smaller than what's written, never under 12 (what was already small stays). */
    static float sp(float s) { return s <= 12 ? s : Math.max(12, s * .85f); }

    static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp(sp)); t.setTextColor(color); t.setTypeface(font);
        return t;
    }

    static TextView bold(Context c, String s, float sp) {
        TextView t = text(c, s, sp, FG);
        t.setTypeface(strong);
        return t;
    }

    static TextView one(TextView t) { t.setMaxLines(1); t.setEllipsize(TextUtils.TruncateAt.END); return t; }

    static TextView mono(Context c, String s) {
        TextView t = bold(c, s.toUpperCase(Locale.ROOT), 14);
        t.setLetterSpacing(0.06f);
        return t;
    }

    static GradientDrawable round(int color, float radius) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(radius); return g; }

    static GradientDrawable outline(Context c, int radiusDp) { GradientDrawable g = round(WELL, dp(c, radiusDp)); g.setStroke(dp(c, 1), EDGE); return g; }

    static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }

    static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setGravity(Gravity.CENTER_VERTICAL); return l; }

    static LinearLayout.LayoutParams lp(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w > 0 ? dp(c, w) : w, h > 0 ? dp(c, h) : h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    static ImageView icon(Context c, int res, String desc, int color, View.OnClickListener l) {
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setColorFilter(color);
        int p = dp(c, 9);
        i.setPadding(p, p, p, p);
        i.setContentDescription(desc);
        i.setOnClickListener(l);
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 42), dp(c, 42)));
        return i;
    }

    /** Round button of a bar. */
    static ImageView round(Context c, int res, String desc, View.OnClickListener l) { ImageView i = icon(c, res, desc, FG, l); if (light) i.setBackground(outline(c, 21)); else i.setBackgroundResource(R.drawable.glass); return i; }

    /** The same over a photo: glass and white, always. */
    static ImageView glass(Context c, int res, String desc, View.OnClickListener l) { ImageView i = icon(c, res, desc, WHITE, l); i.setBackgroundResource(R.drawable.glass); return i; }

    /** Where a block begins: some air (child 0) and, below, its name and «Ver todo» (child 1). The grey is painted by Bands. */
    static Bands.Head section(Context c, String name, String all, Runnable go) {
        Bands.Head box = new Bands.Head(c);
        box.addView(new View(c), lp(c, -1, 1, 0, 20, 0, 0));
        LinearLayout r = row(c);
        r.setPadding(dp(c, 16), dp(c, 18), dp(c, 16), dp(c, 14));
        TextView t = one(bold(c, name, 18));
        t.setTextColor(LIVE);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (all != null) {
            TextView a = bold(c, all, 16);
            a.setTextColor(LIVE);
            a.setPadding(dp(c, 12), 0, 0, 0);
            r.addView(a);
            r.setOnClickListener(v -> go.run());
        }
        box.addView(r);
        return box;
    }

    static LinearLayout backBar(Activity a, String title) {
        LinearLayout bar = row(a);
        bar.addView(round(a, R.drawable.ic_back, "Volver", v -> a.finish()));
        TextView t = one(bold(a, title, 22));
        t.setPadding(dp(a, 14), 0, 0, 0);
        bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        return bar;
    }

    static TextView button(Context c, String s, boolean main, View.OnClickListener l) {
        TextView t = bold(c, s, 15);
        t.setGravity(Gravity.CENTER);
        if (main) { over(t); t.setBackgroundResource(R.drawable.grad); } else t.setBackground(outline(c, 24));
        t.setMinHeight(dp(c, 48));
        t.setPadding(dp(c, 18), 0, dp(c, 18), 0);
        t.setOnClickListener(l);
        return t;
    }

    /** Text chips in one line that scrolls. «on» returns whether each is lit; tapping calls «go» and repaints. */
    static HorizontalScrollView chips(Context c, String[] names, java.util.function.IntPredicate on, IntConsumer go) {
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = row(c);
        hs.addView(r);
        Runnable paint = () -> { for (int i = 0; i < r.getChildCount(); i++) { boolean me = on.test(i); View b = r.getChildAt(i); b.setBackground(me ? round(DEEP, dp(c, 20)) : outline(c, 20)); b.setSelected(me); ((TextView) b).setTextColor(me ? 0xFFFFFFFF : SOFT); } };
        for (int i = 0; i < names.length; i++) {
            int k = i;
            TextView t = text(c, names[i], 14, SOFT);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(c, 16), 0, dp(c, 16), 0);
            t.setOnClickListener(v -> { go.accept(k); paint.run(); });
            r.addView(t, lp(c, -2, 40, 0, 0, 7, 0));
        }
        paint.run();
        return hs;
    }

    /** The cover when it arrives; tagged so a reused view never shows another game's. */
    static void cover(ImageView iv, String id, String size, int w) {
        iv.setTag(id);
        iv.setImageBitmap(null);
        if (id.isEmpty()) return;
        Bitmap hit = Img.MEM.get(size + id + "@" + w);
        if (hit != null) { iv.setImageBitmap(hit); return; }
        Context c = iv.getContext().getApplicationContext();
        IMGS.submit(() -> { Bitmap b = Img.get(c, id, size, w); if (b != null) H.post(() -> { if (id.equals(iv.getTag())) iv.setImageBitmap(b); }); });
    }

    static ImageView pic(Context c, int radius) {
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(round(HOLE, dp(c, radius)));
        iv.setClipToOutline(true);
        return iv;
    }


    static int scoreColor(int v) { return v >= 75 ? 0xFF4ADE80 : v >= 50 ? 0xFFFACC15 : 0xFFF87171; }

    static String num(double v) { return v == Math.rint(v) ? String.valueOf((int) v) : String.format(Locale.ROOT, "%.1f", v); }

    /** A poster: critics' score on the left, the symbol of its state on the right and your score below. */
    static LinearLayout tile(Activity a, JSONObject g, int w) {
        LinearLayout col = col(a);
        col.setTag(g);
        FrameLayout fr = new FrameLayout(a);
        ImageView iv = pic(a, 8);
        fr.addView(iv, new FrameLayout.LayoutParams(w, w * 4 / 3));
        cover(iv, Store.poster(a, g), "cover_big", w);
        col.addView(fr);
        TextView t = text(a, g.optString("title"), 12, FG);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(0, dp(a, 6), 0, 0);
        col.addView(t, new LinearLayout.LayoutParams(w, -2));
        TextView y = one(text(a, g.optString("year"), 11, DIM));
        col.addView(y, new LinearLayout.LayoutParams(w, -2));
        Selection sel = Selection.of(a);
        col.setOnClickListener(v -> { if (sel != null && sel.active()) sel.toggle(g); else open(a, g); });
        col.setOnLongClickListener(v -> { v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); if (sel == null) Sheet.quick(a, g); else sel.toggle(g); return true; });
        decorate(a, fr, g);
        return col;
    }

    static void decorate(Context a, FrameLayout fr, JSONObject g) {
        for (int i = fr.getChildCount() - 1; i > 0; i--) fr.removeViewAt(i);
        JSONObject me = Store.find(a, g.optInt("id"));
        int critic = g.optInt("critic") > 0 ? g.optInt("critic") : g.optInt("users");
        if (critic > 0) fr.addView(chip(a, String.valueOf(critic), scoreColor(critic)), corner(a, Gravity.TOP | Gravity.LEFT));
        if (me != null) {
            if (me.optDouble("score", 0) > 0) fr.addView(chip(a, "★ " + num(me.optDouble("score")), 0xFFFACC15), corner(a, Gravity.BOTTOM | Gravity.RIGHT));
            for (int i = 0; i < Store.STATUS.length; i++) if (Store.STATUS[i].equals(me.optString("status"))) {
                ImageView s = new ImageView(a);
                s.setImageResource(Sheet.ICON[i]);
                s.setColorFilter(Store.COLOR[i]);
                s.setContentDescription(Store.STATE[i]);
                s.setBackground(round(0xE60B0B0C, dp(a, 13)));
                int p = dp(a, 5);
                s.setPadding(p, p, p, p);
                FrameLayout.LayoutParams lp = corner(a, Gravity.TOP | Gravity.RIGHT);
                lp.width = lp.height = dp(a, 26);
                fr.addView(s, lp);
            }
        }
        Selection sel = Selection.of(a);
        if (sel == null || !sel.has(g.optInt("id"))) return;
        FrameLayout on = new FrameLayout(a);
        GradientDrawable edge = round(0x805B21B6, dp(a, 8));
        edge.setStroke(dp(a, 3), LIVE);
        on.setBackground(edge);
        ImageView ok = new ImageView(a);
        ok.setImageResource(R.drawable.ic_check);
        ok.setColorFilter(WHITE);
        ok.setContentDescription("Seleccionado");
        ok.setBackground(round(DEEP, dp(a, 19)));
        int q = dp(a, 7);
        ok.setPadding(q, q, q, q);
        on.addView(ok, new FrameLayout.LayoutParams(dp(a, 38), dp(a, 38), Gravity.CENTER));
        ViewGroup.LayoutParams pic = fr.getChildAt(0).getLayoutParams();
        fr.addView(on, new FrameLayout.LayoutParams(pic.width, pic.height));
    }

    private static TextView chip(Context a, String s, int color) {
        TextView t = bold(a, s, 11);
        t.setTextColor(color);
        t.setBackground(round(0xCC0B0B0C, dp(a, 6)));
        t.setPadding(dp(a, 6), dp(a, 2), dp(a, 6), dp(a, 2));
        return t;
    }

    private static FrameLayout.LayoutParams corner(Context a, int g) { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, g); int m = dp(a, 5); p.setMargins(m, m, m, m); return p; }

    /** After any change: scores and states again, without reloading anything. */
    static void redecorate(View v) {
        if (v instanceof Turning) { ((Turning) v).again(); return; }
        if (!(v instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) v;
        if (g.getTag() instanceof JSONObject && g.getChildCount() > 0 && g.getChildAt(0) instanceof FrameLayout) {
            FrameLayout fr = (FrameLayout) g.getChildAt(0);
            JSONObject x = (JSONObject) g.getTag();
            String p = Store.poster(v.getContext(), x);
            if (fr.getChildAt(0) instanceof ImageView && !p.equals(fr.getChildAt(0).getTag())) cover((ImageView) fr.getChildAt(0), p, "cover_big", fr.getChildAt(0).getLayoutParams().width);
            decorate(v.getContext(), fr, x);
            return;
        }
        for (int i = 0; i < g.getChildCount(); i++) redecorate(g.getChildAt(i));
    }

    static HorizontalScrollView posters(Activity a, List<JSONObject> l) {
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = new LinearLayout(a);
        r.setPadding(dp(a, 16), 0, dp(a, 6), 0);
        for (JSONObject g : l) r.addView(tile(a, g, dp(a, 118)), lp(a, 118, -2, 0, 0, 10, 0));
        hs.addView(r);
        return hs;
    }

    /** Three posters per line. */
    static void fill(Activity a, GridLayout grid, List<JSONObject> l) {
        int gap = dp(a, 8), w = (a.getResources().getDisplayMetrics().widthPixels - dp(a, 32) - 2 * gap) / 3;
        for (JSONObject g : l) {
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = w;
            lp.setMargins(grid.getChildCount() % 3 == 0 ? 0 : gap, 0, 0, dp(a, 14));
            lp.setGravity(Gravity.TOP);
            grid.addView(tile(a, g, w), lp);
        }
    }

    static void open(Activity a, JSONObject g) { a.startActivity(new Intent(a, GameActivity.class).putExtra("game", Store.basic(g).toString())); }

    static String names(JSONArray platforms) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; platforms != null && i < platforms.length(); i++) { String n = Consoles.name(platforms.optInt(i)); if (!n.isEmpty()) sb.append(sb.length() == 0 ? "" : ", ").append(n); }
        return sb.toString();
    }

    static final String[] MONTHS = Igdb.MONTHS;

    static String date(String iso) {
        try { java.time.LocalDate d = java.time.LocalDate.parse(iso); return L.en ? MONTHS[d.getMonthValue() - 1] + " " + d.getDayOfMonth() + ", " + d.getYear() : d.getDayOfMonth() + " " + MONTHS[d.getMonthValue() - 1] + " " + d.getYear(); } catch (Exception e) { return ""; }
    }

    /** The day it comes out, or what is known of it. */
    static String release(JSONObject g) { return g.optString("when").isEmpty() ? date(g.optString("date")) : g.optString("when"); }

    /** Icons in a row; the chosen one opens to show its name. */
    static HorizontalScrollView pills(Context c, String[] names, int[] icons, int[] tint, java.util.function.IntPredicate on, IntConsumer go) {
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = row(c);
        hs.addView(r);
        Runnable paint = () -> {
            for (int i = 0; i < names.length; i++) {
                boolean me = on.test(i);
                LinearLayout b = (LinearLayout) r.getChildAt(i);
                ((ImageView) b.getChildAt(0)).setColorFilter(me ? 0xFFFFFFFF : tint[i]);
                b.getChildAt(1).setVisibility(me ? View.VISIBLE : View.GONE);
                b.setBackground(me ? round(DEEP, dp(c, 21)) : outline(c, 21));
                b.setSelected(me);
            }
        };
        for (int i = 0; i < names.length; i++) {
            int k = i;
            LinearLayout b = row(c);
            b.setPadding(dp(c, 14), 0, dp(c, 14), 0);
            ImageView ic = new ImageView(c);
            ic.setImageResource(icons[i]);
            b.addView(ic, new LinearLayout.LayoutParams(dp(c, 20), dp(c, 20)));
            TextView t = over(bold(c, names[i], 14));
            t.setPadding(dp(c, 8), 0, 0, 0);
            b.addView(t);
            b.setContentDescription(names[i]);
            b.setOnClickListener(v -> { go.accept(k); android.transition.TransitionManager.beginDelayedTransition(r, new android.transition.AutoTransition().setOrdering(0).setDuration(160)); paint.run(); });
            r.addView(b, lp(c, -2, 42, 0, 0, 7, 0));
        }
        paint.run();
        return hs;
    }

    // ---------- bottom bar ----------
    static final String[] NAV = {"Inicio", "Buscar", "Registrar", "Mis juegos", "Perfil"};

    static FrameLayout withNav(Activity a, View content, int current) {
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(BG);
        content.setPadding(content.getPaddingLeft(), content.getPaddingTop(), content.getPaddingRight(), dp(a, 96));
        ((ViewGroup) content).setClipToPadding(false);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        View fade = new View(a);
        fade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{BG & 0xFFFFFF, BG & 0xFFFFFF | 0xE6000000}));
        root.addView(fade, new FrameLayout.LayoutParams(-1, dp(a, 96), Gravity.BOTTOM));
        LinearLayout bar = new LinearLayout(a);
        bar.setBackground(round(PANEL, dp(a, 28)));
        int p = dp(a, 5);
        bar.setPadding(p, p, p, p);
        bar.setElevation(dp(a, 8));
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int[] icons = {R.drawable.ic_home, R.drawable.ic_search, R.drawable.ic_plus, R.drawable.ic_pad, R.drawable.ic_person};
        Class<?>[] to = {HomeActivity.class, SearchActivity.class, null, LibraryActivity.class, ProfileActivity.class};
        for (int i = 0; i < NAV.length; i++) {
            int k = i;
            boolean on = i == current;
            if (to[i] == null) {
                // the middle one writes down what you played, from anywhere
                ImageView add = icon(a, icons[i], "Registrar un juego", 0xFFFFFFFF, v -> { Fx.burst(v, 0xFFA78BFA, 0xFFF472B6, 0xFF67E8F9, 0xFFFDE047); v.postDelayed(() -> { if (!a.isFinishing()) Sheet.recent(a, "¿Qué jugaste?", g -> Sheet.quick(a, g)); }, 280); });
                Fx.gel(add);
                add.setBackgroundResource(R.drawable.grad_round);
                int q = dp(a, 13);
                add.setPadding(q, q, q, q);
                bar.addView(add, lp(a, 52, 52, 6, 0, 6, 0));
                continue;
            }
            LinearLayout b = col(a);
            b.setGravity(Gravity.CENTER);
            b.setPadding(0, dp(a, 7), 0, dp(a, 7));
            if (on) b.setBackground(round(TINT, dp(a, 23)));
            ImageView ic = new ImageView(a);
            ic.setImageResource(icons[i]);
            ic.setColorFilter(on ? LIVE : SOFT);
            b.addView(ic, new LinearLayout.LayoutParams(dp(a, 22), dp(a, 22)));
            TextView lab = one(text(a, NAV[i], 11, on ? LIVE : SOFT));
            lab.setGravity(Gravity.CENTER);
            b.addView(lab, new LinearLayout.LayoutParams(-1, -2));
            b.setContentDescription(NAV[i]);
            b.setOnClickListener(v -> {
                if (on) { if (content instanceof ScrollView) ((ScrollView) content).smoothScrollTo(0, 0); return; }
                a.startActivity(new Intent(a, to[k]).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
                a.overridePendingTransition(R.anim.tab_in, R.anim.tab_hold);
            });
            bar.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        lp.setMargins(dp(a, 16), 0, dp(a, 16), dp(a, 14));
        root.addView(bar, lp);
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int see = b - t < a.getResources().getDisplayMetrics().heightPixels * 0.75f ? View.GONE : View.VISIBLE;
            if (bar.getVisibility() != see) root.post(() -> { bar.setVisibility(see); fade.setVisibility(see); });
        });
        return root;
    }

    // ---------- dialogs and notices ----------
    static android.app.AlertDialog show(android.app.AlertDialog.Builder b) {
        android.app.AlertDialog d = b.show();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(round(PANEL, dp(d.getContext(), 24)), dp(d.getContext(), 16)));
        return d;
    }

    static android.app.AlertDialog.Builder dialog(Activity a, String title) {
        TextView t = bold(a, title, 20);
        t.setPadding(dp(a, 24), dp(a, 20), dp(a, 24), dp(a, 8));
        return new android.app.AlertDialog.Builder(a, alert()).setCustomTitle(t);
    }

    static EditText field(Context c, String hint, String value) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(FG);
        e.setHintTextColor(DIM);
        e.setTextSize(sp(15));
        e.setTypeface(font);
        e.setBackground(outline(c, 14));
        int p = dp(c, 14);
        e.setPadding(p, p, p, p);
        return e;
    }

    /** What was just done, for a few seconds at the bottom, with a way to undo it. */
    static void notice(Activity a, String what, String act, Runnable go) {
        if (a.isFinishing() || a.isDestroyed()) return;
        FrameLayout root = a.findViewById(android.R.id.content);
        View old = root.findViewWithTag("notice");
        if (old != null) root.removeView(old);
        LinearLayout card = row(a);
        card.setTag("notice");
        card.setClickable(true);
        GradientDrawable bg = round(NOTE, dp(a, 20));
        bg.setStroke(dp(a, 1), light ? EDGE : 0x2EFFFFFF);
        card.setBackground(bg);
        card.setElevation(dp(a, 16));
        card.setPadding(dp(a, 18), dp(a, 8), dp(a, 10), dp(a, 8));
        TextView t = text(a, what, 14, FG);
        card.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        Runnable close = () -> root.removeView(card);
        TextView b = bold(a, act == null ? "Cerrar" : act, 14);
        b.setTextColor(LIVE);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(a, 12), 0, dp(a, 12), 0);
        b.setMinHeight(dp(a, 44));
        b.setOnClickListener(v -> { close.run(); if (go != null) go.run(); });
        card.addView(b);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        lp.setMargins(dp(a, 12), 0, dp(a, 12), dp(a, a instanceof GameActivity ? 88 : 96));
        root.addView(card, lp);
        card.setTranslationY(dp(a, 60));
        card.setAlpha(0f);
        card.animate().alpha(1f).translationY(0).setDuration(200).start();
        card.announceForAccessibility(what);
        card.postDelayed(close, act == null ? 3500 : 6000);
    }

    static int color(String status) { for (int i = 0; i < Store.STATUS.length; i++) if (Store.STATUS[i].equals(status)) return tone(i); return DIM; }

    /** For an address: «the-legend-of-zelda-n64». */
    static String plain(String s) { return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", ""); }

    static String error(Exception e) {
        String m = String.valueOf(e.getMessage());
        return e instanceof java.net.UnknownHostException || e instanceof java.net.SocketTimeoutException || e instanceof java.net.ConnectException ? "Sin conexión. Revisa el internet." : m;
    }
}
