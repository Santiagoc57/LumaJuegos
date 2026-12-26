package com.lumacontrol.juegos;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.*;

/** A game: cover, scores, your state, how long it takes, trailer, images, data, saga, versions and similar ones. */
public class GameActivity extends Screen implements Sheet.Changed {
    JSONObject game;
    LinearLayout box, me, body, shop, menu, nums;
    View shade;
    ImageView fab;
    Fx.Plus plus;
    JSONObject full, steam;
    ImageView cover;
    TextView kind, on;
    FrameLayout hero;
    ImageView heart;
    int seen;
    String lasts = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { game = new JSONObject(String.valueOf(getIntent().getStringExtra("game"))); } catch (JSONException e) { finish(); return; }
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        box = Ui.col(this);
        box.setPadding(0, 0, 0, Ui.dp(this, 20));
        Bands.on(box, 1);
        sv.addView(box);
        FrameLayout root = new FrameLayout(this);
        root.addView(sv);
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42));
        bl.setMargins(Ui.dp(this, 14), Ui.dp(this, 14), 0, 0);
        root.addView(Ui.glass(this, R.drawable.ic_back, "Volver", v -> finish()), bl);
        FrameLayout.LayoutParams sl = new FrameLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42), Gravity.TOP | Gravity.RIGHT);
        sl.setMargins(0, Ui.dp(this, 14), Ui.dp(this, 64), 0);
        root.addView(Ui.glass(this, R.drawable.ic_bag, "Tienda", v -> shop()), sl);
        heart = Ui.glass(this, R.drawable.ic_heart, "", v -> fav());
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42), Gravity.TOP | Gravity.RIGHT);
        hl.setMargins(0, Ui.dp(this, 14), Ui.dp(this, 14), 0);
        root.addView(heart, hl);
        setContentView(root);

        hero = new FrameLayout(this);
        ImageView bg = new ImageView(this);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setBackgroundColor(Ui.HOLE);
        hero.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        ImageView fade = new ImageView(this);
        fade.setBackgroundResource(R.drawable.fade);
        hero.addView(fade, new FrameLayout.LayoutParams(-1, -1));
        box.addView(hero, new LinearLayout.LayoutParams(-1, tall(getResources().getDisplayMetrics().heightPixels - Ui.dp(this, 440))));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.BOTTOM);
        cover = Ui.pic(this, 10);
        FrameLayout cf = new FrameLayout(this);
        cf.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        ImageView pen = Ui.glass(this, R.drawable.ic_edit, "", null);
        pen.setClickable(false);
        pen.setBackground(Ui.round(0xE60B0B0C, Ui.dp(this, 15)));
        int q = Ui.dp(this, 7);
        pen.setPadding(q, q, q, q);
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30), Gravity.BOTTOM | Gravity.RIGHT);
        pl.setMargins(0, 0, Ui.dp(this, 5), Ui.dp(this, 5));
        cf.addView(pen, pl);
        cf.setContentDescription("Cambiar portada");
        cf.setOnClickListener(v -> covers());
        top.addView(cf, new LinearLayout.LayoutParams(Ui.dp(this, 118), Ui.dp(this, 157)));
        LinearLayout t = Ui.col(this);
        t.setPadding(Ui.dp(this, 14), 0, 0, 0);
        ImageView info = Ui.glass(this, R.drawable.ic_info, "Ficha del juego", v -> sheet());
        android.graphics.drawable.GradientDrawable ib = Ui.round(0xE6120E19, Ui.dp(this, 19));
        ib.setStroke(Ui.dp(this, 1), 0x40FFFFFF);
        info.setBackground(ib);
        int ip = Ui.dp(this, 8);
        info.setPadding(ip, ip, ip, ip);
        t.addView(info, Ui.lp(this, 38, 38, 0, 0, 0, 8));
        TextView n = Ui.bold(this, game.optString("title"), 22);
        n.setMaxLines(4);
        t.addView(n);
        String when = game.optString("date").compareTo(java.time.LocalDate.now().toString()) > 0 ? (game.optString("when").isEmpty() ? "Sale el " : "Sale: ") + Ui.release(game) : game.optString("year");
        t.addView(Ui.text(this, when, 14, when.startsWith("Sale") ? Ui.LIVE : Ui.SOFT));
        kind = Ui.text(this, "", 14, Ui.LIVE);
        t.addView(kind);
        on = Ui.text(this, "", 13, Ui.DIM);
        t.addView(on);
        about();
        top.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(top, Ui.lp(this, -1, -2, 16, -60, 16, 0));

        me = Ui.col(this);
        box.addView(me, Ui.lp(this, -1, -2, 16, 12, 16, 0));
        body = Ui.col(this);
        box.addView(body);
        plus(root);
        plus = new Fx.Plus(fab, sv);
        for (int i = 1; i < 4; i++) { android.graphics.drawable.GradientDrawable d = Ui.round(0xE6120E19, Ui.dp(this, 21)); d.setStroke(Ui.dp(this, 1), 0x40FFFFFF); root.getChildAt(i).setBackground(d); }  // readable over any text
        // fixed: nothing over the picture, solid with the name once that goes by
        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 70), 0, Ui.dp(this, 118), 0);
        TextView name = Ui.one(Ui.bold(this, game.optString("title"), 19));
        bar.addView(name, new LinearLayout.LayoutParams(-1, -2));
        root.addView(bar, 1, new FrameLayout.LayoutParams(-1, Ui.dp(this, 70)));
        Runnable paint = () -> {
            int y = sv.getScrollY(), at = top.getTop() + n.getTop() + t.getTop();
            float solid = Fx.part(y, hero.getHeight() - Ui.dp(this, 130), hero.getHeight() - Ui.dp(this, 70)), named = Fx.part(y, at + n.getHeight() - Ui.dp(this, 82), at + n.getHeight() - Ui.dp(this, 58));
            bar.setBackgroundColor(Ui.BG & 0xFFFFFF | Math.round(255 * solid) << 24);
            bar.setClickable(solid == 1);
            name.setAlpha(named);
            name.setTranslationY(Ui.dp(this, 10) * (1 - named));
        };
        name.setAlpha(0);
        box.addOnLayoutChangeListener((v, l, to, r, bt, ol, ot, or, ob) -> paint.run());  // before the first layout nothing has a place yet
        sv.getViewTreeObserver().addOnScrollChangedListener(paint::run);
        changed();
        load();
    }

    /** The picture on top: never flatter than a film frame nor taller than a poster. */
    int tall(int h) { int w = getResources().getDisplayMetrics().widthPixels; return Math.max(w * 9 / 16, Math.min(w * 5 / 4, h)); }

    /** Once the text has a place, the picture takes what's left so the first screen ends in the middle of its fifth line. */
    void fit(View text, int line) {
        text.post(() -> {
            View sv = (View) box.getParent();
            if (isDestroyed() || !text.isAttachedToWindow() || sv.getScrollY() > 0) return;
            int under = body.getTop() + text.getTop() - hero.getHeight(), h = tall(sv.getHeight() - under - Math.round(line * 4.5f));
            if (Math.abs(h - hero.getHeight()) < 3) return;
            hero.getLayoutParams().height = h;
            hero.requestLayout();
        });
    }

    void fav() {
        JSONObject o = Store.find(this, game.optInt("id"));
        boolean on = o == null || !o.optBoolean("fav");
        try { Store.save(this, game, new JSONObject().put("fav", on)); } catch (JSONException ignored) { }
        changed();
        Ui.notice(this, on ? "En tus favoritos" : "Fuera de tus favoritos", null, null);
    }

    @Override protected void onResume() { super.onResume(); if (game != null && seen != Store.changes) changed(); }

    /** Your side: the state button and what you noted. */
    @Override public void changed() {
        seen = Store.changes;
        me.removeAllViews();
        JSONObject o = Store.find(this, game.optInt("id"));
        heart.setImageResource(R.drawable.ic_heart);
        heart.setColorFilter(o != null && o.optBoolean("fav") ? 0xFFF472B6 : 0xFFF4F4F5);
        heart.setContentDescription(o != null && o.optBoolean("fav") ? "Quitar de favoritos" : "Agregar a favoritos");
        String img = Store.poster(this, game);
        if (!img.equals(cover.getTag())) Ui.cover(cover, img, "cover_big", Ui.dp(this, 118));
        if (menu.getVisibility() == View.VISIBLE) fill();
        if (nums != null) scores();
        if (o == null) return;
        LinearLayout st = Ui.row(this);
        st.setGravity(Gravity.CENTER);
        for (int i = 0; i < Store.STATUS.length; i++) if (Store.STATUS[i].equals(o.optString("status"))) fact(st, Sheet.ICON[i], Ui.tone(i), Store.STATE[i]);
        if (o.optInt("platform") > 0) fact(st, R.drawable.ic_pad, Ui.SOFT, Consoles.name(o.optInt("platform")));
        if (!o.optString("finished").isEmpty()) {
            fact(st, 0, 0, shortDate(o.optString("finished"), java.time.LocalDate.now().getYear()));
            View day = st.getChildAt(st.getChildCount() - 1);
            day.setContentDescription("Cambiar la fecha en que lo completaste");
            day.setOnClickListener(v -> finished(o));
        }
        if (st.getChildCount() > 0) me.addView(st);
    }

    /** «21 dic»; of another year, «dic 2024». */
    static String shortDate(String iso, int year) {
        String[] p = iso.split("-");
        if (p.length != 3) return "";
        String m = Igdb.MONTHS[Integer.parseInt(p[1]) - 1];
        return Integer.parseInt(p[0]) == year ? Integer.parseInt(p[2]) + " " + m : m + " " + p[0];
    }

    void finished(JSONObject o) {
        java.time.LocalDate t;
        try { t = java.time.LocalDate.parse(o.optString("finished")); } catch (Exception e) { t = java.time.LocalDate.now(); }
        android.app.DatePickerDialog p = new android.app.DatePickerDialog(this, (v, y, m, d) -> { try { Store.save(this, game, new JSONObject().put("finished", java.time.LocalDate.of(y, m + 1, d).toString())); } catch (JSONException ignored) { } changed(); }, t.getYear(), t.getMonthValue() - 1, t.getDayOfMonth());
        p.getDatePicker().setMaxDate(System.currentTimeMillis());
        p.show();
    }

    /** Symbol and word, with a line before it if it isn't the first. */
    void fact(LinearLayout to, int icon, int color, String s) {
        if (to.getChildCount() > 0) {
            View line = new View(this);
            line.setBackgroundColor(Ui.LINE);
            to.addView(line, Ui.lp(this, 1, 16, 11, 0, 11, 0));
        }
        ImageView ic = new ImageView(this);
        ic.setImageResource(icon);
        ic.setColorFilter(color);
        if (icon != 0) to.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 19), Ui.dp(this, 19)));
        TextView n = Ui.one(Ui.bold(this, s, 15));
        n.setPadding(icon == 0 ? 0 : Ui.dp(this, 7), 0, 0, 0);
        to.addView(n);
    }

    /** Genre and consoles, under the title. */
    void about() {
        kind.setText(join(game.optJSONArray("genres")));
        kind.setVisibility(kind.length() > 0 ? View.VISIBLE : View.GONE);
        on.setText(Ui.names(game.optJSONArray("platforms")));
    }

    // ---------- another cover ----------
    void covers() {
        if (full == null) { Ui.notice(this, "Espera a que cargue el juego", null, null); return; }
        Dialog d = new Dialog(this, Ui.sheet());
        LinearLayout c = Ui.col(this);
        int p = Ui.dp(this, 16);
        c.setPadding(p, p, p, Ui.dp(this, 22));
        LinearLayout h = Ui.row(this);
        h.addView(Ui.bold(this, "Cambiar portada", 20), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(Ui.icon(this, R.drawable.ic_close, "Cerrar", Ui.SOFT, v -> d.dismiss()));
        c.addView(h);
        TextView say = Ui.text(this, "Buscando portadas…", 14, Ui.SOFT);
        c.addView(say, Ui.lp(this, -1, -2, 0, 12, 0, 12));
        Sheet.bottom(this, d, c);
        JSONObject g = full;
        Ui.WORK.submit(() -> {
            try {
                LinkedHashMap<String, String> m = Igdb.covers(getApplicationContext(), g);
                Ui.H.post(() -> { if (isDestroyed() || !d.isShowing()) return; if (m.size() < 2) say.setText("IGDB no tiene otras portadas de este juego."); else { c.removeView(say); grid(c, m, d); } });
            } catch (Exception e) { Ui.H.post(() -> say.setText(Ui.error(e))); }
        });
    }

    void grid(LinearLayout c, Map<String, String> m, Dialog d) {
        String now = Store.poster(this, game), own = game.optString("poster");
        int w = (getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 32 + 20)) / 3, i = 0;
        LinearLayout line = null;
        for (Map.Entry<String, String> e : m.entrySet()) {
            if (i % 3 == 0) { line = new LinearLayout(this); c.addView(line, Ui.lp(this, -1, -2, 0, 12, 0, 0)); }
            boolean me = e.getKey().equals(now);
            LinearLayout one = Ui.col(this);
            ImageView iv = Ui.pic(this, 8);
            Ui.cover(iv, e.getKey(), "cover_big", w);
            if (me) { android.graphics.drawable.GradientDrawable edge = Ui.round(0, Ui.dp(this, 8)); edge.setStroke(Ui.dp(this, 3), Ui.LIVE); iv.setForeground(edge); }
            one.addView(iv, new LinearLayout.LayoutParams(w, w * 4 / 3));
            TextView t = Ui.one(Ui.text(this, e.getValue(), 12, me ? Ui.LIVE : Ui.SOFT));
            t.setPadding(0, Ui.dp(this, 5), 0, 0);
            one.addView(t);
            one.setContentDescription(e.getValue() + (me ? ", elegida" : ""));
            one.setOnClickListener(v -> {
                d.dismiss();
                Store.cover(this, game.optInt("id"), e.getKey().equals(own) ? "" : e.getKey());
                changed();
                Ui.notice(this, "Portada cambiada", "Deshacer", () -> { Store.cover(this, game.optInt("id"), now.equals(own) ? "" : now); changed(); });
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, -2);
            lp.rightMargin = i % 3 < 2 ? Ui.dp(this, 10) : 0;
            line.addView(one, lp);
            i++;
        }
    }

    @Override public void onBackPressed() { if (menu != null && menu.getVisibility() == View.VISIBLE) open(false); else super.onBackPressed(); }

    // ---------- the «+» ----------
    void plus(FrameLayout root) {
        shade = new View(this);
        shade.setBackgroundColor(0xCC08060D);
        shade.setVisibility(View.GONE);
        shade.setOnClickListener(v -> open(false));
        root.addView(shade, new FrameLayout.LayoutParams(-1, -1));
        menu = Ui.col(this);
        menu.setGravity(Gravity.RIGHT);
        menu.setVisibility(View.GONE);
        FrameLayout.LayoutParams ml = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.RIGHT);
        ml.setMargins(0, 0, Ui.dp(this, 20), Ui.dp(this, 88));
        root.addView(menu, ml);
        fab = Ui.icon(this, R.drawable.ic_plus, "Estado, nota y avisos", 0xFFFFFFFF, v -> open(menu.getVisibility() != View.VISIBLE));
        fab.setBackgroundResource(R.drawable.grad);
        int p = Ui.dp(this, 16);
        fab.setPadding(p, p, p, p);
        fab.setElevation(Ui.dp(this, 6));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(Ui.dp(this, 58), Ui.dp(this, 58), Gravity.BOTTOM | Gravity.RIGHT);
        fl.setMargins(0, 0, Ui.dp(this, 16), Ui.dp(this, 18));
        root.addView(fab, fl);
    }

    void open(boolean on) {
        if (on) fill();
        shade.setVisibility(on ? View.VISIBLE : View.GONE);
        menu.setVisibility(on ? View.VISIBLE : View.GONE);
        fab.setContentDescription(on ? "Cerrar" : "Estado, nota y avisos");
        plus.open(on);
        if (on) { menu.setAlpha(0f); menu.setTranslationY(Ui.dp(this, 16)); menu.animate().alpha(1f).translationY(0).setDuration(150).start(); }
    }

    void fill() {
        menu.removeAllViews();
        JSONObject o = Store.find(this, game.optInt("id"));
        for (int i : new int[]{2, 1, 0, 3}) {
            boolean on = o != null && o.optString("status").equals(Store.STATUS[i]);
            option(Sheet.SHORT[i], Sheet.ICON[i], Ui.tone(i), on, () -> { if (on) Rate.show(this, game); else Sheet.mark(this, game, Store.STATUS[i]); });
        }
        option("Calificar", R.drawable.ic_star, Ui.GOLD, false, () -> Rate.show(this, game));
        option("Anotar tiempo", R.drawable.ic_play, Ui.FG, false, () -> Sheet.time(this, game, java.time.LocalDate.now().toString()));
        boolean fav = o != null && o.optBoolean("fav");
        option("Favorito", R.drawable.ic_heart, Ui.PINK, fav, this::fav);
        option("Añadir a una lista", R.drawable.ic_list, Ui.FG, false, () -> Sheet.lists(this, game));
        boolean told = Remind.any(this, game.optInt("id"));
        option(told ? "Con aviso" : "Avisarme", R.drawable.ic_bell, told ? Ui.INK : Ui.LIVE, told, () -> Remind.ask(this, game));
    }

    void option(String name, int icon, int color, boolean on, Runnable go) {
        LinearLayout r = Ui.row(this);
        TextView t = Ui.bold(this, name, 14);
        t.setBackground(Ui.round(Ui.NOTE, Ui.dp(this, 11)));
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
        r.addView(t);
        ImageView ic = new ImageView(this);
        ic.setImageResource(icon);
        ic.setColorFilter(on ? Ui.INK : color);
        ic.setBackground(on ? Ui.round(color == Ui.INK ? Ui.LIVE : color, Ui.dp(this, 25)) : Ui.outline(this, 25));
        int p = Ui.dp(this, 13);
        ic.setPadding(p, p, p, p);
        r.addView(ic, Ui.lp(this, 50, 50, 10, 0, 0, 0));
        r.setContentDescription(name);
        r.setSelected(on);
        r.setOnClickListener(v -> { open(false); go.run(); });
        menu.addView(r, Ui.lp(this, -2, -2, 0, 0, 0, 9));
    }

    // ---------- scores ----------
    /** The slanted mark over each score. */
    static final class Slash extends View {
        final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final android.graphics.Path path = new android.graphics.Path();

        Slash(android.content.Context c) { super(c); p.setColor(Ui.LIVE); }

        @Override protected void onDraw(android.graphics.Canvas c) {
            float w = getWidth(), h = getHeight();
            path.reset();
            path.moveTo(h, 0); path.lineTo(w, 0); path.lineTo(w - h, h); path.lineTo(0, h); path.close();
            c.drawPath(path, p);
        }
    }

    LinearLayout score(String v, String name) {
        LinearLayout c = Ui.col(this);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setContentDescription(name + ": " + v);
        c.addView(new Slash(this), new LinearLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 5)));
        TextView n = Ui.bold(this, v, 32), s = Ui.text(this, name, 13, Ui.SOFT);
        n.setIncludeFontPadding(false);
        n.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 3));
        c.addView(n, new LinearLayout.LayoutParams(-2, -2));
        c.addView(s, new LinearLayout.LayoutParams(-2, -2));
        nums.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
        return c;
    }

    void scores() {
        nums.removeAllViews();
        if (game.optInt("critic") > 0) score("" + game.optInt("critic"), "IGDB").setContentDescription("Críticos de IGDB: " + game.optInt("critic") + " de 100");
        if (game.optInt("users") > 0) score("" + game.optInt("users"), "Usuarios").setContentDescription("Usuarios de IGDB: " + game.optInt("users") + " de 100");
        if (steam != null && steam.optInt("total") > 0) score(steam.optInt("percent") + "%", "Steam");
        JSONObject o = Store.find(this, game.optInt("id"));
        double my = o == null ? 0 : o.optDouble("score", 0);
        LinearLayout c = score(my > 0 ? Ui.num(my) : "+", my > 0 ? "Tu nota" : "Calificar");
        ((TextView) c.getChildAt(1)).setTextColor(Ui.GOLD);
        c.setContentDescription(my > 0 ? "Tu nota: " + Ui.num(my) + ". Toca para cambiarla" : "Calificar");
        c.setOnClickListener(v -> Rate.show(this, game));
    }

    // ---------- shops ----------
    void shop() {
        if (full == null) { Ui.notice(this, "Espera a que cargue el juego", null, null); return; }
        Dialog d = new Dialog(this, Ui.sheet());
        shop = Ui.col(this);
        shop.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 20));
        LinearLayout h = Ui.row(this);
        h.addView(Ui.bold(this, "Tienda", 20), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(Ui.icon(this, R.drawable.ic_close, "Cerrar", Ui.SOFT, v -> d.dismiss()));
        shop.addView(h, Ui.lp(this, -1, -2, 16, 0, 16, 0));
        String q = Net.enc(game.optString("title")).replace("+", "%20");
        if (Igdb.on(game, 167)) row("PlayStation Store", Igdb.has(game, 167) ? "PS5" : "PS4, se juega en PS5", Ui.tone(0), "https://store.playstation.com/es-co/search/" + q);
        if (Igdb.has(game, 130) || Igdb.has(game, 508)) row("Nintendo eShop", Igdb.has(game, 130) ? "Switch" : "Switch 2", Ui.BAD, "https://www.nintendo.com/es-co/search/?q=" + q);
        int app = Steam.app(full);
        if (app > 0) row("Steam", "PC", Ui.light ? 0xFF475569 : 0xFF94A3B8, "https://store.steampowered.com/app/" + app);
        JSONArray w = full.optJSONArray("websites");
        for (int i = 0; w != null && i < w.length(); i++) {
            String u = w.optJSONObject(i).optString("url");
            if (!u.startsWith("https://")) continue;
            if (u.contains("gog.com/")) row("GOG", "PC", Ui.tone(1), u);
            else if (u.contains("store.epicgames.com/") || u.contains("epicgames.com/store")) row("Epic Games", "PC", Ui.FG, u);
        }
        JSONObject o = Store.find(this, game.optInt("id"));
        int plat = o == null ? 0 : o.optInt("platform");
        if (plat == 0) { JSONArray ps = game.optJSONArray("platforms"); for (int i = 0; ps != null && i < ps.length(); i++) if (!Consoles.name(ps.optInt(i)).isEmpty()) { plat = ps.optInt(i); break; } }
        row("Mercado Libre", "En físico, nuevo o usado", Ui.GOLD, "https://listado.mercadolibre.com.co/" + (Ui.plain(game.optString("title") + " " + Consoles.name(plat))));
        Sheet.bottom(this, d, shop);
    }

    void row(String name, String sub, int color, String url) {
        LinearLayout r = Ui.row(this);
        r.setBackground(Ui.round(Ui.BOX, Ui.dp(this, 16)));
        int p = Ui.dp(this, 14);
        r.setPadding(p, p, p, p);
        ImageView ic = new ImageView(this);
        ic.setImageResource(R.drawable.ic_bag);
        ic.setColorFilter(color);
        r.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        LinearLayout t = Ui.col(this);
        t.setPadding(p, 0, 0, 0);
        t.addView(Ui.bold(this, name, 16));
        t.addView(Ui.text(this, sub, 13, Ui.DIM));
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        TextView go = Ui.bold(this, "Abrir", 14);
        go.setTextColor(Ui.LIVE);
        r.addView(go);
        r.setOnClickListener(v -> web(url));
        shop.addView(r, Ui.lp(this, -1, -2, 16, 10, 16, 0));
    }

    void load() {
        body.removeAllViews();
        body.addView(Ui.text(this, "Cargando…", 14, Ui.DIM), Ui.lp(this, -1, -2, 16, 20, 16, 0));
        Ui.WORK.submit(() -> {
            try {
                JSONObject g = Igdb.full(getApplicationContext(), game.optInt("id"));
                Ui.H.post(() -> { if (!isDestroyed()) paint(g); });
            } catch (Exception e) { Ui.H.post(() -> { if (isDestroyed()) return; body.removeAllViews(); body.addView(Ui.text(this, Ui.error(e), 14, Ui.SOFT), Ui.lp(this, -1, -2, 16, 20, 16, 10)); body.addView(Ui.button(this, "Reintentar", false, v -> load()), Ui.lp(this, -2, -2, 16, 0, 16, 0)); }); }
        });
    }

    void paint(JSONObject g) {
        JSONObject fresh = Igdb.card(g);
        for (String k : Store.BASIC) try { game.put(k, fresh.get(k)); } catch (JSONException ignored) { }
        full = g;
        about();
        body.removeAllViews();
        List<String> art = images(g.optJSONArray("artworks")), shots = images(g.optJSONArray("screenshots"));
        String back = !shots.isEmpty() ? shots.get(0) : art.isEmpty() ? "" : art.get(0);
        if (!back.isEmpty()) Ui.cover((ImageView) hero.getChildAt(0), back, "1080p", getResources().getDisplayMetrics().widthPixels * 7 / 4);

        // scores and how long it takes
        nums = new LinearLayout(this);
        scores();
        body.addView(nums, Ui.lp(this, -1, -2, 16, 22, 16, 0));
        View line = new View(this);
        line.setBackgroundColor(Ui.LINE);
        body.addView(line, Ui.lp(this, -1, 1, 16, 18, 16, 0));
        String long1 = "";
        JSONObject tm = g.optJSONObject("time");
        if (tm != null) {
            long main = tm.optLong("normally") > 0 ? tm.optLong("normally") : tm.optLong("hastily");
            // with few reports the average can be absurd: finishing it never takes longer than doing it all
            long whole = tm.optLong("completely");
            if (whole > 0 && main > whole * 1.2) main = tm.optLong("hastily") > 0 && tm.optLong("hastily") <= whole ? tm.optLong("hastily") : 0;
            if (main > 0) long1 = Igdb.hours(main) + " de historia";
            lasts = long1 + (whole > main ? (long1.isEmpty() ? "" : " · ") + Igdb.hours(whole) + " completo" : "");
        }

        String sum = g.optString("summary").trim().replaceAll("\\s*\\n\\s*", "\n\n");
        int app = Steam.app(g);
        if (!sum.isEmpty() || !long1.isEmpty() || app > 0) {
            head("Sobre el juego", null);
            ((LinearLayout.LayoutParams) ((Bands.Head) body.getChildAt(body.getChildCount() - 1)).getChildAt(0).getLayoutParams()).topMargin = 0;  // the line above already has its air
            TextView s = Ui.text(this, sum, 15, Ui.SOFT);
            s.setLineSpacing(0, 1.2f);
            s.setMaxLines(6);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            s.setOnClickListener(v -> s.setMaxLines(s.getMaxLines() == 6 ? 200 : 6));
            body.addView(s, Ui.lp(this, -1, -2, 16, 0, 16, 0));
            fit(s, s.getLineHeight());
            TextView by = Ui.text(this, "Traducido por Google en tu celular", 12, Ui.DIM);
            by.setVisibility(View.GONE);
            body.addView(by, Ui.lp(this, -1, -2, 16, 8, 16, 0));
            new Thread(() -> spanish(sum, app, s, by)).start();
            if (!long1.isEmpty()) {
                LinearLayout t = Ui.row(this);
                ImageView ck = new ImageView(this);
                ck.setImageResource(R.drawable.ic_clock);
                ck.setColorFilter(Ui.SOFT);
                t.addView(ck, new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
                TextView n = Ui.text(this, long1, 14, Ui.SOFT);
                n.setPadding(Ui.dp(this, 8), 0, 0, 0);
                t.addView(n);
                body.addView(t, Ui.lp(this, -1, -2, 16, 12, 16, 0));
            }
        }

        shots.addAll(art);
        if (!shots.isEmpty()) {
            head("Capturas", () -> viewer(shots, 0));
            LinearLayout r = strip();
            for (int i = 0; i < Math.min(16, shots.size()); i++) {
                int k = i;
                ImageView iv = Ui.pic(this, 12);
                iv.setContentDescription("Imagen " + (i + 1));
                Ui.cover(iv, shots.get(i), "screenshot_med", Ui.dp(this, 232));
                iv.setOnClickListener(v -> viewer(shots, k));
                r.addView(iv, Ui.lp(this, 232, 130, 0, 0, 10, 0));
            }
        }

        List<JSONObject> vs = videos(g.optJSONArray("videos"));
        {
            head("Videos", null);
            LinearLayout r = strip();
            if (vs.isEmpty() || !play(vs.get(0))) more(r);
            for (JSONObject v : vs) {
                FrameLayout f = new FrameLayout(this);
                ImageView iv = Ui.pic(this, 12);
                f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
                String yt = v.optString("video_id");
                iv.setTag(yt);
                Ui.IMGS.submit(() -> { try { byte[] raw = Net.req("GET", "https://i.ytimg.com/vi/" + Net.enc(yt) + "/mqdefault.jpg", null); android.graphics.Bitmap bm = android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length); Ui.H.post(() -> iv.setImageBitmap(bm)); } catch (Exception ignored) { } });
                ImageView pl = Ui.glass(this, R.drawable.ic_play, "Ver", null);
                pl.setClickable(false);
                f.addView(pl, new FrameLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46), Gravity.CENTER));
                f.setContentDescription("Ver video: " + v.optString("name"));
                f.setOnClickListener(x -> web("https://www.youtube.com/watch?v=" + Net.enc(yt)));
                r.addView(f, Ui.lp(this, 232, 130, 0, 0, 10, 0));
            }
            if (!vs.isEmpty() && play(vs.get(0))) more(r);
        }

        related("Saga", g.optJSONArray("saga"));
        JSONArray ver = new JSONArray();
        for (String k : new String[]{"remakes", "remasters", "expanded_games", "ports"}) { JSONArray a = g.optJSONArray(k); for (int i = 0; a != null && i < a.length(); i++) ver.put(a.optJSONObject(i)); }
        if (g.optJSONObject("parent_game") != null) ver.put(g.optJSONObject("parent_game"));
        related("Otras versiones", ver);
        JSONArray ext = new JSONArray();
        for (String k : new String[]{"expansions", "dlcs"}) { JSONArray a = g.optJSONArray(k); for (int i = 0; a != null && i < a.length(); i++) ext.put(a.optJSONObject(i)); }
        related("Expansiones", ext);
        related("Parecidos", g.optJSONArray("similar_games"));
    }

    /** IGDB writes in English. First Steam's own text in Spanish; with an AI key, the whole one translated; without either, the phone does it. */
    void spanish(String sum, int app, TextView s, TextView by) {
        boolean es = false;
        if (app > 0) try {
            JSONObject o = Steam.info(getApplicationContext(), app);
            String t = L.en && !sum.isEmpty() ? "" : o.optString("about");
            es = !t.isEmpty();
            Ui.H.post(() -> { if (isDestroyed()) return; steam = o; scores(); if (!t.isEmpty()) s.setText(t); });
        } catch (Exception ignored) { }
        if (sum.isEmpty() || L.en) return;
        try {
            String t = Ai.spanish(getApplicationContext(), game.optInt("id"), sum);
            if (!t.equals(sum)) { Ui.H.post(() -> s.setText(t)); return; }
        } catch (Exception ignored) { }
        if (es) return;
        try { String t = Translate.spanish(getApplicationContext(), game.optInt("id"), game.optString("title"), sum); Ui.H.post(() -> { s.setText(t); by.setVisibility(View.VISIBLE); }); } catch (Exception ignored) { }
    }

    /** Who made it, when, for what and how long it is. */
    void sheet() {
        if (full == null) { Ui.notice(this, "Espera a que cargue el juego", null, null); return; }
        StringBuilder dev = new StringBuilder(), pub = new StringBuilder();
        JSONArray co = full.optJSONArray("involved_companies");
        for (int i = 0; co != null && i < co.length(); i++) {
            JSONObject c = co.optJSONObject(i);
            String n = c.optJSONObject("company") == null ? "" : c.optJSONObject("company").optString("name");
            if (n.isEmpty()) continue;
            if (c.optBoolean("developer")) dev.append(dev.length() == 0 ? "" : ", ").append(n);
            if (c.optBoolean("publisher") && pub.length() < 60) pub.append(pub.length() == 0 ? "" : ", ").append(n);
        }
        Dialog d = new Dialog(this, Ui.sheet());
        LinearLayout c = Ui.col(this);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 12));
        LinearLayout h = Ui.row(this);
        h.addView(Ui.one(Ui.bold(this, game.optString("title"), 22)), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(Ui.icon(this, R.drawable.ic_close, "Cerrar", Ui.SOFT, v -> d.dismiss()));
        c.addView(h);
        datum(c, R.drawable.ic_studio, 0xFF8B5CF6, "Estudio", dev.toString());
        datum(c, R.drawable.ic_bag, 0xFFEC4899, "Editor", pub.toString());
        datum(c, R.drawable.ic_calendar, 0xFF3B82F6, "Lanzamiento", Ui.release(game));
        datum(c, R.drawable.ic_pad, 0xFF10B981, "Consolas", Ui.names(game.optJSONArray("platforms")));
        datum(c, R.drawable.ic_person, 0xFFF59E0B, "Jugadores", players(full));
        datum(c, R.drawable.ic_world, 0xFF06B6D4, "Español", spanish(full.optJSONArray("language_supports")));
        datum(c, R.drawable.ic_clock, 0xFFF97316, "Duración", lasts);
        Sheet.bottom(this, d, c);
    }

    /** Its icon in colour, what it is and, bigger, the answer; a line before it unless it's the first. */
    void datum(LinearLayout to, int icon, int color, String name, String value) {
        if (value.isEmpty()) return;
        if (to.getChildCount() > 1) {
            View line = new View(this);
            line.setBackgroundColor(Ui.LINE);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(2, Ui.dp(this, 1)));
            lp.leftMargin = Ui.dp(this, 56);
            to.addView(line, lp);
        }
        LinearLayout r = Ui.row(this), t = Ui.col(this);
        r.setPadding(0, Ui.dp(this, 11), 0, Ui.dp(this, 11));
        ImageView i = new ImageView(this);
        i.setImageResource(icon);
        i.setColorFilter(0xFFFFFFFF);
        i.setBackground(Ui.round(color, Ui.dp(this, 12)));
        int p = Ui.dp(this, 10);
        i.setPadding(p, p, p, p);
        r.addView(i, new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42)));
        t.setPadding(Ui.dp(this, 14), 0, 0, 0);
        t.addView(Ui.text(this, name, 13, Ui.DIM));
        t.addView(Ui.text(this, value, 17, Ui.FG));
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        to.addView(r);
    }

    static String join(JSONArray a) { StringBuilder sb = new StringBuilder(); for (int i = 0; a != null && i < a.length(); i++) sb.append(i == 0 ? "" : ", ").append(a.optString(i)); return sb.toString(); }

    /** «Voces y textos», «Solo textos»… for Latin American or European Spanish. */
    static String spanish(JSONArray a) {
        if (a == null || a.length() == 0) return "";
        boolean voice = false, text = false;
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i), l = x.optJSONObject("language"), t = x.optJSONObject("language_support_type");
            if (l == null || t == null || !l.optString("locale").toLowerCase(Locale.ROOT).startsWith("es")) continue;
            if (t.optString("name").equalsIgnoreCase("Audio")) voice = true; else text = true;
        }
        return voice && text ? "Voces y textos" : voice ? "Voces" : text ? "Solo textos" : "No figura";
    }

    static String players(JSONObject g) {
        int sofa = 0, coop = 0, net = 0;
        boolean offCoop = false;
        JSONArray a = g.optJSONArray("multiplayer_modes"), modes = g.optJSONArray("game_modes");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            sofa = Math.max(sofa, x.optInt("offlinemax")); coop = Math.max(coop, x.optInt("offlinecoopmax")); net = Math.max(net, x.optInt("onlinemax"));
            offCoop |= x.optBoolean("offlinecoop");
        }
        List<String> out = new ArrayList<>();
        for (int i = 0; modes != null && i < modes.length(); i++) if (modes.optJSONObject(i).optString("name").equals("Single player")) out.add("Uno solo");
        if (offCoop || coop > 1) out.add("Cooperativo en el sofá" + (coop > 1 ? " (" + coop + ")" : ""));
        else if (sofa > 1) out.add("En el sofá (" + sofa + ")");
        if (net > 1) out.add("En línea (" + net + ")");
        else for (int i = 0; modes != null && i < modes.length(); i++) if (sofa < 2 && !offCoop && modes.optJSONObject(i).optString("name").equals("Multiplayer")) out.add("Multijugador");
        return String.join(", ", out);
    }

    static boolean play(JSONObject v) { return v.optString("name").toLowerCase(Locale.ROOT).contains("gameplay"); }

    /** Those where it's played go first; ten at most. */
    static List<JSONObject> videos(JSONArray a) {
        List<JSONObject> l = new ArrayList<>(), rest = new ArrayList<>();
        for (int i = 0; a != null && i < a.length(); i++) if (a.optJSONObject(i) != null) (play(a.optJSONObject(i)) ? l : rest).add(a.optJSONObject(i));
        l.addAll(rest);
        return l.size() > 10 ? new ArrayList<>(l.subList(0, 10)) : l;
    }

    /** Looks for the game being played on YouTube. */
    void more(LinearLayout r) {
        LinearLayout c = Ui.col(this);
        c.setGravity(Gravity.CENTER);
        c.setBackground(Ui.outline(this, 12));
        ImageView i = new ImageView(this);
        i.setImageResource(R.drawable.ic_pad);
        i.setColorFilter(Ui.LIVE);
        c.addView(i, new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        TextView t = Ui.bold(this, "Ver gameplay", 16), y = Ui.text(this, "Buscar en YouTube", 13, Ui.DIM);
        c.addView(t, Ui.lp(this, -2, -2, 0, 6, 0, 0));
        c.addView(y);
        c.setOnClickListener(v -> web("https://www.youtube.com/results?search_query=" + Net.enc(game.optString("title") + " gameplay " + (L.en ? "" : "español"))));
        r.addView(c, Ui.lp(this, 180, 130, 0, 0, 10, 0));
    }

    void related(String name, JSONArray a) {
        List<JSONObject> l = Igdb.parse(a);
        Set<Integer> had = new HashSet<>();
        l.removeIf(x -> x.optInt("id") == game.optInt("id") || !had.add(x.optInt("id")));
        if (l.isEmpty()) return;
        head(name, null);
        body.addView(Ui.posters(this, l));
    }

    void head(String s, Runnable all) { body.addView(Ui.section(this, s, all == null ? null : "Ver todas", all)); }

    LinearLayout strip() {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = new LinearLayout(this);
        r.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 6), 0);
        hs.addView(r);
        body.addView(hs);
        return r;
    }

    static List<String> images(JSONArray a) { List<String> l = new ArrayList<>(); for (int i = 0; a != null && i < a.length(); i++) if (a.optJSONObject(i) != null) l.add(a.optJSONObject(i).optString("image_id")); return l; }

    void web(String url) { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) { Ui.notice(this, "No hay una app para abrir el enlace", null, null); } }

    /** Full screen, one tap for the next one. */
    void viewer(List<String> l, int from) {
        Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setContentDescription("Toca para ver la siguiente");
        int[] k = {from};
        int w = getResources().getDisplayMetrics().widthPixels;
        Ui.cover(iv, l.get(from), "screenshot_big", w);
        iv.setOnClickListener(v -> { k[0] = (k[0] + 1) % l.size(); Ui.cover(iv, l.get(k[0]), "screenshot_big", w); });
        FrameLayout f = new FrameLayout(this);
        f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams x = new FrameLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42), Gravity.TOP | Gravity.RIGHT);
        x.setMargins(0, Ui.dp(this, 14), Ui.dp(this, 14), 0);
        f.addView(Ui.glass(this, R.drawable.ic_close, "Cerrar", v -> d.dismiss()), x);
        d.setContentView(f);
        d.show();
    }
}
