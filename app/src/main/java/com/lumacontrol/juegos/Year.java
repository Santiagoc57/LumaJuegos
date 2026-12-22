package com.lumacontrol.juegos;

import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.*;

/** The numbers of a year. When the year has few games with a date, tastes come from the whole collection («whole»). */
final class Year {
    static final int ENOUGH = 10;
    final List<JSONObject> done = new ArrayList<>(), from = new ArrayList<>(), best = new ArrayList<>();
    final Map<String, Integer> consoles = new HashMap<>(), genres = new HashMap<>();
    final TreeMap<Integer, Integer> decades = new TreeMap<>();
    final int[] months = new int[12], finished = new int[12];
    final Map<Integer, Integer> minutes = new HashMap<>();
    int total, played, days, streak, classic;
    boolean whole, bestWhole;

    static Year of(List<JSONObject> all, JSONArray sessions, int year) {
        Year y = new Year();
        String pre = year + "-";
        TreeSet<String> days = new TreeSet<>();
        for (int i = 0; i < sessions.length(); i++) {
            JSONObject s = sessions.optJSONObject(i);
            if (!s.optString("date").startsWith(pre)) continue;
            days.add(s.optString("date"));
            y.played += s.optInt("min");
            y.months[Integer.parseInt(s.optString("date").substring(5, 7)) - 1] += s.optInt("min");
            y.minutes.merge(s.optInt("id"), s.optInt("min"), Integer::sum);
        }
        y.days = days.size();
        int run = 0;
        LocalDate last = null;
        for (String d : days) { LocalDate x = LocalDate.parse(d); run = last != null && last.plusDays(1).equals(x) ? run + 1 : 1; last = x; y.streak = Math.max(y.streak, run); }
        List<JSONObject> year1 = new ArrayList<>(), mine = new ArrayList<>();
        for (JSONObject g : all) {
            if (g.optString("status").isEmpty() || g.optString("status").equals(Store.STATUS[0])) continue;
            mine.add(g);
            boolean fin = g.optString("status").equals(Store.STATUS[2]) && g.optString("finished").startsWith(pre);
            if (fin) { y.done.add(g); y.finished[Integer.parseInt(g.optString("finished").substring(5, 7)) - 1]++; }
            if (fin || g.optString("started").startsWith(pre) || y.minutes.containsKey(g.optInt("id"))) year1.add(g);
        }
        y.total = mine.size();
        y.whole = year1.size() < ENOUGH;
        y.from.addAll(y.whole ? mine : year1);
        for (JSONObject g : y.from) {
            int p = g.optInt("platform");
            if (p > 0) { y.consoles.merge(Consoles.name(p), 1, Integer::sum); if (Consoles.classic(p)) y.classic++; }
            JSONArray gs = g.optJSONArray("genres");
            for (int i = 0; gs != null && i < gs.length(); i++) y.genres.merge(gs.optString(i), 1, Integer::sum);
            if (g.optString("year").length() == 4) y.decades.merge(Integer.parseInt(g.optString("year")) / 10 * 10, 1, Integer::sum);
        }
        for (JSONObject g : year1) if (g.optDouble("score", 0) > 0) y.best.add(g);
        if (y.best.size() < 3) { y.best.clear(); y.bestWhole = true; for (JSONObject g : mine) if (g.optDouble("score", 0) > 0) y.best.add(g); }
        y.best.sort((a, b) -> Double.compare(b.optDouble("score"), a.optDouble("score")));
        return y;
    }

    /** {who you are, why} */
    static String[] type(Year y) {
        if (y.classic * 2 > y.from.size()) return new String[]{"Alma retro", "Más de la mitad de tus juegos son de consolas clásicas. Tú sí soplaste cartuchos."};
        List<Map.Entry<String, Integer>> l = Wrapped.most(y.genres, 1);
        switch (l.isEmpty() ? "" : l.get(0).getKey()) {
            case "Disparos": return new String[]{"Puntería fina", "Lo tuyo es entrar por la puerta grande y no dejar a nadie en pie."};
            case "Plataformas": return new String[]{"Saltador experto", "Si hay un hueco, lo saltas. Si hay una moneda escondida, la encuentras."};
            case "Rol": return new String[]{"Héroe de leyenda", "Subes de nivel, hablas con todo el mundo y nunca gastas las pociones buenas."};
            case "Aventura": return new String[]{"Gran explorador", "Ves una cueva y entras. La misión principal puede esperar."};
            case "Deportes": return new String[]{"Leyenda de la cancha", "Un partido más y ya. Bueno, otro."};
            case "Carreras": return new String[]{"Pie de plomo", "Frenar es para los que van detrás."};
            case "Pelea": return new String[]{"Rey del combo", "Nadie sale del sofá sin la revancha."};
            case "Puzle": case "Estrategia": case "Simulación": case "Por turnos": case "Estrategia en tiempo real": case "Táctica": return new String[]{"Mente maestra", "Piensas tres jugadas antes de mover un dedo."};
            default: return new String[]{"Jugador todoterreno", "No te casas con ningún género: si es bueno, lo juegas."};
        }
    }
}
