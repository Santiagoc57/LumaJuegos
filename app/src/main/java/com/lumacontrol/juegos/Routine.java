package com.lumacontrol.juegos;

import android.app.Activity;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.time.*;
import java.util.*;

/** «Mi hora de jugar»: hours of the week when the app reminds you to play. {n, days:"12345", time:"20:00", game?} */
final class Routine {
    static final String[] DAY = L.en ? new String[]{"M", "T", "W", "T", "F", "S", "S"} : new String[]{"L", "M", "X", "J", "V", "S", "D"}, LONG = {"lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"};

    static List<JSONObject> all(Context c) {
        List<JSONObject> l = new ArrayList<>();
        try { JSONArray a = new JSONArray(Store.s(c, "routines", "[]")); for (int i = 0; i < a.length(); i++) l.add(a.getJSONObject(i)); } catch (JSONException ignored) { }
        l.sort((x, y) -> x.optString("time").compareTo(y.optString("time")));
        return l;
    }

    static void save(Context c, List<JSONObject> l) { Store.put(c, "routines", new JSONArray(l).toString()); Remind.sync(c); }

    static void remove(Context c, int n) { List<JSONObject> l = all(c); l.removeIf(x -> x.optInt("n") == n); save(c, l); }

    /** The first of its days, at its hour, after «from»; null if it has no days. */
    static LocalDateTime next(String days, LocalTime at, LocalDateTime from) {
        for (int i = 0; i < 8; i++) {
            LocalDateTime t = from.toLocalDate().plusDays(i).atTime(at);
            if (t.isAfter(from) && days.indexOf('0' + t.getDayOfWeek().getValue()) >= 0) return t;
        }
        return null;
    }

    static String days(String d) {
        switch (d) { case "1234567": return "Todos los días"; case "12345": return "De lunes a viernes"; case "67": return "Fines de semana"; }
        List<String> l = new ArrayList<>();
        for (char k : d.toCharArray()) l.add(LONG[k - '1']);
        String s = l.size() < 2 ? String.join("", l) : String.join(", ", l.subList(0, l.size() - 1)) + " y " + l.get(l.size() - 1);
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** What to play: the last one you were on, or one you want, a different one each day. */
    static JSONObject pick(Context c) {
        List<JSONObject> l = Store.in(c, Store.STATUS[1]);
        if (!l.isEmpty()) return l.get(0);
        l = Store.in(c, Store.STATUS[0]);
        String today = LocalDate.now().toString();
        l.removeIf(g -> g.optString("date").compareTo(today) > 0);
        return l.isEmpty() ? null : l.get((int) (LocalDate.now().toEpochDay() % l.size()));
    }

    /** You're at it, or were a moment ago: nothing to remind. */
    static boolean busy(Context c) {
        if (Store.p(c).getLong("timer", 0) > 0) return true;
        JSONArray s = Store.sessions(c);
        for (int i = 0; i < s.length(); i++) if (System.currentTimeMillis() - s.optJSONObject(i).optLong("t") < 2 * 3600_000L) return true;
        return false;
    }

    /** «r» null to make a new one; «game» fixes which. */
    static void edit(Activity a, JSONObject r, JSONObject game) {
        int n = r == null ? (int) (System.currentTimeMillis() / 1000) : r.optInt("n");
        Set<Integer> days = new TreeSet<>();
        for (char k : (r == null ? "1234567" : r.optString("days")).toCharArray()) days.add(k - '0');
        LocalTime[] at = {LocalTime.of(20, 0)};
        if (r != null) try { at[0] = LocalTime.parse(r.optString("time")); } catch (Exception ignored) { }
        JSONObject[] g = {r == null ? game : r.optJSONObject("game")};

        Dialog d = new Dialog(a, Ui.sheet());
        LinearLayout box = Ui.col(a);
        int p = Ui.dp(a, 16);
        box.setPadding(p, p, p, Ui.dp(a, 22));
        LinearLayout h = Ui.row(a);
        h.addView(Ui.bold(a, "Mi hora de jugar", 20), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(Ui.icon(a, R.drawable.ic_close, "Cerrar", Ui.SOFT, v -> d.dismiss()));
        box.addView(h);
        TextView time = Ui.bold(a, Remind.hour(at[0]), 34);
        time.setTextColor(Ui.LIVE);
        time.setGravity(Gravity.CENTER);
        time.setBackground(Ui.outline(a, 16));
        time.setOnClickListener(v -> new TimePickerDialog(a, (w, hh, mm) -> { at[0] = LocalTime.of(hh, mm); time.setText(Remind.hour(at[0])); }, at[0].getHour(), at[0].getMinute(), false).show());
        box.addView(time, Ui.lp(a, -1, 76, 0, 12, 0, 0));
        LinearLayout week = new LinearLayout(a);
        for (int i = 1; i < 8; i++) {
            int k = i;
            TextView t = Ui.bold(a, DAY[i - 1], 15);
            t.setGravity(Gravity.CENTER);
            t.setContentDescription(LONG[i - 1]);
            Runnable draw = () -> { boolean on = days.contains(k); t.setBackground(on ? Ui.round(Ui.DEEP, Ui.dp(a, 21)) : Ui.outline(a, 21)); t.setTextColor(on ? 0xFFFFFFFF : Ui.DIM); t.setSelected(on); };
            draw.run();
            t.setOnClickListener(v -> { if (!days.remove(k)) days.add(k); draw.run(); });
            FrameLayout f = new FrameLayout(a);
            f.addView(t, new FrameLayout.LayoutParams(Ui.dp(a, 42), Ui.dp(a, 42), Gravity.CENTER));
            week.addView(f, new LinearLayout.LayoutParams(0, -2, 1));
        }
        box.addView(week, Ui.lp(a, -1, -2, 0, 14, 0, 0));
        TextView what = Ui.one(Ui.text(a, "", 15, Ui.FG));
        what.setGravity(Gravity.CENTER_VERTICAL);
        what.setPadding(p, 0, p, 0);
        what.setBackground(Ui.outline(a, 16));
        Runnable draw = () -> what.setText(g[0] == null ? "Lo que esté jugando" : g[0].optString("title"));
        draw.run();
        what.setOnClickListener(v -> Ui.show(Ui.dialog(a, "¿Qué juego?").setItems(new String[]{"Lo que esté jugando", "Elegir un juego…"}, (x, i) -> { if (i == 0) { g[0] = null; draw.run(); } else Sheet.recent(a, "¿Qué juego?", y -> { g[0] = Store.basic(y); draw.run(); }); })));
        box.addView(what, Ui.lp(a, -1, 52, 0, 14, 0, 0));
        box.addView(Ui.button(a, "Guardar", true, v -> {
            if (days.isEmpty()) { Toast.makeText(a, "Elige al menos un día", Toast.LENGTH_SHORT).show(); return; }
            StringBuilder s = new StringBuilder();
            for (int k : days) s.append(k);
            List<JSONObject> l = all(a);
            l.removeIf(x -> x.optInt("n") == n);
            try { JSONObject o = new JSONObject().put("n", n).put("days", s.toString()).put("time", at[0].toString()); if (g[0] != null) o.put("game", Store.basic(g[0])); l.add(o); } catch (JSONException ignored) { }
            Store.p(a).edit().putBoolean("n_" + Remind.PLAY, true).apply();
            save(a, l);
            d.dismiss();
            Sheet.done(a);
            Ui.notice(a, days(s.toString()) + " a las " + Remind.hour(at[0]), null, null);
            Remind.permission(a);
        }), Ui.lp(a, -1, -2, 0, 14, 0, 0));
        Sheet.bottom(a, d, box);
    }
}
