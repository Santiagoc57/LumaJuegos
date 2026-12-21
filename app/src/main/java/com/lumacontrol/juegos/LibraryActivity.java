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
public class LibraryActivity extends Activity implements Sheet.Changed {
    static final String[] SORTS = {"Últimos cambios", "Nombre", "Tu nota", "Año", "Horas"};
    String list, status = "", find = "";
    int console, sort, seen = -1;
    boolean lists;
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
            bar.addView(Ui.icon(this, R.drawable.ic_image, "Agregar varios juegos", Ui.FG, v -> startActivity(new Intent(this, PhotoActivity.class))));
            bar.addView(Ui.icon(this, R.drawable.ic_plus, "Agregar un juego", Ui.FG, v -> { if (lists) Sheet.create(this, null); else startActivity(new Intent(this, SearchActivity.class).putExtra("type", true).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); }));
            box.addView(bar);
            box.addView(Ui.chips(this, new String[]{"Juegos", "Listas"}, i -> lists == (i == 1), i -> { lists = i == 1; draw(); }), Ui.lp(this, -1, -2, 0, 12, 0, 0));
        }
        filters = Ui.col(this);
        box.addView(filters);
        body = Ui.col(this);
        box.addView(body);
        draw();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.hasExtra("status")) { status = i.getStringExtra("status"); lists = false; setIntent(i); recreate(); }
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
        if (list == null && !all.isEmpty()) {
            List<String> st = new ArrayList<>(), names = new ArrayList<>();
            st.add("");
            names.add("Todos " + all.size());
            for (String s : Store.STATUS) { int n = 0; for (JSONObject g : all) if (g.optString("status").equals(s)) n++; if (n > 0) { st.add(s); names.add(s + " " + n); } }
            if (!st.contains(status)) status = "";
            filters.addView(Ui.chips(this, names.toArray(new String[0]), i -> st.get(i).equals(status), i -> { status = st.get(i); show(); }), Ui.lp(this, -1, -2, 0, 14, 0, 0));
            List<Integer> on = new ArrayList<>();
            List<String> cn = new ArrayList<>();
            on.add(0);
            cn.add("Todas");
            for (Object[] c : Consoles.ALL) for (JSONObject g : all) if (g.optInt("platform") == (int) c[0]) { on.add((int) c[0]); cn.add((String) c[1]); break; }
            if (!on.contains(console)) console = 0;
            if (on.size() > 2) filters.addView(Ui.chips(this, cn.toArray(new String[0]), i -> on.get(i) == console, i -> { console = on.get(i); show(); }), Ui.lp(this, -1, -2, 0, 8, 0, 0));
        }
        if (all.size() > 8) {
            EditText q = Ui.field(this, "Buscar en " + (list == null ? "mis juegos" : "la lista"), find);
            q.setSingleLine();
            q.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
                @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
                @Override public void afterTextChanged(Editable s) { find = s.toString(); show(); }
            });
            filters.addView(q, Ui.lp(this, -1, -2, 0, 12, 0, 0));
        }
        show();
    }

    void show() {
        body.removeAllViews();
        List<JSONObject> l = source();
        boolean none = l.isEmpty();
        String f = Igdb.norm(find);
        l.removeIf(g -> list == null && !status.isEmpty() && !g.optString("status").equals(status) || console > 0 && g.optInt("platform") != console || !Igdb.norm(g.optString("title")).contains(f));
        if (none) {
            body.addView(Ui.text(this, list == null ? "Todavía no tienes juegos. Búscalos o tómale una foto a tu repisa." : "Esta lista está vacía. En un juego, toca «Nota y detalles» y luego «Añadir a una lista».", 15, Ui.SOFT), Ui.lp(this, -1, -2, 0, 24, 0, 16));
            if (list == null) body.addView(Ui.button(this, "Agregar con una foto", true, v -> startActivity(new Intent(this, PhotoActivity.class))));
            return;
        }
        Comparator<JSONObject> by = sort == 1 ? Comparator.comparing(g -> Igdb.norm(g.optString("title"))) : sort == 2 ? Comparator.comparingDouble(g -> -g.optDouble("score", 0))
                : sort == 3 ? Comparator.comparing((JSONObject g) -> g.optString("date")).reversed() : sort == 4 ? Comparator.comparingDouble(g -> -g.optDouble("hours", 0)) : list == null ? Comparator.comparing((JSONObject g) -> g.optString("updated")).reversed() : null;
        if (by != null) l.sort(by);
        LinearLayout h = Ui.row(this);
        h.addView(Ui.text(this, l.size() + (l.size() == 1 ? " juego" : " juegos"), 14, Ui.SOFT), new LinearLayout.LayoutParams(0, -2, 1));
        TextView s = Ui.text(this, SORTS[sort] + " ↓", 14, Ui.LIVE);
        s.setGravity(Gravity.CENTER_VERTICAL);
        s.setMinHeight(Ui.dp(this, 44));
        s.setOnClickListener(v -> Ui.show(Ui.dialog(this, "Ordenar por").setSingleChoiceItems(SORTS, sort, (d, i) -> { sort = i; d.dismiss(); show(); })));
        h.addView(s);
        body.addView(h, Ui.lp(this, -1, -2, 0, 6, 0, 6));
        GridLayout g = new GridLayout(this);
        g.setColumnCount(3);
        Ui.fill(this, g, l);
        body.addView(g);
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
            for (int k = 0; k < Math.min(3, n); k++) { ImageView iv = Ui.pic(this, 6); Ui.cover(iv, g.optJSONObject(k).optString("poster"), "cover_big", Ui.dp(this, 118)); c.addView(iv, Ui.lp(this, 45, 60, 6, 0, 0, 0)); }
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
