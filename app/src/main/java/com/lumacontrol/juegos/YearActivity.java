package com.lumacontrol.juegos;

import android.graphics.Bitmap;
import android.graphics.Typeface;
import org.json.JSONObject;
import java.util.*;

/** Your year in games. */
public class YearActivity extends Wrapped {
    static final int[][] COLORS = {{0xFF6D28D9, 0xFF3B0764}, {0xFFDB2777, 0xFF6D28D9}, {0xFF1D4ED8, 0xFF581C87}, {0xFFC2410C, 0xFF9F1239}, {0xFF0F766E, 0xFF1E3A8A}, {0xFF7C3AED, 0xFFBE185D}, {0xFF4338CA, 0xFF0E7490}};

    @Override String brand() { return "Luma Juegos"; }
    @Override Typeface face(boolean bold) { return bold ? Ui.strong : Ui.font; }
    @Override String authority() { return ShareProvider.AUTH; }

    Bitmap pic(JSONObject g, boolean big) { return Img.load(this, Store.poster(this, g), big ? "cover_big_2x" : "cover_big", big ? 528 : 264); }

    List<Bitmap> pics(List<JSONObject> l, int n) { List<Bitmap> o = new ArrayList<>(); for (JSONObject g : l) { if (o.size() >= n) break; Bitmap b = pic(g, false); if (b != null) o.add(b); } return o; }

    static String hours(int min) { return min < 600 ? Sheet.span(min) : Math.round(min / 60f) + " h"; }

    @Override List<Slide> make() {
        int year = getIntent().getIntExtra("year", year());
        List<JSONObject> all = Store.all(this);
        Year y = Year.of(all, Store.sessions(this), year);
        List<Slide> l = new ArrayList<>();
        if (y.total == 0) return l;
        List<JSONObject> wall = new ArrayList<>(y.from);
        Collections.shuffle(wall, new Random(year));
        wall.sort((a, b) -> Boolean.compare(b.optBoolean("fav"), a.optBoolean("fav")));
        String mine = y.whole ? "En toda tu colección" : "En tu " + year;
        l.add(intro("Tu", String.valueOf(year), "en juegos", "Toca para seguir. Déjalo hundido para parar.", pics(wall, 14)));
        if (!y.done.isEmpty()) l.add(big("Este año completaste", y.done.size(), y.done.size() == 1 ? "juego" : "juegos", y.total > y.done.size() ? "Y ya van " + y.total + " en tu colección." : "Cada uno con sus créditos al final.", pics(y.done, 5)));
        else l.add(big("Tu colección ya tiene", y.total, y.total == 1 ? "juego" : "juegos", "Toda una vida con el control en la mano.", pics(wall, 5)));
        if (y.played >= 60) {
            l.add(big("Jugaste durante", y.played < 600 ? y.played : Math.round(y.played / 60f), y.played < 600 ? "minutos" : "horas", "En " + (y.days == 1 ? "un día" : y.days + " días distintos") + (y.streak > 1 ? ". Tu mejor racha: " + y.streak + " días seguidos." : "."), new ArrayList<>()));
            int[] h = new int[12];
            for (int i = 0; i < 12; i++) h[i] = Math.round(y.months[i] / 60f);
            int k = peak(y.months), full = 0;
            for (int x : h) if (x > 0) full++;
            if (full > 1) l.add(columns("Tu mes más jugador", MONTH[k], "Le dedicaste " + hours(y.months[k]) + ".", h, INITIAL));
            int top = Collections.max(y.minutes.entrySet(), Map.Entry.comparingByValue()).getKey();
            JSONObject g = Store.find(this, top);
            if (g != null) l.add(hero("Tu juego del año", g.optString("title"), hours(y.minutes.get(top)) + " juntos", pic(g, true)));
        } else {
            int k = peak(y.finished), full = 0;
            for (int x : y.finished) if (x > 0) full++;
            if (full > 1) l.add(columns("Tu mes estrella", MONTH[k], "Completaste " + y.finished[k] + (y.finished[k] == 1 ? " juego." : " juegos."), y.finished, INITIAL));
        }
        List<Map.Entry<String, Integer>> con = most(y.consoles, 5), gen = most(y.genres, 5);
        if (con.size() > 1) l.add(rank(mine, "Tu consola fue " + con.get(0).getKey(), con, "juegos"));
        if (gen.size() > 1) l.add(rank(mine, "Lo que más juegas: " + gen.get(0).getKey(), gen, "juegos"));
        if (y.decades.size() > 1) {
            int[] v = new int[y.decades.size()];
            String[] n = new String[v.length];
            int i = 0;
            for (Map.Entry<Integer, Integer> e : y.decades.entrySet()) { v[i] = e.getValue(); n[i++] = e.getKey() < 2000 ? "’" + e.getKey() % 100 : String.valueOf(e.getKey()); }
            int k = peak(v);
            String d = n[k].startsWith("’") ? "los " + n[k].substring(1) : "los años " + n[k];
            l.add(columns(mine, "Tu época son " + d, v[k] + " de tus juegos salieron en esos años.", v, n));
        }
        if (y.best.size() > 1) {
            List<JSONObject> b = y.best.subList(0, Math.min(5, y.best.size()));
            List<String> names = new ArrayList<>(), subs = new ArrayList<>();
            List<Bitmap> ps = new ArrayList<>();
            for (JSONObject g : b) { names.add(g.optString("title")); subs.add("★ " + Ui.num(g.optDouble("score"))); ps.add(pic(g, false)); }
            l.add(top(y.bestWhole ? "Con tus notas" : "Con tus notas de " + year, "Tu top " + b.size(), names, subs, ps));
        }
        String[] t = Year.type(y);
        l.add(type("Tu forma de jugar", t[0], t[1]));
        List<String[]> f = new ArrayList<>();
        if (!y.done.isEmpty()) f.add(new String[]{"" + y.done.size(), "completados"});
        if (y.played >= 60) f.add(new String[]{hours(y.played), "jugadas"});
        f.add(new String[]{"" + y.total, "en total"});
        List<String> best = new ArrayList<>();
        for (JSONObject g : y.best) if (best.size() < 5) best.add(g.optString("title"));
        // your best first; if there are few, covers of the year complete it
        List<JSONObject> front = new ArrayList<>(y.best.subList(0, Math.min(3, y.best.size())));
        for (JSONObject g : wall) if (!front.contains(g)) front.add(g);
        l.add(summary("Mi " + year + " en juegos", pics(front, 3), f.toArray(new String[0][]), best.size() > 1 ? "Mi top" : "Mis consolas", best.size() > 1 ? best : keys(con), "Mis géneros", keys(gen)));
        dress(l, COLORS);
        return l;
    }
}
