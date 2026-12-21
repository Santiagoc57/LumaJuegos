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

/** Your side of a game: state, score, console, hours, dates, copy, note and lists. Nothing is saved until «Guardar». */
final class Sheet {
    interface Changed { void changed(); }

    static void done(Activity a) { if (a instanceof Changed) ((Changed) a).changed(); }

    static void edit(Activity a, JSONObject g) {
        int id = g.optInt("id"), pad = Ui.dp(a, 20);
        JSONObject old = Store.find(a, id);
        String before = old == null ? null : old.toString();
        JSONObject s = new JSONObject();
        JSONObject me = old == null ? new JSONObject() : old;
        try {
            s.put("status", me.optString("status").isEmpty() ? Store.STATUS[0] : me.optString("status")).put("score", me.optDouble("score", 0)).put("hours", me.optDouble("hours", 0))
                    .put("platform", me.optInt("platform")).put("copy", me.optString("copy")).put("lent", me.optString("lent")).put("review", me.optString("review"))
                    .put("started", me.optString("started")).put("finished", me.optString("finished"));
            // the console: the one of yours it's on
            if (s.optInt("platform") == 0) for (int c : Consoles.mine(a)) if (Igdb.has(g, c)) { s.put("platform", c); break; }
        } catch (JSONException ignored) { }

        Dialog d = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
        LinearLayout box = Ui.col(a);
        box.setPadding(0, Ui.dp(a, 18), 0, Ui.dp(a, 24));
        LinearLayout head = Ui.row(a);
        head.setPadding(pad, 0, Ui.dp(a, 12), 0);
        TextView title = Ui.bold(a, g.optString("title"), 19);
        title.setMaxLines(2);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(Ui.icon(a, R.drawable.ic_close, "Cerrar", Ui.SOFT, v -> d.dismiss()));
        box.addView(head);

        label(box, "Estado");
        chips(box, Store.STATUS, i -> Store.STATUS[i].equals(s.optString("status")), i -> set(s, "status", Store.STATUS[i]));

        TextView sl = label(box, "");
        Runnable paint = () -> sl.setText(s.optDouble("score", 0) == 0 ? "Tu nota: sin nota" : "Tu nota: ★ " + Ui.num(s.optDouble("score")));
        paint.run();
        SeekBar bar = new SeekBar(a);
        bar.setMax(20);
        bar.setProgress((int) Math.round(s.optDouble("score", 0) * 2));
        bar.setContentDescription("Tu nota, de 0 a 10");
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) { set(s, "score", v / 2.0); paint.run(); }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        box.addView(bar, Ui.lp(a, -1, 40, 6, 0, 6, 0));

        // the consoles it came out on; yours first
        List<Integer> on = new ArrayList<>();
        for (int c : Consoles.mine(a)) if (Igdb.has(g, c)) on.add(c);
        for (Object[] c : Consoles.ALL) if (Igdb.has(g, (int) c[0]) && !on.contains((int) c[0])) on.add((int) c[0]);
        if (!on.isEmpty()) {
            label(box, "Lo juego en");
            String[] n = new String[on.size()];
            for (int i = 0; i < n.length; i++) n[i] = Consoles.name(on.get(i));
            chips(box, n, i -> s.optInt("platform") == on.get(i), i -> set(s, "platform", s.optInt("platform") == on.get(i) ? 0 : on.get(i)));
        }

        label(box, "Mi copia");
        String[] copies = {"Físico", "Digital", "Suscripción", "Emulador"};
        chips(box, copies, i -> copies[i].equals(s.optString("copy")), i -> set(s, "copy", copies[i].equals(s.optString("copy")) ? "" : copies[i]));

        LinearLayout two = new LinearLayout(a);
        two.setPadding(pad, Ui.dp(a, 16), pad, 0);
        EditText hours = Ui.field(a, "Horas jugadas", s.optDouble("hours", 0) == 0 ? "" : Ui.num(s.optDouble("hours")));
        hours.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText lent = Ui.field(a, "Prestado a…", s.optString("lent"));
        lent.setSingleLine();
        two.addView(hours, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams r = new LinearLayout.LayoutParams(0, -2, 1);
        r.leftMargin = Ui.dp(a, 10);
        two.addView(lent, r);
        box.addView(two);

        LinearLayout dates = new LinearLayout(a);
        dates.setPadding(pad, Ui.dp(a, 10), pad, 0);
        dates.addView(day(a, s, "started", "Empecé"), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams r2 = new LinearLayout.LayoutParams(0, -2, 1);
        r2.leftMargin = Ui.dp(a, 10);
        dates.addView(day(a, s, "finished", "Terminé"), r2);
        box.addView(dates);

        EditText review = Ui.field(a, "Qué te pareció", s.optString("review"));
        review.setMinLines(2);
        review.setGravity(Gravity.TOP);
        box.addView(review, Ui.lp(a, -1, -2, 20, 10, 20, 0));

        TextView lists = Ui.button(a, "Añadir a una lista", false, v -> lists(a, g));
        box.addView(lists, Ui.lp(a, -1, -2, 20, 14, 20, 0));
        TextView ok = Ui.button(a, "Guardar", true, v -> {
            double h = 0;
            try { h = Double.parseDouble(hours.getText().toString().replace(',', '.')); } catch (NumberFormatException ignored) { }
            set(s, "hours", h); set(s, "lent", lent.getText().toString().trim()); set(s, "review", review.getText().toString().trim());
            Store.save(a, g, s);
            d.dismiss();
            done(a);
            Ui.notice(a, "Guardado: " + s.optString("status"), null, null);
        });
        box.addView(ok, Ui.lp(a, -1, -2, 20, 10, 20, 0));
        if (before != null) {
            TextView out = Ui.text(a, "Quitar de mis juegos", 14, 0xFFF87171);
            out.setGravity(Gravity.CENTER);
            out.setMinHeight(Ui.dp(a, 48));
            out.setOnClickListener(v -> {
                Store.remove(a, id);
                d.dismiss();
                done(a);
                Ui.notice(a, "Quitado de tus juegos", "Deshacer", () -> { try { Store.putBack(a, new JSONObject(before)); done(a); } catch (JSONException ignored) { } });
            });
            box.addView(out);
        }

        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        d.setContentView(sv);
        Window w = d.getWindow();
        android.graphics.drawable.GradientDrawable bg = Ui.round(Ui.PANEL, 0);
        float q = Ui.dp(a, 26);
        bg.setCornerRadii(new float[]{q, q, q, q, 0, 0, 0, 0});
        w.setBackgroundDrawable(bg);
        w.setLayout(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        w.setGravity(Gravity.BOTTOM);
        w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setDimAmount(0.6f);
        w.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        d.show();
    }

    private static void set(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (JSONException ignored) { } }

    private static TextView label(LinearLayout box, String s) {
        TextView t = Ui.bold(box.getContext(), s, 14);
        t.setTextColor(Ui.SOFT);
        box.addView(t, Ui.lp(box.getContext(), -2, -2, 20, 18, 20, 8));
        return t;
    }

    private static void chips(LinearLayout box, String[] n, java.util.function.IntPredicate on, java.util.function.IntConsumer go) {
        HorizontalScrollView h = Ui.chips(box.getContext(), n, on, go);
        h.getChildAt(0).setPadding(Ui.dp(box.getContext(), 20), 0, Ui.dp(box.getContext(), 13), 0);
        box.addView(h);
    }

    /** A date you can pick; long-press to clear it. */
    private static TextView day(Activity a, JSONObject s, String key, String name) {
        TextView t = Ui.text(a, "", 14, Ui.SOFT);
        t.setBackground(Ui.outline(a, 14));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(Ui.dp(a, 48));
        t.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 10), 0);
        Runnable paint = () -> t.setText(name + (s.optString(key).isEmpty() ? "…" : ": " + Ui.date(s.optString(key))));
        paint.run();
        t.setOnClickListener(v -> {
            LocalDate d;
            try { d = LocalDate.parse(s.optString(key)); } catch (Exception e) { d = LocalDate.now(); }
            new DatePickerDialog(a, (p, y, m, dd) -> { set(s, key, LocalDate.of(y, m + 1, dd).toString()); paint.run(); }, d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth()).show();
        });
        t.setOnLongClickListener(v -> { set(s, key, ""); paint.run(); return true; });
        return t;
    }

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
