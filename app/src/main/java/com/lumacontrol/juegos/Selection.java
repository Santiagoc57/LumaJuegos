package com.lumacontrol.juegos;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.util.*;

/** Keep a cover pressed to start picking several; a bar offers what to do with them all. */
final class Selection {
    /** A screen that can say everything it shows, for «Todos», and which of your lists it is. */
    interface Many { List<JSONObject> visible(); String listName(); }

    final Activity a;
    final Map<Integer, JSONObject> picked = new LinkedHashMap<>();
    LinearLayout bar;
    TextView count;

    Selection(Activity a) { this.a = a; }

    static Selection of(android.content.Context c) { return c instanceof Screen ? ((Screen) c).picks : null; }

    boolean active() { return !picked.isEmpty(); }

    boolean has(int id) { return picked.containsKey(id); }

    void toggle(JSONObject g) {
        int id = g.optInt("id");
        if (picked.remove(id) == null) picked.put(id, g);
        show();
    }

    void clear() { picked.clear(); show(); }

    void show() {
        FrameLayout root = a.findViewById(android.R.id.content);
        Ui.redecorate(root);
        if (picked.isEmpty()) { if (bar != null) { root.removeView(bar); bar = null; } return; }
        if (bar == null) {
            View old = root.findViewWithTag("notice");
            if (old != null) root.removeView(old);
            bar = Ui.col(a);
            bar.setClickable(true);
            bar.setBackground(Ui.round(0xFF2A2139, Ui.dp(a, 22)));
            bar.setElevation(Ui.dp(a, 16));
            bar.setPadding(Ui.dp(a, 16), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 12));
            LinearLayout top = Ui.row(a);
            count = Ui.bold(a, "", 16);
            top.addView(count, new LinearLayout.LayoutParams(0, -2, 1));
            if (a instanceof Many) top.addView(link("Todos", () -> { for (JSONObject g : ((Many) a).visible()) picked.put(g.optInt("id"), g); show(); }));
            top.addView(link("Cancelar", this::clear));
            bar.addView(top);
            LinearLayout acts = new LinearLayout(a);
            for (int i : new int[]{2, 1, 0, 3}) act(acts, Sheet.ICON[i], Store.STATUS[i], Store.COLOR[i], () -> mark(Store.STATUS[i]));
            act(acts, R.drawable.ic_list, "Añadir a una lista", Ui.FG, this::toList);
            act(acts, R.drawable.ic_trash, "Quitar", 0xFFF87171, this::remove);
            bar.addView(acts, Ui.lp(a, -1, -2, -8, 4, 0, 0));
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            lp.setMargins(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 14));
            root.addView(bar, lp);
        }
        count.setText(picked.size() + (picked.size() == 1 ? " seleccionado" : " seleccionados"));
    }

    private TextView link(String s, Runnable go) {
        TextView t = Ui.bold(a, s, 14);
        t.setTextColor(Ui.LIVE);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Ui.dp(a, 44));
        t.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 10), 0);
        t.setOnClickListener(v -> go.run());
        return t;
    }

    private void act(LinearLayout to, int icon, String name, int color, Runnable go) {
        ImageView b = Ui.icon(a, icon, name, color, v -> go.run());
        int p = Ui.dp(a, 12);
        b.setPadding(p, p, p, p);
        b.setBackground(Ui.outline(a, 23));
        b.setTooltipText(name);
        LinearLayout slot = new LinearLayout(a);
        slot.setGravity(Gravity.CENTER);
        slot.addView(b, new LinearLayout.LayoutParams(Ui.dp(a, 46), Ui.dp(a, 46)));
        to.addView(slot, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private List<JSONObject> take() { List<JSONObject> l = new ArrayList<>(picked.values()); clear(); return l; }

    private static String many(int n) { return n == 1 ? "1 juego" : n + " juegos"; }

    private void after(String what, Runnable undo) {
        Sheet.done(a);
        Ui.redecorate(a.findViewById(android.R.id.content));
        Ui.notice(a, what, undo == null ? null : "Deshacer", undo == null ? null : () -> { undo.run(); Sheet.done(a); Ui.redecorate(a.findViewById(android.R.id.content)); });
    }

    void mark(String status) {
        List<JSONObject> l = take();
        Runnable undo = Store.undo(a, l);
        Store.mark(a, l, status);
        after(many(l.size()) + ": " + status, undo);
    }

    void toList() {
        org.json.JSONArray ls = Store.lists(a);
        List<String> n = new ArrayList<>();
        for (int i = 0; i < ls.length(); i++) n.add(ls.optJSONObject(i).optString("name"));
        n.add("Lista nueva…");
        Ui.show(Ui.dialog(a, "Añadir a una lista").setItems(n.toArray(new String[0]), (d, i) -> { if (i == n.size() - 1) name(); else put(n.get(i)); }));
    }

    private void put(String list) {
        List<JSONObject> l = take();
        Store.enlist(a, Collections.singletonMap(list, l));
        after(many(l.size()) + " en «" + list + "»", null);
    }

    private void name() {
        EditText e = Ui.field(a, "Nombre de la lista", "");
        e.setSingleLine();
        FrameLayout f = new FrameLayout(a);
        f.setPadding(Ui.dp(a, 24), Ui.dp(a, 12), Ui.dp(a, 24), 0);
        f.addView(e);
        Ui.show(Ui.dialog(a, "Lista nueva").setView(f).setNegativeButton("Cancelar", null).setPositiveButton("Crear", (d, i) -> { String s = e.getText().toString().trim(); if (!s.isEmpty()) put(s); }));
    }

    void remove() {
        String list = a instanceof Many ? ((Many) a).listName() : null;
        if (list == null) { drop(null); return; }
        Ui.show(Ui.dialog(a, "Quitar " + many(picked.size())).setItems(new String[]{"De la lista «" + list + "»", "De mis juegos"}, (d, i) -> drop(i == 0 ? list : null)));
    }

    private void drop(String list) {
        List<JSONObject> l = take();
        if (list != null) {
            org.json.JSONArray was = Store.lists(a);
            Store.unlist(a, list, l);
            after(many(l.size()) + " fuera de la lista", () -> Store.saveLists(a, was));
            return;
        }
        Runnable undo = Store.undo(a, l);
        Store.removeAll(a, l);
        after(many(l.size()) + (l.size() == 1 ? " quitado" : " quitados") + " de tus juegos", undo);
    }
}
