package com.lumacontrol.juegos;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.*;
import org.json.JSONObject;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** What you'll be told and when, and what kinds you want. */
public class NoticesActivity extends Screen implements Sheet.Changed {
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

    @Override protected void onResume() { super.onResume(); Remind.sync(this); changed(); }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) { changed(); }

    @Override public void changed() {
        box.removeAllViews();
        box.addView(Ui.backBar(this, "Avisos"));
        if (!Remind.allowed(this)) {
            box.addView(Ui.text(this, "Android todavía no deja que Luma Juegos te avise.", 15, Ui.SOFT), Ui.lp(this, -1, -2, 0, 18, 0, 10));
            box.addView(Ui.button(this, "Permitir avisos", true, v -> {
                // refused twice, Android no longer asks: its own page is the way
                if (Store.p(this).getBoolean("asked", false) && !shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS)) startActivity(new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName()));
                else { Store.p(this).edit().putBoolean("asked", true).apply(); Remind.permission(this); }
            }));
        }
        box.addView(Ui.mono(this, "Próximos"), Ui.lp(this, -1, -2, 0, 24, 0, 4));
        List<JSONObject> l = Remind.all(this);
        if (l.isEmpty()) box.addView(Ui.text(this, "No hay ninguno. En un juego, toca + y luego «Avisarme».", 15, Ui.SOFT), Ui.lp(this, -1, -2, 0, 6, 0, 0));
        for (JSONObject x : l) {
            JSONObject g = x.optJSONObject("game");
            LocalDateTime at = Remind.at(x);
            LinearLayout r = Ui.row(this);
            r.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
            ImageView iv = Ui.pic(this, 6);
            Ui.cover(iv, g.optString("poster"), "cover_big", Ui.dp(this, 118));
            r.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 64)));
            LinearLayout t = Ui.col(this);
            t.setPadding(Ui.dp(this, 12), 0, 0, 0);
            t.addView(Ui.one(Ui.bold(this, g.optString("title"), 16)));
            t.addView(Ui.text(this, (x.optString("kind").equals(Remind.RELEASE) ? "Estreno · " : x.optString("kind").equals(Remind.TIMER) ? "Partida en curso · " : "") + Ui.date(at.toLocalDate().toString()) + ", " + Remind.hour(at.toLocalTime()), 13, Ui.SOFT));
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            r.addView(Ui.icon(this, R.drawable.ic_close, "Quitar este aviso", Ui.SOFT, v -> { if (x.optString("kind").equals(Remind.RELEASE)) Remind.mute(this, g.optInt("id"), true); Remind.remove(this, x.optString("kind"), g.optInt("id")); changed(); }));
            r.setOnClickListener(v -> Ui.open(this, g));
            box.addView(r);
        }
        box.addView(Ui.mono(this, "Qué quieres saber"), Ui.lp(this, -1, -2, 0, 26, 0, 4));
        kind(Remind.RELEASE, "Estrenos", "El día que sale un juego de Quiero jugar");
        kind(Remind.MINE, "Recordatorios", "Los que pides en cada juego");
        kind(Remind.TIMER, "Partida en curso", "Si el cronómetro lleva " + Remind.LONG + " horas encendido");
        LinearLayout h = Ui.row(this);
        h.setMinimumHeight(Ui.dp(this, 60));
        h.addView(Ui.bold(this, "Hora de los avisos", 15), new LinearLayout.LayoutParams(0, -2, 1));
        LocalTime t = Remind.time(this);
        TextView v2 = Ui.bold(this, Remind.hour(t), 15);
        v2.setTextColor(Ui.LIVE);
        h.addView(v2);
        h.setOnClickListener(v -> new TimePickerDialog(this, (w, hh, mm) -> { Store.put(this, "remind_time", LocalTime.of(hh, mm).toString()); Remind.sync(this); changed(); }, t.getHour(), t.getMinute(), false).show());
        box.addView(h);
    }

    void kind(String k, String name, String sub) {
        LinearLayout r = Ui.row(this);
        r.setMinimumHeight(Ui.dp(this, 64));
        LinearLayout t = Ui.col(this);
        t.addView(Ui.bold(this, name, 15));
        t.addView(Ui.text(this, sub, 13, Ui.DIM));
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(this);
        s.setChecked(Remind.on(this, k));
        s.setContentDescription(name);
        s.setOnCheckedChangeListener((v, on) -> { Store.p(this).edit().putBoolean("n_" + k, on).apply(); Remind.sync(this); if (on) Remind.permission(this); box.post(this::changed); });
        r.addView(s);
        box.addView(r);
    }
}
