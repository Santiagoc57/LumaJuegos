package com.lumacontrol.juegos;

import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

/** Every time you started, finished, paused or dropped a game, by month. Long-press an entry to remove it. */
public class DiaryActivity extends Screen {
    static final String[] MONTH = {"Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"};
    LinearLayout box;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        box = Ui.col(this);
        int p = Ui.dp(this, 16);
        box.setPadding(p, Ui.dp(this, 14), p, Ui.dp(this, 40));
        sv.addView(box);
        setContentView(sv);
    }

    @Override protected void onResume() { super.onResume(); draw(); }

    void draw() {
        box.removeAllViews();
        box.addView(Ui.backBar(this, "Diario"));
        JSONArray d = Store.diary(this);
        List<JSONObject> l = new ArrayList<>();
        for (int i = d.length() - 1; i >= 0; i--) l.add(d.optJSONObject(i));
        l.sort((x, y) -> y.optString("date").compareTo(x.optString("date")));
        if (l.isEmpty()) box.addView(Ui.text(this, "Aquí queda cada juego que empieces, completes o dejes, con su fecha y tu nota.", 15, Ui.SOFT), Ui.lp(this, -1, -2, 0, 24, 0, 0));
        String month = "";
        for (JSONObject e : l) {
            String date = e.optString("date");
            if (!date.startsWith(month) || month.isEmpty()) { month = date.substring(0, 7); box.addView(Ui.mono(this, MONTH[Integer.parseInt(month.substring(5)) - 1] + " " + month.substring(0, 4)), Ui.lp(this, -1, -2, 0, 24, 0, 6)); }
            LinearLayout r = Ui.row(this);
            r.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
            TextView day = Ui.bold(this, String.valueOf(Integer.parseInt(date.substring(8))), 20);
            r.addView(day, new LinearLayout.LayoutParams(Ui.dp(this, 38), -2));
            ImageView iv = Ui.pic(this, 6);
            Ui.cover(iv, Store.poster(this, e), "cover_big", Ui.dp(this, 118));
            r.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 64)));
            LinearLayout t = Ui.col(this);
            t.setPadding(Ui.dp(this, 12), 0, 0, 0);
            t.addView(Ui.one(Ui.bold(this, e.optString("title"), 16)));
            TextView st = Ui.text(this, Store.state(Store.today(e).optString("status")) + (e.optInt("platform") > 0 ? " · " + Consoles.name(e.optInt("platform")) : "") + (e.optDouble("hours", 0) > 0 ? " · " + Ui.num(e.optDouble("hours")) + " h" : ""), 13, Ui.color(e.optString("status")));
            t.addView(st);
            if (!e.optString("review").isEmpty()) { TextView n = Ui.text(this, e.optString("review"), 13, Ui.SOFT); n.setMaxLines(2); t.addView(n); }
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            if (e.optDouble("score", 0) > 0) { TextView s = Ui.bold(this, "★ " + Ui.num(e.optDouble("score")), 15); s.setTextColor(Ui.GOLD); r.addView(s); }
            r.setOnClickListener(v -> { JSONObject g = Store.find(this, e.optInt("id")); Ui.open(this, g == null ? e : g); });
            r.setOnLongClickListener(v -> { Ui.show(Ui.dialog(this, "¿Quitar del diario?").setMessage(e.optString("title") + " sigue en Mis juegos.").setNegativeButton("Cancelar", null).setPositiveButton("Quitar", (x, i) -> { Store.unlog(this, e.optInt("id"), date); draw(); })); return true; });
            box.addView(r);
        }
    }
}
