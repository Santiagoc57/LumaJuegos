package com.lumacontrol.juegos;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.*;

/** What you're playing, what's coming to your consoles, what's popular and the classics. */
public class HomeActivity extends Screen implements Sheet.Changed {
    static final String[][] ROWS = {{"soon", "Próximos lanzamientos"}, {"new", "Recién salidos"}, {"classic", "Clásicos de tus consolas"}, {"coop", "Para jugar acompañado"}, {"short", "Cortos: menos de 10 horas"}, {"gems", "Joyas ocultas"}, {"best", "Los mejor calificados"}};
    LinearLayout box, mine;
    String built = "";
    int seen;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Welcome.fresh(this)) { startActivity(new Intent(this, WelcomeActivity.class)); finish(); return; }
        ScrollView sv = new ScrollView(this);
        box = Ui.col(this);
        box.setPadding(0, 0, 0, Ui.dp(this, 20));  // the room every section leaves under it
        Bands.on(box, 0);
        sv.addView(box);
        setContentView(Ui.withNav(this, sv, 0));
        box.postDelayed(() -> Update.auto(this), 1500);
    }

    void begin(JSONObject x) { Timer.start(this, x); if (mine != null) mine(); }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); }

    /** «Empezar» in the notice: the stopwatch starts, unless one is already running. */
    void started() {
        if (getIntent().getBooleanExtra("choose", false)) { getIntent().removeExtra("choose"); if (Timer.game(this) == null) Sheet.recent(this, "¿Qué vas a jugar?", this::begin); }
        if (getIntent().getBooleanExtra("finish", false)) { getIntent().removeExtra("finish"); if (Timer.game(this) != null) Week.stop(this, Timer.game(this), this::changed); }
        int id = getIntent().getIntExtra("start", 0);
        if (id == 0) return;
        getIntent().removeExtra("start");
        getSystemService(android.app.NotificationManager.class).cancel(Remind.PLAY, 0);
        JSONObject g = Store.find(this, id);
        if (g == null || Timer.from(this) > 0) return;
        begin(g);
        Ui.notice(this, "Jugando " + g.optString("title"), null, null);
    }

    @Override protected void onResume() {
        super.onResume();
        box.post(this::started);
        String now = Store.s(this, "consoles") + Igdb.ready(this) + Store.s(this, "igdb_id") + java.time.LocalDate.now();
        if (!now.equals(built)) { built = now; build(); }
        else if (seen != Store.changes) changed();
    }

    @Override public void changed() { seen = Store.changes; mine(); Ui.redecorate(box); }

    void build() {
        seen = Store.changes;
        box.removeAllViews();
        box.addView(searchBar());
        LinearLayout top = Ui.col(this);
        box.addView(top);
        mine = Ui.col(this);
        box.addView(mine);
        mine();
        if (!Igdb.ready(this)) {
            card(box, "Conecta la base de juegos", "Con una invitación o con tu acceso gratis de IGDB verás fichas, carátulas y lanzamientos.", "Conectar", v -> startActivity(new Intent(this, WelcomeActivity.class).putExtra("page", 2)));
            return;
        }
        popular(top);
        for (String[] r : ROWS) row(r[0], r[1]);
    }

    static final String POP = "Lo más jugado ahora";

    /** What the world is playing now, in wide cards that go by on their own. */
    void popular(LinearLayout sec) {
        List<Integer> on = Consoles.mine(this, false);
        if (on.isEmpty()) return;
        String was = built;
        Ui.WORK.submit(() -> {
            try {
                List<JSONObject> l = Igdb.wide(getApplicationContext(), Igdb.section(getApplicationContext(), "pop", on, 10, 0));
                if (!l.isEmpty()) Ui.H.post(() -> {
                    if (isDestroyed() || !was.equals(built)) return;
                    Bands.Head h = (Bands.Head) head(POP, v -> startActivity(new Intent(this, BrowseActivity.class).putExtra("section", "pop").putExtra("name", POP)));
                    h.plain = true;
                    h.getChildAt(0).setVisibility(View.GONE);
                    sec.addView(h);
                    sec.addView(new Turning(this, l));
                });
            } catch (Exception ignored) { }  // «Próximos lanzamientos» already tells what's wrong
        });
    }

    /** The search pill and, apart from it, adding games with a photo. */
    View searchBar() {
        LinearLayout top = new LinearLayout(this), bar = Ui.row(this);
        bar.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 24)));
        bar.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 14), 0);
        View.OnClickListener go = v -> startActivity(new Intent(this, SearchActivity.class).putExtra("type", true).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
        bar.addView(Ui.icon(this, R.drawable.ic_search, "Buscar", Ui.FG, go));
        TextView t = Ui.one(Ui.text(this, "Busca un juego", 17, Ui.DIM));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setOnClickListener(go);
        bar.addView(t, new LinearLayout.LayoutParams(0, -1, 1));
        top.addView(bar, new LinearLayout.LayoutParams(0, -1, 1));
        ImageView ph = Ui.icon(this, R.drawable.ic_photo, "Agregar varios juegos", Ui.SOFT, v -> startActivity(new Intent(this, PhotoActivity.class)));
        ph.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 24)));
        int p = Ui.dp(this, 13);
        ph.setPadding(p, p, p, p);
        top.addView(ph, Ui.lp(this, 48, 48, 8, 0, 0, 0));
        top.setLayoutParams(Ui.lp(this, -1, 48, 16, 14, 16, 0));
        return top;
    }

    void mine() {
        mine.removeAllViews();
        if (Timer.game(this) != null) mine.addView(Week.now(this, Timer.game(this), this::changed), Ui.lp(this, -1, -2, 16, 20, 16, 0));
        List<JSONObject> l = Store.in(this, Store.STATUS[1]);
        if (!l.isEmpty()) {
            View h = head("Seguir jugando", null);
            ((Bands.Head) h).plain = true;  // its cards already keep it apart
            mine.addView(h);
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout r = new LinearLayout(this);
            r.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 6), 0);
            for (JSONObject g : l) r.addView(playing(g), Ui.lp(this, 290, -1, 0, 0, 10, 0));
            hs.addView(r);
            mine.addView(hs);
        }
        List<JSONObject> w = Store.in(this, Store.STATUS[0]);
        if (!w.isEmpty()) {
            mine.addView(head("Quiero jugar", v -> startActivity(new Intent(this, LibraryActivity.class).putExtra("status", Store.STATUS[0]).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))));
            mine.addView(Ui.posters(this, w.subList(0, Math.min(20, w.size()))));
        }
        if (Store.all(this).isEmpty() && Igdb.ready(this)) card(mine, "Arma tu biblioteca", "Tómale una foto a la repisa o a la pantalla de la consola y reconozco los juegos. También puedes buscarlos uno por uno.", "Agregar con una foto", v -> startActivity(new Intent(this, PhotoActivity.class)));
    }

    View playing(JSONObject g) {
        LinearLayout c = Ui.row(this);
        c.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 16)));
        int p = Ui.dp(this, 10);
        c.setPadding(p, p, p, p);
        ImageView iv = Ui.pic(this, 8);
        c.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 96)));
        Ui.cover(iv, Store.poster(this, g), "cover_big", Ui.dp(this, 118));
        LinearLayout t = Ui.col(this);
        t.setPadding(Ui.dp(this, 12), 0, 0, 0);
        TextView n = Ui.bold(this, g.optString("title"), 16);
        n.setMaxLines(2);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.addView(n);
        String sub = Consoles.name(g.optInt("platform")) + (g.optDouble("hours", 0) > 0 ? (g.optInt("platform") > 0 ? " · " : "") + Ui.num(g.optDouble("hours")) + " h" : "");
        if (!sub.isEmpty()) t.addView(Ui.text(this, sub, 13, Ui.DIM));
        TextView e = Ui.bold(this, "Anotar tiempo", 13);
        e.setTextColor(Ui.LIVE);
        e.setGravity(Gravity.CENTER_VERTICAL);
        e.setMinHeight(Ui.dp(this, 40));
        e.setOnClickListener(v -> Sheet.time(this, g, LocalDate.now().toString()));
        t.addView(e);
        c.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        c.setOnClickListener(v -> Ui.open(this, g));
        c.setOnLongClickListener(v -> { Sheet.quick(this, g); return true; });
        return c;
    }

    View head(String s, View.OnClickListener more) { return Ui.section(this, s, more == null ? null : "Ver todo", more == null ? null : () -> more.onClick(null)); }

    void card(LinearLayout to, String title, String what, String act, View.OnClickListener l) {
        LinearLayout c = Ui.col(this);
        c.setBackground(Ui.outline(this, 20));
        int p = Ui.dp(this, 18);
        c.setPadding(p, p, p, p);
        c.addView(Ui.bold(this, title, 18));
        TextView w = Ui.text(this, what, 14, Ui.SOFT);
        w.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 14));
        c.addView(w);
        c.addView(Ui.button(this, act, true, l));
        to.addView(c, Ui.lp(this, -1, -2, 16, 20, 16, 0));
    }

    void row(String id, String name) {
        LinearLayout sec = Ui.col(this);
        box.addView(sec);
        List<Integer> on = Consoles.mine(this, id.equals("classic"));
        if (on.isEmpty()) return;
        String was = built;
        Ui.WORK.submit(() -> {
            try {
                List<JSONObject> l = Igdb.section(getApplicationContext(), id, on, 30, 0);
                if (!l.isEmpty()) Ui.H.post(() -> {
                    if (isDestroyed() || !was.equals(built)) return;
                    sec.addView(head(name, v -> startActivity(new Intent(this, BrowseActivity.class).putExtra("section", id).putExtra("name", name))));
                    sec.addView(id.equals("soon") ? soon(l) : Ui.posters(this, l));
                });
            } catch (Exception e) { Ui.H.post(() -> { if (!isDestroyed() && was.equals(built) && id.equals("soon")) card(sec, "No se pudo cargar", Ui.error(e), "Reintentar", v -> build()); }); }
        });
    }

    /** The releases carry their day instead of the year. */
    View soon(List<JSONObject> l) {
        HorizontalScrollView hs = Ui.posters(this, l);
        LinearLayout r = (LinearLayout) hs.getChildAt(0);
        for (int i = 0; i < l.size(); i++) { TextView y = (TextView) ((LinearLayout) r.getChildAt(i)).getChildAt(2); y.setText(Ui.release(l.get(i))); y.setTextColor(Ui.LIVE); }
        return hs;
    }
}
