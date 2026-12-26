package com.lumacontrol.juegos;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.*;

/** Your week and the stopwatch. */
final class Week {
    static final String[] DAY = L.en ? new String[]{"M", "T", "W", "T", "F", "S", "S"} : new String[]{"L", "M", "M", "J", "V", "S", "D"};

    /** This week, day by day, with what you played; the streak and a stopwatch. */
    static View card(Activity a, Runnable again) {
        LinearLayout c = Ui.col(a);
        c.setBackground(Ui.outline(a, 20));
        int p = Ui.dp(a, 16);
        c.setPadding(p, p, p, p);
        JSONArray all = Store.sessions(a);
        Map<String, JSONObject> last = new HashMap<>();
        Map<String, Integer> min = new HashMap<>();
        for (int i = 0; i < all.length(); i++) { JSONObject s = all.optJSONObject(i); last.put(s.optString("date"), s); min.merge(s.optString("date"), s.optInt("min"), Integer::sum); }
        LocalDate now = LocalDate.now(), mon = now.minusDays(now.getDayOfWeek().getValue() - 1);
        int total = 0, run = Store.streak(last.keySet(), now);
        for (int i = 0; i < 7; i++) total += min.getOrDefault(mon.plusDays(i).toString(), 0);
        LinearLayout h = Ui.row(a);
        h.addView(Ui.bold(a, total == 0 ? "Tu semana" : "Tu semana: " + Sheet.span(total), 16), new LinearLayout.LayoutParams(0, -2, 1));
        if (run > 0) { TextView t = Ui.bold(a, run == 1 ? "1 día" : run + " días seguidos", 13); t.setTextColor(Ui.FIRE); h.addView(t); }
        c.addView(h);
        LinearLayout r = new LinearLayout(a);
        for (int i = 0; i < 7; i++) {
            LocalDate d = mon.plusDays(i);
            String day = d.toString();
            JSONObject s = last.get(day);
            LinearLayout b = Ui.col(a);
            b.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView n = Ui.bold(a, DAY[i], 12);
            n.setTextColor(d.equals(now) ? Ui.LIVE : Ui.DIM);
            n.setGravity(Gravity.CENTER);
            b.addView(n);
            ImageView iv = Ui.pic(a, 19);
            android.graphics.drawable.GradientDrawable bg = Ui.round(d.isAfter(now) ? (Ui.light ? 0xFFF3F1F8 : 0xFF1C1626) : (Ui.light ? 0xFFE6E3EE : 0xFF2A2139), Ui.dp(a, 19));
            if (d.equals(now)) bg.setStroke(Ui.dp(a, 2), Ui.LIVE);
            iv.setBackground(bg);
            if (s != null) Ui.cover(iv, Store.poster(a, s), "cover_big", Ui.dp(a, 118));
            else if (d.equals(now)) { iv.setImageResource(R.drawable.ic_plus); iv.setColorFilter(Ui.LIVE); int q = Ui.dp(a, 10); iv.setPadding(q, q, q, q); }
            b.addView(iv, Ui.lp(a, 38, 38, 0, 5, 0, 0));
            b.setContentDescription(Ui.date(day) + (s == null ? "" : ": " + s.optString("title") + ", " + Sheet.span(min.get(day))));
            if (s != null) b.setOnClickListener(v -> Sheet.day(a, day));
            else if (!d.isAfter(now)) b.setOnClickListener(v -> Sheet.recent(a, d.equals(now) ? "¿Qué jugaste hoy?" : "¿Qué jugaste el " + d.getDayOfMonth() + "?", g -> Sheet.time(a, g, day)));
            r.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        c.addView(r, Ui.lp(a, -1, -2, 0, 14, 0, 14));
        JSONObject g = Timer.game(a);
        if (g == null) c.addView(Ui.button(a, "Empezar a jugar", true, v -> Sheet.recent(a, "¿Qué vas a jugar?", x -> { Timer.start(a, x); again.run(); })));
        else running(a, c, g, again);
        return c;
    }

    /** The game going on, its stopwatch and how to end it. */
    static void running(Activity a, LinearLayout c, JSONObject g, Runnable again) {
        Chronometer k = new Chronometer(a);
        k.setTypeface(Ui.strong);
        k.setTextColor(Ui.LIVE);
        k.setTextSize(Ui.sp(26));
        k.setBase(android.os.SystemClock.elapsedRealtime() - (System.currentTimeMillis() - Timer.from(a)));
        k.start();
        LinearLayout w = Ui.row(a);
        w.addView(Ui.one(Ui.text(a, g.optString("title"), 14, Ui.SOFT)), new LinearLayout.LayoutParams(0, -2, 1));
        w.addView(k);
        c.addView(w, Ui.lp(a, -1, -2, 0, 0, 0, 8));
        c.addView(Ui.button(a, "Terminar la partida", true, v -> stop(a, g, again)));
    }

    /** Only while you play: the same, on the home screen. */
    static View now(Activity a, JSONObject g, Runnable again) {
        LinearLayout c = Ui.col(a);
        c.setBackground(Ui.outline(a, 20));
        int p = Ui.dp(a, 16);
        c.setPadding(p, Ui.dp(a, 10), p, p);
        running(a, c, g, again);
        return c;
    }

    /** Forgetting it on overnight is normal, so a long one is asked about instead of saved. */
    static void stop(Activity a, JSONObject g, Runnable again) {
        int m = Timer.minutes(a);
        if (m > Timer.LONG) { String day = Timer.day(a); Timer.clear(a); again.run(); Sheet.time(a, g, day); return; }
        Timer.stop(a);
        again.run();
        Ui.notice(a, m < 1 ? "Menos de un minuto: no se guardó" : Sheet.span(m) + " en " + g.optString("title"), null, null);
    }
}
