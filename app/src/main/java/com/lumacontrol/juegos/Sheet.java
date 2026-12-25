package com.lumacontrol.juegos;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Your side of a game: state, time played and lists. */
final class Sheet {
    interface Changed { void changed(); }

    static void done(Activity a) { if (a instanceof Changed) ((Changed) a).changed(); }

    static final int[] ICON = {R.drawable.ic_clock, R.drawable.ic_pad, R.drawable.ic_trophy, R.drawable.ic_close};
    static final String[] SHORT = {"Quiero", "Jugando", "Completado", "Dejado"};

    /** The states with their icon; the one it has is lit. Tapping saves at once and can be undone. */
    static LinearLayout states(Activity a, JSONObject g, Runnable after) {
        LinearLayout r = new LinearLayout(a);
        JSONObject me = Store.find(a, g.optInt("id"));
        for (int i = 0; i < ICON.length; i++) {
            String st = Store.STATUS[i];
            boolean on = me != null && me.optString("status").equals(st);
            LinearLayout b = Ui.col(a);
            b.setGravity(Gravity.CENTER);
            b.setBackground(on ? Ui.round(Ui.tone(i), Ui.dp(a, 14)) : Ui.outline(a, 14));
            ImageView ic = new ImageView(a);
            ic.setImageResource(ICON[i]);
            ic.setColorFilter(on ? Ui.INK : Ui.tone(i));
            b.addView(ic, new LinearLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22)));
            TextView t = Ui.one(Ui.text(a, SHORT[i], 10, on ? Ui.INK : Ui.SOFT));
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(a, 4), 0, 0);
            b.addView(t, new LinearLayout.LayoutParams(-1, -2));
            b.setContentDescription(st);
            b.setSelected(on);
            b.setOnClickListener(v -> {
                after.run();
                if (on) Rate.show(a, g); else mark(a, g, st);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(a, 62), 1);
            if (i > 0) lp.leftMargin = Ui.dp(a, 5);
            r.addView(b, lp);
        }
        return r;
    }

    static void mark(Activity a, JSONObject g, String st) {
        JSONObject me = Store.find(a, g.optInt("id"));
        Runnable undo = Store.undo(a, g.optInt("id"));
        JSONObject s = new JSONObject();
        set(s, "status", st);
        if (me == null || me.optInt("platform") == 0) for (int c : Consoles.mine(a)) if (Igdb.has(g, c)) { set(s, "platform", c); break; }
        Store.save(a, g, s);
        done(a);
        if (st.equals(Store.STATUS[2])) Fx.burst(a.getWindow().getDecorView(), 0xFFFDE047, 0xFFF59E0B, 0xFFA78BFA, 0xFFFFFFFF);
        Ui.notice(a, g.optString("title") + ": " + st, "Deshacer", () -> { undo.run(); done(a); });
    }

    /** A game picked with the middle button: state, time and the rest. */
    static void quick(Activity a, JSONObject g) {
        Dialog d = new Dialog(a, Ui.sheet());
        LinearLayout box = Ui.col(a);
        int p = Ui.dp(a, 16);
        box.setPadding(p, p, p, Ui.dp(a, 22));
        LinearLayout h = Ui.row(a);
        ImageView iv = Ui.pic(a, 8);
        Ui.cover(iv, Store.poster(a, g), "cover_big", Ui.dp(a, 118));
        h.addView(iv, Ui.lp(a, 54, 72, 0, 0, 12, 0));
        LinearLayout t = Ui.col(a);
        TextView n = Ui.bold(a, g.optString("title"), 18);
        n.setMaxLines(2);
        t.addView(n);
        JSONObject me = Store.find(a, g.optInt("id"));
        t.addView(Ui.text(a, g.optString("year") + (me != null && me.optDouble("hours", 0) > 0 ? " · " + Ui.num(me.optDouble("hours")) + " h" : ""), 13, Ui.DIM));
        h.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(Ui.icon(a, R.drawable.ic_close, "Cerrar", Ui.SOFT, v -> d.dismiss()));
        box.addView(h);
        box.addView(states(a, g, d::dismiss), Ui.lp(a, -1, -2, 0, 16, 0, 0));
        box.addView(Ui.button(a, "Anotar tiempo de juego", true, v -> { d.dismiss(); time(a, g, LocalDate.now().toString()); }), Ui.lp(a, -1, -2, 0, 14, 0, 0));
        LinearLayout two = new LinearLayout(a);
        two.addView(Ui.button(a, "Calificar", false, v -> { d.dismiss(); Rate.show(a, g); }), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams r = new LinearLayout.LayoutParams(0, -2, 1);
        r.leftMargin = Ui.dp(a, 10);
        two.addView(Ui.button(a, "Ver ficha", false, v -> { d.dismiss(); Ui.open(a, g); }), r);
        box.addView(two, Ui.lp(a, -1, -2, 0, 10, 0, 0));
        bottom(a, d, box);
    }

    /** Your games, what you're playing first, to choose one quickly. */
    static void recent(Activity a, String title, java.util.function.Consumer<JSONObject> go) {
        Dialog d = new Dialog(a, Ui.sheet());
        LinearLayout box = Ui.col(a);
        box.setPadding(0, Ui.dp(a, 16), 0, Ui.dp(a, 22));
        LinearLayout h = Ui.row(a);
        h.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 10), Ui.dp(a, 10));
        h.addView(Ui.bold(a, title, 20), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(Ui.icon(a, R.drawable.ic_close, "Cerrar", Ui.SOFT, v -> d.dismiss()));
        box.addView(h);
        List<JSONObject> l = Store.in(a, Store.STATUS[1]), rest = Store.all(a);
        rest.removeIf(g -> g.optString("status").isEmpty() || g.optString("status").equals(Store.STATUS[1]));
        rest.sort((x, y) -> y.optString("updated").compareTo(x.optString("updated")));
        l.addAll(rest);
        if (l.isEmpty()) box.addView(Ui.text(a, "Busca el juego, ábrelo y toca el botón +.", 15, Ui.SOFT), Ui.lp(a, -1, -2, 16, 0, 16, 6));
        else {
            HorizontalScrollView hs = Ui.posters(a, l.subList(0, Math.min(20, l.size())));
            LinearLayout r = (LinearLayout) hs.getChildAt(0);
            for (int i = 0; i < r.getChildCount(); i++) { JSONObject g = l.get(i); r.getChildAt(i).setOnClickListener(v -> { d.dismiss(); go.accept(g); }); r.getChildAt(i).setOnLongClickListener(null); }
            box.addView(hs);
        }
        box.addView(Ui.button(a, l.isEmpty() ? "Buscar un juego" : "Buscar otro juego", l.isEmpty(), v -> { d.dismiss(); a.startActivity(new android.content.Intent(a, SearchActivity.class).putExtra("type", true).addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); }), Ui.lp(a, -1, -2, 16, 14, 16, 0));
        bottom(a, d, box);
    }

    static final int[] MIN = {15, 30, 60, 90, 120, 180, 240};

    static String span(int min) { return min < 60 ? min + " min" : min / 60 + " h" + (min % 60 == 0 ? "" : " " + min % 60); }

    /** What you wrote down that day: tap one to remove it, or add more. */
    static void day(Activity a, String date) {
        List<JSONObject> l = new ArrayList<>();
        JSONArray all = Store.sessions(a);
        for (int i = 0; i < all.length(); i++) if (all.optJSONObject(i).optString("date").equals(date)) l.add(all.optJSONObject(i));
        String[] n = new String[l.size()];
        for (int i = 0; i < n.length; i++) n[i] = l.get(i).optString("title") + " · " + span(l.get(i).optInt("min"));
        Ui.show(Ui.dialog(a, Ui.date(date)).setItems(n, (d, i) -> Ui.show(Ui.dialog(a, "¿Borrar este tiempo?").setMessage(n[i] + "\nTambién se resta de las horas del juego.").setNegativeButton("Cancelar", null)
                .setPositiveButton("Borrar", (x, y) -> { Store.unplay(a, l.get(i).optLong("t")); done(a); Ui.notice(a, "Tiempo borrado", null, null); })))
                .setNegativeButton("Cerrar", null).setPositiveButton("Anotar más", (d, i) -> recent(a, "¿Qué jugaste?", g -> time(a, g, date))));
    }

    /** How long you played that day. */
    static void time(Activity a, JSONObject g, String date) {
        LinearLayout box = Ui.col(a);
        box.setPadding(Ui.dp(a, 24), Ui.dp(a, 8), Ui.dp(a, 24), 0);
        box.addView(Ui.text(a, g.optString("title") + " · " + (date.equals(LocalDate.now().toString()) ? "Hoy" : Ui.date(date)), 14, Ui.SOFT));
        EditText e = Ui.field(a, "Minutos", "60");
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        String[] n = new String[MIN.length];
        for (int i = 0; i < n.length; i++) n[i] = span(MIN[i]);
        box.addView(Ui.chips(a, n, i -> String.valueOf(MIN[i]).equals(e.getText().toString()), i -> e.setText(String.valueOf(MIN[i]))), Ui.lp(a, -1, -2, 0, 14, 0, 12));
        box.addView(e);
        Ui.show(Ui.dialog(a, "¿Cuánto jugaste?").setView(box).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", (d, i) -> {
            int m = 0;
            try { m = Integer.parseInt(e.getText().toString().trim()); } catch (NumberFormatException ignored) { }
            if (m <= 0 || m > 1440) { Ui.notice(a, "Escribe entre 1 y 1440 minutos", null, null); return; }
            Store.play(a, g, date, m);
            done(a);
            Ui.notice(a, span(m) + " en " + g.optString("title"), null, null);
        }));
    }

    /** A panel that comes up from the bottom. */
    static void bottom(Activity a, Dialog d, View box) {
        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        d.setContentView(sv);
        Window w = d.getWindow();
        android.graphics.drawable.GradientDrawable bg = Ui.round(Ui.PANEL, 0);
        float q = Ui.dp(a, 26);
        bg.setCornerRadii(new float[]{q, q, q, q, 0, 0, 0, 0});
        w.setBackgroundDrawable(bg);
        if (Ui.light) {
            // the phone's own bar follows the panel
            w.setNavigationBarColor(Ui.PANEL);
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
        w.setLayout(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        w.setGravity(Gravity.BOTTOM);
        w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setDimAmount(0.6f);
        w.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        d.setCanceledOnTouchOutside(true);
        d.show();
    }

    private static void set(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (JSONException ignored) { } }

    /** Which of your lists it's in, and a new one. */
    static void lists(Activity a, JSONObject g) {
        JSONArray l = Store.lists(a);
        String[] n = new String[l.length()];
        boolean[] in = new boolean[l.length()];
        for (int i = 0; i < n.length; i++) { n[i] = l.optJSONObject(i).optString("name"); in[i] = Store.at(l.optJSONObject(i), g.optInt("id")) >= 0; }
        if (n.length == 0) { create(a, g); return; }
        Ui.show(Ui.dialog(a, "Añadir a una lista").setMultiChoiceItems(n, in, (d, i, on) -> in[i] = on)
                .setNeutralButton("Lista nueva", (d, i) -> create(a, g)).setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (d, x) -> {
                    for (int i = 0; i < n.length; i++) {
                        JSONObject o = l.optJSONObject(i);
                        int at = Store.at(o, g.optInt("id"));
                        if (in[i] && at < 0) { if (o.optJSONArray("games") == null) set(o, "games", new JSONArray()); o.optJSONArray("games").put(Store.basic(g)); }
                        else if (!in[i] && at >= 0) o.optJSONArray("games").remove(at);
                    }
                    Store.saveLists(a, l);
                    done(a);
                }));
    }

    static void create(Activity a, JSONObject g) {
        EditText e = Ui.field(a, "Nombre de la lista", "");
        e.setSingleLine();
        FrameLayout f = new FrameLayout(a);
        f.setPadding(Ui.dp(a, 24), Ui.dp(a, 12), Ui.dp(a, 24), 0);
        f.addView(e);
        Ui.show(Ui.dialog(a, "Lista nueva").setView(f).setNegativeButton("Cancelar", null).setPositiveButton("Crear", (d, i) -> {
            String name = e.getText().toString().trim();
            if (name.isEmpty()) return;
            JSONArray l = Store.lists(a);
            for (int k = 0; k < l.length(); k++) if (l.optJSONObject(k).optString("name").equalsIgnoreCase(name)) { Ui.notice(a, "Ya tienes una lista con ese nombre", null, null); return; }
            JSONObject o = new JSONObject();
            JSONArray gs = new JSONArray();
            if (g != null) gs.put(Store.basic(g));
            set(o, "name", name); set(o, "games", gs);
            l.put(o);
            Store.saveLists(a, l);
            done(a);
            Ui.notice(a, g == null ? "Lista creada" : "Añadido a «" + name + "»", null, null);
        }));
        e.requestFocus();
    }
}
