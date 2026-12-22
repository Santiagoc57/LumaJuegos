package com.lumacontrol.juegos;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.*;

/** Your games by state and console, and your lists. With «list» it shows one of them. */
public class LibraryActivity extends Screen implements Sheet.Changed, Selection.Many {
    static final String[] SORTS = {"Últimos cambios", "Nombre", "Tu nota", "Año", "Horas"};
    String list, status = "", find = "";
    String genre = "";
    int console, sort, seen = -1;
    boolean lists, typing;
    List<JSONObject> shown = new ArrayList<>();
    LinearLayout box, filters, body;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        list = getIntent().getStringExtra("list");
        if (getIntent().hasExtra("status")) status = getIntent().getStringExtra("status");
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        box = Ui.col(this);
        int p = Ui.dp(this, 16);
        box.setPadding(p, Ui.dp(this, 14), p, p);
        sv.addView(box);
        setContentView(list == null ? Ui.withNav(this, sv, 3) : sv);
        if (list != null) {
            LinearLayout bar = Ui.backBar(this, list);
            bar.addView(Ui.icon(this, R.drawable.ic_edit, "Cambiar el nombre", Ui.SOFT, v -> rename()));
            bar.addView(Ui.icon(this, R.drawable.ic_trash, "Borrar la lista", Ui.SOFT, v -> drop()));
            box.addView(bar);
        } else {
            LinearLayout bar = Ui.row(this);
            bar.addView(Ui.bold(this, "Mis juegos", 26), new LinearLayout.LayoutParams(0, -2, 1));
            bar.addView(Ui.icon(this, R.drawable.ic_search, "Buscar en mis juegos", Ui.FG, v -> { typing = !typing; if (!typing) find = ""; if (lists) { lists = false; pills(); } draw(); }));
            bar.addView(Ui.icon(this, R.drawable.ic_image, "Agregar varios juegos", Ui.FG, v -> startActivity(new Intent(this, PhotoActivity.class))));
            bar.addView(Ui.icon(this, R.drawable.ic_bell, "Avisos", Ui.FG, v -> startActivity(new Intent(this, NoticesActivity.class))));
            box.addView(bar);
            tabs = new FrameLayout(this);
            box.addView(tabs, Ui.lp(this, -1, -2, 0, 12, 0, 0));
            pills();
        }
        filters = Ui.col(this);
        box.addView(filters);
        body = Ui.col(this);
        box.addView(body);
        draw();
    }

    FrameLayout tabs;

    /** All, each state and your lists. */
    void pills() {
        tabs.removeAllViews();
        int n = Store.STATUS.length;
        String[] names = new String[n + 2];
        int[] icons = new int[n + 2], tint = new int[n + 2];
        names[0] = "Todos"; icons[0] = R.drawable.ic_grid; tint[0] = Ui.SOFT;
        for (int i = 0; i < n; i++) { names[i + 1] = Store.STATUS[i]; icons[i + 1] = Sheet.ICON[i]; tint[i + 1] = Store.COLOR[i]; }
        names[n + 1] = "Listas"; icons[n + 1] = R.drawable.ic_list; tint[n + 1] = Ui.SOFT;
        tabs.addView(Ui.pills(this, names, icons, tint, i -> i == n + 1 ? lists : !lists && (i == 0 ? status.isEmpty() : names[i].equals(status)), i -> { picks.clear(); lists = i == n + 1; status = i == 0 || lists ? "" : names[i]; draw(); }));
    }

    @Override public List<JSONObject> visible() { return shown; }

    @Override public String listName() { return list; }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.hasExtra("status")) { status = i.getStringExtra("status"); lists = false; setIntent(i); pills(); draw(); }
    }

    @Override protected void onResume() { super.onResume(); if (seen != Store.changes) draw(); }

    @Override public void changed() { draw(); }

    List<JSONObject> source() {
        if (list == null) { List<JSONObject> l = Store.all(this); l.removeIf(g -> g.optString("status").isEmpty()); return l; }
        List<JSONObject> l = new ArrayList<>();
        JSONArray a = Store.lists(this);
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optString("name").equals(list)) {
            JSONArray g = a.optJSONObject(i).optJSONArray("games");
            for (int k = 0; g != null && k < g.length(); k++) { JSONObject me = Store.find(this, g.optJSONObject(k).optInt("id")); l.add(me == null ? g.optJSONObject(k) : me); }
        }
        return l;
    }

    void draw() {
        seen = Store.changes;
        filters.removeAllViews();
        if (lists) { lists(); return; }
        List<JSONObject> all = source();
        boolean there = console == 0, kind = genre.isEmpty();
        for (JSONObject g : all) { there |= g.optInt("platform") == console; kind |= has(g, genre); }
        if (!there) console = 0;
        if (!kind) genre = "";
        if (list == null ? typing : all.size() > 8) {
            EditText q = Ui.field(this, "Buscar en " + (list == null ? "mis juegos" : "la lista"), find);
            q.setSingleLine();
            q.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
                @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
                @Override public void afterTextChanged(Editable s) { find = s.toString(); show(); }
            });
            filters.addView(q, Ui.lp(this, -1, -2, 0, 12, 0, 0));
            if (typing && find.isEmpty()) { q.requestFocus(); q.postDelayed(() -> ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(q, 0), 150); }
        }
        show();
    }

    void show() {
        body.removeAllViews();
        List<JSONObject> l = source();
        boolean none = l.isEmpty();
        String f = Igdb.norm(find);
        l.removeIf(g -> list == null && !status.isEmpty() && !g.optString("status").equals(status) || console > 0 && g.optInt("platform") != console || !genre.isEmpty() && !has(g, genre) || !Igdb.norm(g.optString("title")).contains(f));
        if (none) {
            body.addView(Ui.text(this, list == null ? "Todavía no tienes juegos. Búscalos o tómale una foto a tu repisa." : "Esta lista está vacía. Mantén pulsada una carátula y toca el ícono de lista.", 15, Ui.SOFT), Ui.lp(this, -1, -2, 0, 24, 0, 16));
            if (list == null) body.addView(Ui.button(this, "Agregar con una foto", true, v -> startActivity(new Intent(this, PhotoActivity.class))));
            return;
        }
        Comparator<JSONObject> by = sort == 1 ? Comparator.comparing(g -> Igdb.norm(g.optString("title"))) : sort == 2 ? Comparator.comparingDouble(g -> -g.optDouble("score", 0))
                : sort == 3 ? Comparator.comparing((JSONObject g) -> g.optString("date")).reversed() : sort == 4 ? Comparator.comparingDouble(g -> -g.optDouble("hours", 0)) : list == null ? Comparator.comparing((JSONObject g) -> g.optString("updated")).reversed() : null;
        if (by != null) l.sort(by);
        shown = l;
        LinearLayout h = Ui.row(this);
        h.addView(Ui.text(this, l.size() + (l.size() == 1 ? " juego" : " juegos"), 14, Ui.SOFT), new LinearLayout.LayoutParams(0, -2, 1));
        TextView s = Ui.text(this, SORTS[sort] + " ↓", 14, Ui.LIVE);
        s.setGravity(Gravity.CENTER_VERTICAL);
        s.setMinHeight(Ui.dp(this, 44));
        s.setOnClickListener(v -> Ui.show(Ui.dialog(this, "Ordenar por").setSingleChoiceItems(SORTS, sort, (d, i) -> { sort = i; d.dismiss(); show(); })));
        h.addView(s);
        h.addView(Ui.icon(this, R.drawable.ic_filter, "Filtrar", console > 0 || !genre.isEmpty() ? Ui.LIVE : Ui.SOFT, v -> filter()));
        body.addView(h, Ui.lp(this, -1, -2, 0, 6, 0, 6));
        GridLayout g = new GridLayout(this);
        g.setColumnCount(3);
        Ui.fill(this, g, l);
        body.addView(g);
    }

    static boolean has(JSONObject g, String genre) { JSONArray a = g.optJSONArray("genres"); for (int i = 0; a != null && i < a.length(); i++) if (a.optString(i).equals(genre)) return true; return false; }

    /** Console and genre, only the ones you have. */
    void filter() {
        android.app.Dialog d = new android.app.Dialog(this, android.R.style.Theme_Material_NoActionBar);
        LinearLayout c = Ui.col(this);
        int p = Ui.dp(this, 16);
        c.setPadding(p, p, p, Ui.dp(this, 22));
        LinearLayout h = Ui.row(this);
        h.addView(Ui.bold(this, "Filtrar", 20), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(Ui.icon(this, R.drawable.ic_close, "Cerrar", Ui.SOFT, v -> d.dismiss()));
        c.addView(h);
        List<JSONObject> all = source();
        List<Integer> on = new ArrayList<>(Arrays.asList(0));
        List<String> cn = new ArrayList<>(Arrays.asList("Todas"));
        for (Object[] x : Consoles.ALL) { int n = 0; for (JSONObject g : all) if (g.optInt("platform") == (int) x[0]) n++; if (n > 0) { on.add((int) x[0]); cn.add(x[1] + " " + n); } }
        Map<String, Integer> count = new HashMap<>();
        for (JSONObject g : all) { JSONArray a = g.optJSONArray("genres"); for (int i = 0; a != null && i < a.length(); i++) count.merge(a.optString(i), 1, Integer::sum); }
        List<String> gen = new ArrayList<>(count.keySet());
        gen.sort((x, y) -> count.get(y) - count.get(x));
        gen.add(0, "Todos");
        c.addView(Ui.text(this, "Consola", 14, Ui.SOFT), Ui.lp(this, -1, -2, 0, 12, 0, 8));
        c.addView(wrap(cn, i -> on.get(i) == console, i -> { console = on.get(i); show(); }));
        c.addView(Ui.text(this, "Género", 14, Ui.SOFT), Ui.lp(this, -1, -2, 0, 14, 0, 8));
        c.addView(wrap(gen, i -> i == 0 ? genre.isEmpty() : gen.get(i).equals(genre), i -> { genre = i == 0 ? "" : gen.get(i); show(); }));
        c.addView(Ui.button(this, "Listo", true, v -> d.dismiss()), Ui.lp(this, -1, -2, 0, 14, 0, 0));
        Sheet.bottom(this, d, c);
    }

    /** Chips in as many lines as they need. */
    View wrap(List<String> names, java.util.function.IntPredicate on, java.util.function.IntConsumer go) {
        LinearLayout out = Ui.col(this), line = null;
        List<TextView> all = new ArrayList<>();
        int room = 0, width = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 32);
        Runnable paint = () -> { for (int i = 0; i < all.size(); i++) { boolean me = on.test(i); all.get(i).setBackground(me ? Ui.round(Ui.DEEP, Ui.dp(this, 19)) : Ui.outline(this, 19)); all.get(i).setTextColor(me ? 0xFFFFFFFF : Ui.SOFT); all.get(i).setSelected(me); } };
        for (int i = 0; i < names.size(); i++) {
            int k = i;
            TextView t = Ui.text(this, names.get(i), 14, Ui.SOFT);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(this, 13), 0, Ui.dp(this, 13), 0);
            t.setOnClickListener(v -> { go.accept(k); paint.run(); });
            t.measure(0, 0);
            int w = t.getMeasuredWidth() + Ui.dp(this, 7);
            if (line == null || room < w) { line = new LinearLayout(this); out.addView(line, Ui.lp(this, -1, -2, 0, 0, 0, 7)); room = width; }
            room -= w;
            line.addView(t, Ui.lp(this, -2, 38, 0, 0, 7, 0));
            all.add(t);
        }
        paint.run();
        return out;
    }

    void lists() {
        body.removeAllViews();
        JSONArray a = Store.lists(this);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            JSONArray g = o.optJSONArray("games");
            int n = g == null ? 0 : g.length();
            LinearLayout c = Ui.row(this);
            c.setBackground(Ui.round(Ui.CARD, Ui.dp(this, 16)));
            int p = Ui.dp(this, 12);
            c.setPadding(p, p, p, p);
            LinearLayout t = Ui.col(this);
            t.addView(Ui.one(Ui.bold(this, o.optString("name"), 16)));
            t.addView(Ui.text(this, n + (n == 1 ? " juego" : " juegos"), 13, Ui.DIM));
            c.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            for (int k = 0; k < Math.min(3, n); k++) { ImageView iv = Ui.pic(this, 6); Ui.cover(iv, Store.poster(this, g.optJSONObject(k)), "cover_big", Ui.dp(this, 118)); c.addView(iv, Ui.lp(this, 45, 60, 6, 0, 0, 0)); }
            c.setMinimumHeight(Ui.dp(this, 84));
            c.setOnClickListener(v -> startActivity(new Intent(this, ListActivity.class).putExtra("list", o.optString("name"))));
            body.addView(c, Ui.lp(this, -1, -2, 0, 12, 0, 0));
        }
        if (a.length() == 0) body.addView(Ui.text(this, "Crea listas a tu gusto: para jugar en pareja, los de la infancia, los que prestaste…", 15, Ui.SOFT), Ui.lp(this, -1, -2, 0, 24, 0, 0));
        body.addView(Ui.button(this, "Lista nueva", a.length() == 0, v -> Sheet.create(this, null)), Ui.lp(this, -1, -2, 0, 16, 0, 0));
    }

    int index(JSONArray a) { for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optString("name").equals(list)) return i; return -1; }

    void rename() {
        EditText e = Ui.field(this, "Nombre", list);
        e.setSingleLine();
        FrameLayout f = new FrameLayout(this);
        f.setPadding(Ui.dp(this, 24), Ui.dp(this, 12), Ui.dp(this, 24), 0);
        f.addView(e);
        Ui.show(Ui.dialog(this, "Cambiar el nombre").setView(f).setNegativeButton("Cancelar", null).setPositiveButton("Guardar", (d, i) -> {
            String n = e.getText().toString().trim();
            JSONArray a = Store.lists(this);
            int at = index(a);
            if (n.isEmpty() || at < 0 || n.equals(list)) return;
            for (int k = 0; k < a.length(); k++) if (k != at && a.optJSONObject(k).optString("name").equalsIgnoreCase(n)) { Ui.notice(this, "Ya tienes una lista con ese nombre", null, null); return; }
            try { a.getJSONObject(at).put("name", n); } catch (JSONException x) { return; }
            Store.saveLists(this, a);
            getIntent().putExtra("list", n);
            recreate();
        }));
    }

    void drop() {
        Ui.show(Ui.dialog(this, "¿Borrar «" + list + "»?").setMessage("Se borra la lista. Los juegos siguen en Mis juegos.").setNegativeButton("Cancelar", null).setPositiveButton("Borrar", (d, i) -> {
            JSONArray a = Store.lists(this);
            int at = index(a);
            if (at >= 0) a.remove(at);
            Store.saveLists(this, a);
            finish();
        }));
    }
}
