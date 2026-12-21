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
    LinearLayout box, me, body, talk, shop, menu;
    View shade;
    ImageView fab;
    JSONObject steam;
    int tab;
    FrameLayout hero;
    ImageView heart;
    int seen;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { game = new JSONObject(String.valueOf(getIntent().getStringExtra("game"))); } catch (JSONException e) { finish(); return; }
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        box = Ui.col(this);
        box.setPadding(0, 0, 0, Ui.dp(this, 96));
        sv.addView(box);
        FrameLayout root = new FrameLayout(this);
        root.addView(sv);
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42));
        bl.setMargins(Ui.dp(this, 14), Ui.dp(this, 14), 0, 0);
        root.addView(Ui.glass(this, R.drawable.ic_back, "Volver", v -> finish()), bl);
        heart = Ui.glass(this, R.drawable.ic_heart, "", v -> {
            JSONObject o = Store.find(this, game.optInt("id"));
            boolean on = o == null || !o.optBoolean("fav");
            try { Store.save(this, game, new JSONObject().put("fav", on)); } catch (JSONException ignored) { }
            changed();
            Ui.notice(this, on ? "En tus favoritos" : "Fuera de tus favoritos", null, null);
        });
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42), Gravity.TOP | Gravity.RIGHT);
        hl.setMargins(0, Ui.dp(this, 14), Ui.dp(this, 14), 0);
        root.addView(heart, hl);
        setContentView(root);

        hero = new FrameLayout(this);
        ImageView bg = new ImageView(this);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setBackgroundColor(Ui.CARD);
        hero.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        ImageView fade = new ImageView(this);
        fade.setImageResource(R.drawable.fade);
        fade.setScaleType(ImageView.ScaleType.FIT_XY);
        hero.addView(fade, new FrameLayout.LayoutParams(-1, -1));
        box.addView(hero, new LinearLayout.LayoutParams(-1, getResources().getDisplayMetrics().widthPixels * 9 / 16));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.BOTTOM);
        ImageView cover = Ui.pic(this, 10);
        top.addView(cover, new LinearLayout.LayoutParams(Ui.dp(this, 118), Ui.dp(this, 157)));
        Ui.cover(cover, game.optString("poster"), "cover_big", Ui.dp(this, 118));
        LinearLayout t = Ui.col(this);
        t.setPadding(Ui.dp(this, 14), 0, 0, 0);
        TextView n = Ui.bold(this, game.optString("title"), 22);
        n.setMaxLines(4);
        t.addView(n);
        String when = game.optString("date").compareTo(java.time.LocalDate.now().toString()) > 0 ? (game.optString("when").isEmpty() ? "Sale el " : "Sale: ") + Ui.release(game) : game.optString("year");
        t.addView(Ui.text(this, when, 14, when.startsWith("Sale") ? Ui.LIVE : Ui.SOFT));
        t.addView(Ui.text(this, Ui.names(game.optJSONArray("platforms")), 13, Ui.DIM));
        top.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(top, Ui.lp(this, -1, -2, 16, -60, 16, 0));

        me = Ui.col(this);
        box.addView(me, Ui.lp(this, -1, -2, 16, 12, 16, 0));
        body = Ui.col(this);
        talk = Ui.col(this);
        shop = Ui.col(this);
        LinearLayout[] pages = {body, talk, shop};
        box.addView(Ui.pills(this, new String[]{"Info", "Reseñas", "Tienda"}, new int[]{R.drawable.ic_info, R.drawable.ic_message, R.drawable.ic_bag}, new int[]{Ui.SOFT, Ui.SOFT, Ui.SOFT}, i -> i == tab, i -> {
            tab = i;
            for (int k = 0; k < 3; k++) pages[k].setVisibility(k == i ? View.VISIBLE : View.GONE);
        }), Ui.lp(this, -1, -2, 16, 16, 16, 0));
        for (LinearLayout p : pages) { box.addView(p); p.setVisibility(p == body ? View.VISIBLE : View.GONE); }
        plus(root);
        for (int i = 1; i < 3; i++) { android.graphics.drawable.GradientDrawable d = Ui.round(0xE6120E19, Ui.dp(this, 21)); d.setStroke(Ui.dp(this, 1), 0x40FFFFFF); root.getChildAt(i).setBackground(d); }  // readable over any text
        changed();
        load();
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
        review();
        if (menu.getVisibility() == View.VISIBLE) fill();
        if (o == null) return;
        List<String> x = new ArrayList<>();
        for (int i = 0; i < Store.STATUS.length; i++) if (Store.STATUS[i].equals(o.optString("status"))) {
            LinearLayout st = Ui.row(this);
            ImageView ic = new ImageView(this);
            ic.setImageResource(Sheet.ICON[i]);
            ic.setColorFilter(Store.COLOR[i]);
            st.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
            TextView n = Ui.bold(this, Store.STATUS[i] + (o.optDouble("score", 0) > 0 ? "  ·  ★ " + Ui.num(o.optDouble("score")) : ""), 15);
            n.setTextColor(Store.COLOR[i]);
            n.setPadding(Ui.dp(this, 8), 0, 0, 0);
            st.addView(n);
            me.addView(st);
        }
        if (o.optInt("platform") > 0) x.add(Consoles.name(o.optInt("platform")));
        if (!o.optString("copy").isEmpty()) x.add(o.optString("copy"));
        if (o.optDouble("hours", 0) > 0) x.add(Ui.num(o.optDouble("hours")) + " h jugadas");
        if (!o.optString("finished").isEmpty()) x.add("Completado el " + Ui.date(o.optString("finished")));
        else if (!o.optString("started").isEmpty()) x.add("Desde el " + Ui.date(o.optString("started")));
        if (!o.optString("lent").isEmpty()) x.add("Prestado a " + o.optString("lent"));
        if (!x.isEmpty()) me.addView(Ui.text(this, String.join("  ·  ", x), 13, Ui.SOFT), Ui.lp(this, -1, -2, 0, 4, 0, 0));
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
        fab.animate().rotation(on ? 45 : 0).setDuration(150).start();
        if (on) { menu.setAlpha(0f); menu.setTranslationY(Ui.dp(this, 16)); menu.animate().alpha(1f).translationY(0).setDuration(150).start(); }
    }

    void fill() {
        menu.removeAllViews();
        JSONObject o = Store.find(this, game.optInt("id"));
        for (int i : new int[]{2, 1, 0, 3}) {
            boolean on = o != null && o.optString("status").equals(Store.STATUS[i]);
            option(Sheet.SHORT[i], Sheet.ICON[i], Store.COLOR[i], on, () -> { if (on) Sheet.edit(this, game); else Sheet.mark(this, game, Store.STATUS[i]); });
        }
        option("Nota y detalles", R.drawable.ic_star, Ui.FG, false, () -> Sheet.edit(this, game));
        option("Anotar tiempo", R.drawable.ic_play, Ui.FG, false, () -> Sheet.time(this, game, java.time.LocalDate.now().toString()));
        boolean told = Remind.any(this, game.optInt("id"));
        option(told ? "Con aviso" : "Avisarme", R.drawable.ic_bell, told ? 0xFF0B0B0C : Ui.LIVE, told, () -> Remind.ask(this, game));
    }

    void option(String name, int icon, int color, boolean on, Runnable go) {
        LinearLayout r = Ui.row(this);
        TextView t = Ui.bold(this, name, 14);
        t.setBackground(Ui.round(0xFF2A2139, Ui.dp(this, 11)));
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
        r.addView(t);
        ImageView ic = new ImageView(this);
        ic.setImageResource(icon);
        ic.setColorFilter(on ? 0xFF0B0B0C : color);
        ic.setBackground(on ? Ui.round(color == 0xFF0B0B0C ? Ui.LIVE : color, Ui.dp(this, 25)) : Ui.outline(this, 25));
        int p = Ui.dp(this, 13);
        ic.setPadding(p, p, p, p);
        r.addView(ic, Ui.lp(this, 50, 50, 10, 0, 0, 0));
        r.setContentDescription(name);
        r.setSelected(on);
        r.setOnClickListener(v -> { open(false); go.run(); });
        menu.addView(r, Ui.lp(this, -2, -2, 0, 0, 0, 9));
    }

    // ---------- scores ----------
    /** A ring that fills up to the score. */
    static final class Ring extends View {
        final int v;
        final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        Ring(android.content.Context c, int v) { super(c); this.v = v; }

        @Override protected void onDraw(android.graphics.Canvas c) {
            float w = Ui.dp(getContext(), 4), s = getWidth();
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(w);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            p.setColor(0xFF2A2139);
            c.drawArc(w, w, s - w, s - w, 0, 360, false, p);
            p.setColor(Ui.LIVE);
            c.drawArc(w, w, s - w, s - w, -90, 3.6f * v, false, p);
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setTypeface(Ui.strong);
            p.setTextSize(s * 0.3f);
            p.setColor(Ui.FG);
            p.setTextAlign(android.graphics.Paint.Align.CENTER);
            c.drawText(String.valueOf(v), s / 2, s / 2 + s * 0.105f, p);
        }
    }

    void ring(LinearLayout to, int v, String name, String sub) {
        LinearLayout c = Ui.col(this);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setContentDescription(name + ": " + v + " de 100, " + sub);
        c.addView(new Ring(this, v), new LinearLayout.LayoutParams(Ui.dp(this, 62), Ui.dp(this, 62)));
        TextView n = Ui.bold(this, name, 12), s = Ui.text(this, sub, 11, Ui.DIM);
        n.setGravity(Gravity.CENTER);
        n.setPadding(0, Ui.dp(this, 6), 0, 0);
        s.setGravity(Gravity.CENTER);
        c.addView(n);
        c.addView(s);
        to.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
    }

    static String few(int n) { return n >= 1000 ? Math.round(n / 1000f) + " mil" : String.valueOf(n); }

    JSONObject full;

    void rings(LinearLayout to) {
        to.removeAllViews();
        if (full == null) return;
        if (game.optInt("critic") > 0) ring(to, game.optInt("critic"), "Críticos IGDB", few(full.optInt("aggregated_rating_count")) + " medios");
        if (game.optInt("users") > 0) ring(to, game.optInt("users"), "Usuarios IGDB", few(full.optInt("rating_count")) + " notas");
        if (steam != null && steam.optInt("total") > 0) ring(to, steam.optInt("percent"), "Steam", few(steam.optInt("total")) + " reseñas");
    }

    // ---------- reviews ----------
    LinearLayout yours, nums, nums2;

    void review() {
        if (yours == null) { yours = Ui.col(this); }
        yours.removeAllViews();
        JSONObject o = Store.find(this, game.optInt("id"));
        String t = o == null ? "" : o.optString("review");
        LinearLayout h = Ui.row(this);
        h.addView(Ui.bold(this, "Tu reseña", 15), new LinearLayout.LayoutParams(0, -2, 1));
        if (o != null && o.optDouble("score", 0) > 0) { TextView s = Ui.bold(this, "★ " + Ui.num(o.optDouble("score")), 15); s.setTextColor(0xFFFACC15); h.addView(s); }
        yours.addView(h);
        yours.addView(Ui.text(this, t.isEmpty() ? "Toca para poner nota y escribir qué te pareció" : t, 14, t.isEmpty() ? Ui.DIM : Ui.FG), Ui.lp(this, -1, -2, 0, 4, 0, 0));
        android.graphics.drawable.GradientDrawable bg = Ui.round(Ui.CARD, Ui.dp(this, 16));
        bg.setStroke(Ui.dp(this, 1), Ui.DEEP);
        yours.setBackground(bg);
        int p = Ui.dp(this, 14);
        yours.setPadding(p, p, p, p);
        yours.setOnClickListener(v -> Sheet.edit(this, game));
    }

    void talk(String problem) {
        talk.removeAllViews();
        nums2 = new LinearLayout(this);
        talk.addView(nums2, Ui.lp(this, -1, -2, 16, 18, 16, 0));
        rings(nums2);
        if (yours.getParent() != null) ((android.view.ViewGroup) yours.getParent()).removeView(yours);
        talk.addView(yours, Ui.lp(this, -1, -2, 16, 18, 16, 0));
        JSONArray l = steam == null ? null : steam.optJSONArray("reviews");
        if (l == null || l.length() == 0) {
            talk.addView(Ui.text(this, problem != null ? problem : Steam.app(full) == 0 ? "Este juego no está en Steam, que es de donde salen las reseñas de otros jugadores." : "Nadie ha escrito una reseña larga en Steam.", 14, Ui.SOFT), Ui.lp(this, -1, -2, 16, 18, 16, 0));
            return;
        }
        if (!l.optJSONObject(0).optBoolean("es")) talk.addView(Ui.text(this, "No hay reseñas en español; estas están en inglés.", 13, Ui.DIM), Ui.lp(this, -1, -2, 16, 16, 16, 0));
        for (int i = 0; i < l.length(); i++) {
            JSONObject x = l.optJSONObject(i);
            boolean up = x.optBoolean("up");
            LinearLayout c = Ui.col(this);
            c.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 16)));
            int p = Ui.dp(this, 14);
            c.setPadding(p, p, p, p);
            LinearLayout h = Ui.row(this);
            ImageView th = new ImageView(this);
            th.setImageResource(R.drawable.ic_thumb);
            th.setColorFilter(up ? 0xFF4ADE80 : 0xFFF87171);
            th.setRotation(up ? 0 : 180);
            h.addView(th, new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
            TextView n = Ui.bold(this, up ? "Lo recomienda" : "No lo recomienda", 14);
            n.setPadding(Ui.dp(this, 9), 0, 0, 0);
            h.addView(n, new LinearLayout.LayoutParams(0, -2, 1));
            h.addView(Ui.text(this, "Steam · " + x.optInt("hours") + " h", 12, Ui.DIM));
            c.addView(h);
            TextView t = Ui.text(this, x.optString("text"), 14, Ui.SOFT);
            t.setMaxLines(6);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            c.addView(t, Ui.lp(this, -1, -2, 0, 8, 0, 0));
            c.setOnClickListener(v -> t.setMaxLines(t.getMaxLines() == 6 ? 400 : 6));
            talk.addView(c, Ui.lp(this, -1, -2, 16, 10, 16, 0));
        }
        talk.addView(Ui.button(this, "Ver todas en Steam", false, v -> web("https://steamcommunity.com/app/" + Steam.app(full) + "/reviews/")), Ui.lp(this, -1, -2, 16, 14, 16, 0));
    }

    // ---------- shops ----------
    void shop() {
        shop.removeAllViews();
        shop.addView(new View(this), new LinearLayout.LayoutParams(1, Ui.dp(this, 8)));
        String q = Net.enc(game.optString("title")).replace("+", "%20");
        if (Igdb.on(game, 167)) row("PlayStation Store", Igdb.has(game, 167) ? "PS5" : "PS4, se juega en PS5", 0xFF60A5FA, "https://store.playstation.com/es-co/search/" + q);
        if (Igdb.has(game, 130) || Igdb.has(game, 508)) row("Nintendo eShop", Igdb.has(game, 130) ? "Switch" : "Switch 2", 0xFFF87171, "https://www.nintendo.com/es-co/search/?q=" + q);
        int app = Steam.app(full);
        if (app > 0) row("Steam", "PC", 0xFF94A3B8, "https://store.steampowered.com/app/" + app);
        JSONArray w = full.optJSONArray("websites");
        for (int i = 0; w != null && i < w.length(); i++) {
            String u = w.optJSONObject(i).optString("url");
            if (!u.startsWith("https://")) continue;
            if (u.contains("gog.com/")) row("GOG", "PC", 0xFFC084FC, u);
            else if (u.contains("store.epicgames.com/") || u.contains("epicgames.com/store")) row("Epic Games", "PC", 0xFFE4E4E7, u);
        }
        JSONObject o = Store.find(this, game.optInt("id"));
        int plat = o == null ? 0 : o.optInt("platform");
        if (plat == 0) { JSONArray ps = game.optJSONArray("platforms"); for (int i = 0; ps != null && i < ps.length(); i++) if (!Consoles.name(ps.optInt(i)).isEmpty()) { plat = ps.optInt(i); break; } }
        row("Mercado Libre", "En físico, nuevo o usado", 0xFFFACC15, "https://listado.mercadolibre.com.co/" + (Ui.plain(game.optString("title") + " " + Consoles.name(plat))));
        shop.addView(Ui.text(this, "Abre la búsqueda en cada tienda; allí ves si está disponible y el precio.", 12, Ui.DIM), Ui.lp(this, -1, -2, 16, 14, 16, 0));
    }

    void row(String name, String sub, int color, String url) {
        LinearLayout r = Ui.row(this);
        r.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 16)));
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
        talk(null);
        shop();
        int app = Steam.app(g);
        if (app > 0) Ui.WORK.submit(() -> {
            JSONObject got = null;
            String bad = null;
            try { got = Steam.reviews(getApplicationContext(), app); } catch (Exception e) { bad = "Steam no respondió. " + Ui.error(e); }
            JSONObject o = got;
            String m = bad;
            Ui.H.post(() -> { if (isDestroyed()) return; steam = o; talk(m); if (nums != null) { rings(nums); nums.setVisibility(nums.getChildCount() > 0 ? View.VISIBLE : View.GONE); } });
        });
        body.removeAllViews();
        List<String> art = images(g.optJSONArray("artworks")), shots = images(g.optJSONArray("screenshots"));
        String back = !shots.isEmpty() ? shots.get(0) : art.isEmpty() ? "" : art.get(0);
        if (!back.isEmpty()) Ui.cover((ImageView) hero.getChildAt(0), back, "screenshot_big", getResources().getDisplayMetrics().widthPixels);

        // scores and how long it takes
        nums = new LinearLayout(this);
        rings(nums);
        body.addView(nums, Ui.lp(this, -1, -2, 16, 20, 16, 0));
        JSONObject tm = g.optJSONObject("time");
        if (tm != null) {
            long main = tm.optLong("normally") > 0 ? tm.optLong("normally") : tm.optLong("hastily");
            // with few reports the average can be absurd: finishing it never takes longer than doing it all
            long whole = tm.optLong("completely");
            if (whole > 0 && main > whole * 1.2) main = tm.optLong("hastily") > 0 && tm.optLong("hastily") <= whole ? tm.optLong("hastily") : 0;
            if (main > 0) body.addView(Ui.text(this, "Se termina en unas " + Igdb.hours(main), 14, Ui.SOFT), Ui.lp(this, -1, -2, 16, 14, 16, 0));
        }

        String sum = g.optString("summary").trim().replaceAll("\\s*\\n\\s*", "\n\n");
        if (!sum.isEmpty()) {
            head("De qué va");
            TextView s = Ui.text(this, sum, 15, Ui.SOFT);
            s.setLineSpacing(0, 1.2f);
            s.setMaxLines(6);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            s.setOnClickListener(v -> s.setMaxLines(s.getMaxLines() == 6 ? 200 : 6));
            body.addView(s, Ui.lp(this, -1, -2, 16, 0, 16, 0));
            Ui.WORK.submit(() -> { try { String es = Ai.spanish(getApplicationContext(), game.optInt("id"), sum); Ui.H.post(() -> { if (!isDestroyed()) s.setText(es); }); } catch (Exception ignored) { } });
        }

        JSONArray vs = g.optJSONArray("videos");
        if (vs != null && vs.length() > 0) {
            head("Videos");
            LinearLayout r = strip();
            for (int i = 0; i < Math.min(10, vs.length()); i++) {
                JSONObject v = vs.optJSONObject(i);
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
        }

        shots.addAll(art);
        if (!shots.isEmpty()) {
            head("Imágenes");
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

        data(g);
        related("Saga", g.optJSONArray("saga"));
        JSONArray ver = new JSONArray();
        for (String k : new String[]{"remakes", "remasters", "expanded_games", "ports"}) { JSONArray a = g.optJSONArray(k); for (int i = 0; a != null && i < a.length(); i++) ver.put(a.optJSONObject(i)); }
        if (g.optJSONObject("parent_game") != null) ver.put(g.optJSONObject("parent_game"));
        related("Otras versiones", ver);
        JSONArray ext = new JSONArray();
        for (String k : new String[]{"expansions", "dlcs"}) { JSONArray a = g.optJSONArray(k); for (int i = 0; a != null && i < a.length(); i++) ext.put(a.optJSONObject(i)); }
        related("Expansiones", ext);
        related("Parecidos", g.optJSONArray("similar_games"));
        TextView src = Ui.text(this, "Datos de IGDB.com", 12, Ui.DIM);
        src.setGravity(Gravity.CENTER);
        body.addView(src, Ui.lp(this, -1, -2, 16, 28, 16, 0));
    }

    void data(JSONObject g) {
        LinkedHashMap<String, String> m = new LinkedHashMap<>();
        StringBuilder dev = new StringBuilder(), pub = new StringBuilder();
        JSONArray co = g.optJSONArray("involved_companies");
        for (int i = 0; co != null && i < co.length(); i++) {
            JSONObject c = co.optJSONObject(i);
            String n = c.optJSONObject("company") == null ? "" : c.optJSONObject("company").optString("name");
            if (n.isEmpty()) continue;
            if (c.optBoolean("developer")) dev.append(dev.length() == 0 ? "" : ", ").append(n);
            if (c.optBoolean("publisher") && pub.length() < 60) pub.append(pub.length() == 0 ? "" : ", ").append(n);
        }
        m.put("Estudio", dev.toString());
        m.put("Editor", pub.toString());
        m.put("Género", join(game.optJSONArray("genres")));
        m.put("Lanzamiento", Ui.release(game));
        m.put("Español", spanish(g.optJSONArray("language_supports")));
        m.put("Jugadores", players(g));
        boolean any = false;
        LinearLayout two = null;
        int n = 0;
        for (Map.Entry<String, String> e : m.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            if (!any) { head("Datos"); any = true; }
            if (n++ % 2 == 0) { two = new LinearLayout(this); body.addView(two, Ui.lp(this, -1, -2, 16, n > 1 ? 14 : 0, 16, 0)); }
            LinearLayout c = Ui.col(this);
            c.setPadding(0, 0, Ui.dp(this, 10), 0);
            c.addView(Ui.text(this, e.getKey(), 12, Ui.DIM));
            c.addView(Ui.text(this, e.getValue(), 14, Ui.FG));
            two.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
        }
        if (n % 2 == 1) two.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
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

    void related(String name, JSONArray a) {
        List<JSONObject> l = Igdb.parse(a);
        Set<Integer> had = new HashSet<>();
        l.removeIf(x -> x.optInt("id") == game.optInt("id") || !had.add(x.optInt("id")));
        if (l.isEmpty()) return;
        head(name);
        body.addView(Ui.posters(this, l));
    }

    void head(String s) { body.addView(Ui.mono(this, s), Ui.lp(this, -1, -2, 16, 26, 16, 10)); }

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
