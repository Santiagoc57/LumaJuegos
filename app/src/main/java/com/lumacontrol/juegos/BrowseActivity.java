package com.lumacontrol.juegos;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.JSONObject;
import java.util.*;

/** The search, and the «Ver todo» of each row of the home screen, filtered by console. */
public class BrowseActivity extends Screen implements Sheet.Changed {
    String section;
    EditText q;
    LinearLayout explore;
    TextView count;
    GridLayout grid;
    final List<Integer> ids = new ArrayList<>();
    int pick, gen, offset, seen;
    boolean busy, end;
    final Runnable later = this::load;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        section = getIntent().getStringExtra("section");
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout box = Ui.col(this);
        int p = Ui.dp(this, 16);
        box.setPadding(p, Ui.dp(this, 14), p, p);
        sv.addView(box);
        if (section == null) {
            LinearLayout bar = Ui.row(this);
            q = Ui.field(this, "Nombre del juego", "");
            q.setSingleLine();
            q.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
            q.setBackground(Ui.outline(this, 24));
            q.setPadding(p, 0, p, 0);
            q.setOnEditorActionListener((v, i, e) -> { hide(); Ui.H.removeCallbacks(later); load(); return true; });
            q.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
                @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
                @Override public void afterTextChanged(Editable s) { Ui.H.removeCallbacks(later); Ui.H.postDelayed(later, 450); }
            });
            LinearLayout.LayoutParams ql = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1);
            bar.addView(q, ql);
            bar.addView(Ui.icon(this, R.drawable.ic_image, "Agregar varios juegos", Ui.SOFT, v -> startActivity(new Intent(this, PhotoActivity.class))));
            box.addView(bar);
            explore = Ui.col(this);
            box.addView(explore);
            explore();
        } else box.addView(Ui.backBar(this, getIntent().getStringExtra("name")));

        List<String> names = new ArrayList<>();
        names.add("Todas");
        ids.add(0);
        for (int id : section == null ? Consoles.mine(this) : Consoles.mine(this, "classic".equals(section))) { ids.add(id); names.add(Consoles.name(id)); }
        box.addView(Ui.chips(this, names.toArray(new String[0]), i -> i == pick, i -> { pick = i; load(); }), Ui.lp(this, -1, -2, 0, 14, 0, 0));
        count = Ui.text(this, "", 14, Ui.SOFT);
        box.addView(count, Ui.lp(this, -1, -2, 0, 16, 0, 0));
        grid = new GridLayout(this);
        grid.setColumnCount(3);
        box.addView(grid, Ui.lp(this, -1, -2, 0, 14, 0, 0));
        setContentView(section == null ? Ui.withNav(this, sv, 1) : sv);
        sv.getViewTreeObserver().addOnScrollChangedListener(() -> { if (!end && !busy && offset > 0 && sv.getScrollY() + sv.getHeight() * 2 > box.getHeight()) more(gen); });
        load();
        type(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); type(i); }

    /** Straight to writing when you came from the search bar. */
    void type(Intent i) {
        if (q == null || !i.getBooleanExtra("type", false)) return;
        i.removeExtra("type");
        q.postDelayed(() -> { q.requestFocus(); ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(q, 0); }, 250);
    }

    static final String[][] EXPLORE = {{"year", "Lo mejor del año"}, {"gems", "Joyas ocultas"}, {"classic", "Clásicos"}, {"coop", "Acompañado"}, {"short", "Cortos"}, {"g:12", "Rol"}, {"g:8", "Plataformas"}, {"g:31", "Aventura"}, {"g:32", "Indies"}, {"g:10", "Carreras"}, {"g:4", "Pelea"}, {"g:9", "Puzle"}, {"g:14", "Deportes"}};
    static final int[] TINT = {0xFF7C3AED, 0xFFDB2777, 0xFF2563EB, 0xFF0D9488, 0xFFEA580C};

    void explore() {
        explore.addView(Ui.mono(this, "Explorar"), Ui.lp(this, -1, -2, 0, 20, 0, 10));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout two = new LinearLayout(this), col = null;
        hs.addView(two);
        for (int i = 0; i < EXPLORE.length; i++) {
            String[] x = EXPLORE[i];
            if (i % 2 == 0) { col = Ui.col(this); two.addView(col, Ui.lp(this, 148, -2, 0, 0, 8, 0)); }
            TextView t = Ui.over(Ui.bold(this, x[1], 15));
            t.setGravity(android.view.Gravity.CENTER_VERTICAL);
            t.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 8), 0);
            int c = TINT[i % TINT.length];
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{c, (c & 0xFFFFFF) | (Ui.light ? 0xD9000000 : 0x55000000)});
            g.setCornerRadius(Ui.dp(this, 14));
            t.setBackground(g);
            t.setOnClickListener(v -> startActivity(new Intent(this, BrowseActivity.class).putExtra("section", x[0]).putExtra("name", x[1])));
            col.addView(t, Ui.lp(this, -1, 52, 0, 0, 0, 8));
        }
        explore.addView(hs);
    }

    void hide() { ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(q.getWindowToken(), 0); }

    @Override protected void onResume() { super.onResume(); if (seen != Store.changes) changed(); }

    @Override public void changed() { seen = Store.changes; Ui.redecorate(grid); }

    void load() {
        gen++;
        offset = 0;
        end = false;
        grid.removeAllViews();
        count.setText("Cargando…");
        more(gen);
    }

    void more(int my) {
        busy = true;
        String text = q == null ? "" : q.getText().toString().trim();
        if (explore != null) explore.setVisibility(text.length() > 1 ? View.GONE : View.VISIBLE);
        String what = section != null ? section : "pop";
        List<Integer> on = pick > 0 ? Collections.singletonList(ids.get(pick)) : text.isEmpty() ? ("pop".equals(what) ? Consoles.mine(this, false) : ids.subList(1, ids.size())) : null;
        int from = offset;
        Ui.WORK.submit(() -> {
            List<JSONObject> l = new ArrayList<>();
            String err = "";
            try { l = text.length() > 1 ? Igdb.search(getApplicationContext(), text, on) : Igdb.section(getApplicationContext(), what, on, 60, from); } catch (Exception e) { err = Ui.error(e); }
            List<JSONObject> got = l;
            String bad = err;
            Ui.H.post(() -> {
                if (my != gen || isDestroyed()) return;
                busy = false;
                offset = from + 60;
                end = text.length() > 1 || got.size() < 60;
                                Ui.fill(this, grid, got);
                int n = grid.getChildCount();
                count.setText(!bad.isEmpty() ? bad : n == 0 ? "No encontré juegos" + (pick > 0 ? " en " + Consoles.name(ids.get(pick)) : "") : text.length() > 1 ? n + (n == 1 ? " juego" : " juegos") : section == null ? "Lo más jugado ahora" : "");
                count.setVisibility(count.getText().length() == 0 ? View.GONE : View.VISIBLE);
            });
        });
    }
}
