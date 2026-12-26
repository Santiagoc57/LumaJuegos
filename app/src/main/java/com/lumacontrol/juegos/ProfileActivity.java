package com.lumacontrol.juegos;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

/** Your numbers, the diary and the settings. */
public class ProfileActivity extends Screen implements Sheet.Changed {
    LinearLayout box;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        box = Ui.col(this);
        int p = Ui.dp(this, 16);
        box.setPadding(p, Ui.dp(this, 14), p, p);
        sv.addView(box);
        setContentView(Ui.withNav(this, sv, 4));
    }

    @Override protected void onResume() { super.onResume(); changed(); }

    @Override public void changed() {
        box.removeAllViews();
        LinearLayout bar = Ui.row(this);
        bar.addView(Ui.bold(this, "Perfil", 26), new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(Ui.icon(this, R.drawable.ic_settings, "Ajustes", Ui.FG, v -> startActivity(new Intent(this, SettingsActivity.class))));
        box.addView(bar);

        String year = String.valueOf(java.time.LocalDate.now().getYear());
        if (!Store.all(this).isEmpty()) {
            box.addView(Week.card(this, this::changed), Ui.lp(this, -1, -2, 0, 16, 0, 0));
            LinearLayout w = Ui.row(this);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xFFDB2777, 0xFF6D28D9, 0xFF1D4ED8});
            bg.setCornerRadius(Ui.dp(this, 20));
            w.setBackground(bg);
            int q = Ui.dp(this, 18);
            w.setPadding(q, q, q, q);
            LinearLayout t = Ui.col(this);
            t.addView(Ui.over(Ui.bold(this, "Tu " + Wrapped.year() + " en juegos", 21)));
            t.addView(Ui.text(this, "Míralo y compártelo", 14, 0xE6FFFFFF));
            w.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            ImageView pl = new ImageView(this);
            pl.setImageResource(R.drawable.ic_play);
            pl.setColorFilter(Ui.WHITE);
            w.addView(pl, new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
            w.setOnClickListener(v -> startActivity(new Intent(this, YearActivity.class)));
            box.addView(w, Ui.lp(this, -1, -2, 0, 16, 0, 0));
        }
        int done = 0, playing = 0, thisYear = 0, scored = 0;
        double hours = 0, sum = 0;
        Map<String, Integer> on = new HashMap<>(), gen = new HashMap<>();
        List<JSONObject> all = Store.all(this);
        for (JSONObject g : all) {
            String st = g.optString("status");
            if (st.equals(Store.STATUS[2])) { done++; if (g.optString("finished").startsWith(year)) thisYear++; }
            if (st.equals(Store.STATUS[1])) playing++;
            hours += g.optDouble("hours", 0);
            if (g.optDouble("score", 0) > 0) { scored++; sum += g.optDouble("score"); }
            if (g.optInt("platform") > 0) on.merge(Consoles.name(g.optInt("platform")), 1, Integer::sum);
            JSONArray gs = g.optJSONArray("genres");
            if (!st.equals(Store.STATUS[0])) for (int i = 0; gs != null && i < gs.length(); i++) gen.merge(gs.optString(i), 1, Integer::sum);
        }
        LinearLayout a = new LinearLayout(this), b = new LinearLayout(this);
        tile(a, String.valueOf(done), "Completados"); tile(a, String.valueOf(thisYear), "Este año"); tile(a, String.valueOf(playing), "Jugando");
        tile(b, Ui.num(Math.round(hours)), "Horas"); tile(b, scored == 0 ? "—" : String.format(Locale.ROOT, "%.1f", sum / scored), "Tu promedio"); tile(b, String.valueOf(all.size()), "En total");
        box.addView(a, Ui.lp(this, -1, -2, 0, 16, 0, 0));
        box.addView(b, Ui.lp(this, -1, -2, 0, 8, 0, 0));
        List<JSONObject> fav = new ArrayList<>(all);
        fav.removeIf(g -> !g.optBoolean("fav"));
        if (!fav.isEmpty()) {
            box.addView(Ui.mono(this, "Favoritos"), Ui.lp(this, -1, -2, 0, 26, 0, 10));
            HorizontalScrollView hs = Ui.posters(this, fav);
            hs.getChildAt(0).setPadding(0, 0, 0, 0);
            box.addView(hs);
        }
        bars("Tus consolas", on);
        bars("Lo que más juegas", gen);
        option(R.drawable.ic_calendar, "Diario", "Lo que empezaste, completaste y dejaste", new Intent(this, DiaryActivity.class), 26);
        option(R.drawable.ic_bell, "Avisos", "Estrenos, recordatorios y partidas", new Intent(this, NoticesActivity.class), 8);
        android.appwidget.AppWidgetManager wm = getSystemService(android.appwidget.AppWidgetManager.class);
        android.content.ComponentName me = new android.content.ComponentName(this, PlayWidget.class);
        if (wm.isRequestPinAppWidgetSupported() && wm.getAppWidgetIds(me).length == 0) {
            option(R.drawable.ic_pad, "Widget", "Lo que juegas y Empezar, en tu pantalla de inicio", null, 8);
            box.getChildAt(box.getChildCount() - 1).setOnClickListener(v -> wm.requestPinAppWidget(me, null, null));
        }
        option(R.drawable.ic_settings, "Ajustes", "Consolas, claves y copia de seguridad", new Intent(this, SettingsActivity.class), 8);
        option(R.drawable.ic_heart, "Ayuda e invitar", "Cómo se usa, tus datos y pasarle la app a alguien", new Intent(this, HelpActivity.class), 8);
    }

    void tile(LinearLayout to, String v, String n) {
        LinearLayout c = Ui.col(this);
        c.setGravity(Gravity.CENTER);
        c.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 16)));
        c.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
        TextView t = Ui.bold(this, v, 24), l = Ui.text(this, n, 12, Ui.DIM);
        t.setGravity(Gravity.CENTER);
        l.setGravity(Gravity.CENTER);
        c.addView(t);
        c.addView(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        if (to.getChildCount() > 0) lp.leftMargin = Ui.dp(this, 8);
        to.addView(c, lp);
    }

    void bars(String name, Map<String, Integer> m) {
        if (m.size() < 2) return;
        List<Map.Entry<String, Integer>> l = new ArrayList<>(m.entrySet());
        l.sort((x, y) -> y.getValue() - x.getValue());
        int top = l.get(0).getValue();
        box.addView(Ui.mono(this, name), Ui.lp(this, -1, -2, 0, 26, 0, 8));
        for (Map.Entry<String, Integer> e : l.subList(0, Math.min(6, l.size()))) {
            LinearLayout r = Ui.row(this);
            r.addView(Ui.one(Ui.text(this, e.getKey(), 14, Ui.SOFT)), new LinearLayout.LayoutParams(Ui.dp(this, 120), -2));
            LinearLayout track = new LinearLayout(this);
            View v = new View(this);
            v.setBackground(Ui.round(Ui.LIVE, Ui.dp(this, 5)));
            track.addView(v, new LinearLayout.LayoutParams(0, Ui.dp(this, 10), e.getValue()));
            track.addView(new View(this), new LinearLayout.LayoutParams(0, 1, top - e.getValue()));
            r.addView(track, new LinearLayout.LayoutParams(0, -2, 1));
            TextView n = Ui.text(this, String.valueOf(e.getValue()), 13, Ui.DIM);
            n.setGravity(Gravity.RIGHT);
            r.addView(n, new LinearLayout.LayoutParams(Ui.dp(this, 34), -2));
            box.addView(r, Ui.lp(this, -1, -2, 0, 5, 0, 5));
        }
    }

    void option(int icon, String name, String what, Intent to, int above) {
        LinearLayout r = Ui.row(this);
        r.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 16)));
        r.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        ImageView i = Ui.icon(this, icon, null, Ui.LIVE, null);
        i.setClickable(false);
        r.addView(i);
        LinearLayout t = Ui.col(this);
        t.setPadding(Ui.dp(this, 6), 0, 0, 0);
        t.addView(Ui.bold(this, name, 16));
        t.addView(Ui.text(this, what, 13, Ui.DIM));
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        r.setOnClickListener(v -> startActivity(to));
        box.addView(r, Ui.lp(this, -1, -2, 0, above, 0, 0));
    }
}
