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
public class GameActivity extends Activity implements Sheet.Changed {
    JSONObject game;
    LinearLayout box, me, body;
    FrameLayout hero;
    ImageView heart;
    int seen;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { game = new JSONObject(String.valueOf(getIntent().getStringExtra("game"))); } catch (JSONException e) { finish(); return; }
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        box = Ui.col(this);
        box.setPadding(0, 0, 0, Ui.dp(this, 40));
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
        box.addView(me, Ui.lp(this, -1, -2, 16, 18, 16, 0));
        body = Ui.col(this);
        box.addView(body);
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
        me.addView(Sheet.states(this, game, () -> { }));
        LinearLayout r = new LinearLayout(this);
        r.addView(Ui.button(this, "Anotar tiempo", true, v -> Sheet.time(this, game, java.time.LocalDate.now().toString())), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = Ui.dp(this, 10);
        r.addView(Ui.button(this, o != null && o.optDouble("score", 0) > 0 ? "★ " + Ui.num(o.optDouble("score")) + "  Editar" : "Nota y detalles", false, v -> Sheet.edit(this, game)), lp);
        me.addView(r, Ui.lp(this, -1, -2, 0, 10, 0, 0));
        if (o == null) return;
        List<String> x = new ArrayList<>();
        if (o.optInt("platform") > 0) x.add(Consoles.name(o.optInt("platform")));
        if (!o.optString("copy").isEmpty()) x.add(o.optString("copy"));
        if (o.optDouble("hours", 0) > 0) x.add(Ui.num(o.optDouble("hours")) + " h jugadas");
        if (!o.optString("finished").isEmpty()) x.add("Terminado el " + Ui.date(o.optString("finished")));
        else if (!o.optString("started").isEmpty()) x.add("Desde el " + Ui.date(o.optString("started")));
        if (!o.optString("lent").isEmpty()) x.add("Prestado a " + o.optString("lent"));
        if (!x.isEmpty()) me.addView(Ui.text(this, String.join("  ·  ", x), 13, Ui.SOFT), Ui.lp(this, -1, -2, 0, 10, 0, 0));
        if (!o.optString("review").isEmpty()) me.addView(Ui.text(this, "«" + o.optString("review") + "»", 14, Ui.FG), Ui.lp(this, -1, -2, 0, 8, 0, 0));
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
        body.removeAllViews();
        List<String> art = images(g.optJSONArray("artworks")), shots = images(g.optJSONArray("screenshots"));
        String back = !shots.isEmpty() ? shots.get(0) : art.isEmpty() ? "" : art.get(0);
        if (!back.isEmpty()) Ui.cover((ImageView) hero.getChildAt(0), back, "screenshot_big", getResources().getDisplayMetrics().widthPixels);

        // scores and how long it takes
        LinearLayout nums = new LinearLayout(this);
        int critic = game.optInt("critic"), users = game.optInt("users");
        JSONObject tm = g.optJSONObject("time");
        if (critic > 0) stat(nums, String.valueOf(critic), "Crítica", Ui.scoreColor(critic));
        if (users > 0) stat(nums, String.valueOf(users), "Jugadores", Ui.scoreColor(users));
        if (tm != null) {
            long main = tm.optLong("normally") > 0 ? tm.optLong("normally") : tm.optLong("hastily");
            // with few reports the average can be absurd: finishing it never takes longer than doing it all
            long whole = tm.optLong("completely");
            if (whole > 0 && main > whole * 1.2) main = tm.optLong("hastily") > 0 && tm.optLong("hastily") <= whole ? tm.optLong("hastily") : 0;
            if (main > 0) stat(nums, Igdb.hours(main), "Terminarlo", Ui.FG);
            if (tm.optLong("completely") > 0) stat(nums, Igdb.hours(tm.optLong("completely")), "Al 100 %", Ui.FG);
        }
        if (nums.getChildCount() > 0) body.addView(nums, Ui.lp(this, -1, -2, 16, 20, 16, 0));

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

    void stat(LinearLayout to, String v, String name, int color) {
        LinearLayout c = Ui.col(this);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView t = Ui.bold(this, v, 20);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        TextView n = Ui.text(this, name, 12, Ui.DIM);
        n.setGravity(Gravity.CENTER);
        c.addView(n);
        to.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
    }

    static List<String> images(JSONArray a) { List<String> l = new ArrayList<>(); for (int i = 0; a != null && i < a.length(); i++) if (a.optJSONObject(i) != null) l.add(a.optJSONObject(i).optString("image_id")); return l; }

    void web(String url) { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) { Ui.notice(this, "No hay una app para abrir el video", null, null); } }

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
