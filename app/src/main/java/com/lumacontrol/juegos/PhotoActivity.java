package com.lumacontrol.juegos;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.InputStream;
import java.util.*;

/** From photos of a shelf or of the console's screen to your library: the AI reads the titles and you confirm them. */
public class PhotoActivity extends Activity {
    LinearLayout box, out;
    TextView status, add, pick;
    final List<JSONObject> found = new ArrayList<>();
    final Set<Integer> off = new HashSet<>();
    String state = Store.STATUS[0];

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        box = Ui.col(this);
        int p = Ui.dp(this, 16);
        box.setPadding(p, Ui.dp(this, 14), p, Ui.dp(this, 40));
        sv.addView(box);
        setContentView(sv);
        box.addView(Ui.backBar(this, "Agregar con fotos"));
        status = Ui.text(this, "Elige fotos de tu repisa, de las cajas o de la biblioteca de la consola. Que se lean los títulos. Las fotos se envían a OpenAI con tu clave para reconocerlos.", 15, Ui.SOFT);
        box.addView(status, Ui.lp(this, -1, -2, 0, 18, 0, 14));
        boolean ok = Ai.ready(this) && Igdb.ready(this);
        if (!ok) status.setText("Para reconocer las fotos necesito tu clave de " + (Igdb.ready(this) ? "OpenAI" : Ai.ready(this) ? "IGDB" : "IGDB y la de OpenAI") + ". Ponla en Ajustes.");
        pick = Ui.button(this, ok ? "Elegir fotos" : "Abrir Ajustes", true, v -> { if (ok) choose(); else { startActivity(new Intent(this, SettingsActivity.class)); finish(); } });
        box.addView(pick);
        out = Ui.col(this);
        box.addView(out);
    }

    void choose() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try { startActivityForResult(i, 7); } catch (Exception e) { status.setText("No hay una app para elegir fotos."); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != 7 || res != RESULT_OK || data == null) return;
        List<Uri> l = new ArrayList<>();
        if (data.getClipData() != null) for (int i = 0; i < Math.min(8, data.getClipData().getItemCount()); i++) l.add(data.getClipData().getItemAt(i).getUri());
        else if (data.getData() != null) l.add(data.getData());
        if (l.isEmpty()) return;
        pick.setEnabled(false);
        pick.setAlpha(0.5f);
        Ui.WORK.submit(() -> {
            String err = "";
            List<String> lost = new ArrayList<>();
            for (int n = 0; n < l.size(); n++) {
                int k = n + 1;
                say("Leyendo la foto" + (l.size() > 1 ? " " + k + " de " + l.size() : "") + "…");
                try {
                    JSONArray a = Ai.games(getApplicationContext(), load(l.get(n)));
                    for (int i = 0; i < a.length(); i++) {
                        JSONObject x = a.getJSONObject(i);
                        say("Buscando " + x.optString("title") + "…");
                        int plat = Consoles.id(x.optString("platform"));
                        JSONObject g = Igdb.byName(getApplicationContext(), x.optString("title"), plat);
                        if (g == null) { lost.add(x.optString("title")); continue; }
                        if (plat > 0 && Igdb.has(g, plat)) g.put("platform", plat);
                        g.put("copy", x.optBoolean("physical", true) ? "Físico" : "Digital");
                        Ui.H.post(() -> { for (JSONObject o : found) if (o.optInt("id") == g.optInt("id")) return; found.add(g); if (Store.find(this, g.optInt("id")) != null) off.add(g.optInt("id")); });
                    }
                } catch (Exception e) { err = Ui.error(e); }
            }
            String bad = err;
            Ui.H.post(() -> {
                if (isDestroyed()) return;
                pick.setEnabled(true);
                pick.setAlpha(1f);
                pick.setText("Elegir más fotos");
                status.setText((found.isEmpty() ? "No reconocí ningún juego. Prueba con una foto más cerca y con buena luz." : "Quita los que no sean y toca Agregar.") + (lost.isEmpty() ? "" : "\nNo encontré: " + String.join(", ", lost) + ".") + (bad.isEmpty() ? "" : "\nNo se pudo leer todo: " + bad));
                draw();
            });
        });
    }

    void say(String s) { Ui.H.post(() -> status.setText(s)); }

    Bitmap load(Uri u) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(in, null, o); }
        int s = 1;
        while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= 1800) s *= 2;  // spines have small letters
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        Bitmap b;
        try (InputStream in = getContentResolver().openInputStream(u)) { b = BitmapFactory.decodeStream(in, null, o); }
        if (b == null) throw new java.io.IOException("no se pudo abrir la foto");
        // phones save the photo lying down and note the turn apart
        int turn = 0;
        try (InputStream in = getContentResolver().openInputStream(u)) { int x = new android.media.ExifInterface(in).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1); turn = x == 6 ? 90 : x == 3 ? 180 : x == 8 ? 270 : 0; } catch (Exception ignored) { }
        if (turn == 0) return b;
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.postRotate(turn);
        return Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
    }

    void draw() {
        out.removeAllViews();
        if (found.isEmpty()) return;
        out.addView(Ui.mono(this, "Agregarlos como"), Ui.lp(this, -1, -2, 0, 22, 0, 8));
        out.addView(Ui.chips(this, Store.STATUS, i -> Store.STATUS[i].equals(state), i -> state = Store.STATUS[i]));
        for (JSONObject g : found) {
            LinearLayout r = Ui.row(this);
            r.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            ImageView iv = Ui.pic(this, 6);
            Ui.cover(iv, g.optString("poster"), "cover_big", Ui.dp(this, 118));
            r.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 64)));
            LinearLayout t = Ui.col(this);
            t.setPadding(Ui.dp(this, 12), 0, 0, 0);
            t.addView(Ui.one(Ui.bold(this, g.optString("title"), 15)));
            boolean had = Store.find(this, g.optInt("id")) != null;
            t.addView(Ui.text(this, g.optString("year") + (g.optInt("platform") > 0 ? " · " + Consoles.name(g.optInt("platform")) : "") + " · " + g.optString("copy") + (had ? " · Ya lo tienes" : ""), 13, had ? Ui.LIVE : Ui.DIM));
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            CheckBox c = new CheckBox(this);
            c.setChecked(!off.contains(g.optInt("id")));
            c.setContentDescription("Agregar " + g.optString("title"));
            c.setMinWidth(Ui.dp(this, 48));
            c.setGravity(Gravity.CENTER);
            c.setOnCheckedChangeListener((v, on) -> { if (on) off.remove(g.optInt("id")); else off.add(g.optInt("id")); label(); });
            r.addView(c);
            r.setOnClickListener(v -> c.toggle());
            out.addView(r);
        }
        add = Ui.button(this, "", true, v -> save());
        out.addView(add, Ui.lp(this, -1, -2, 0, 16, 0, 0));
        label();
    }

    int chosen() { int n = 0; for (JSONObject g : found) if (!off.contains(g.optInt("id"))) n++; return n; }

    void label() { int n = chosen(); add.setText(n == 0 ? "Nada elegido" : "Agregar " + n + (n == 1 ? " juego" : " juegos")); add.setEnabled(n > 0); add.setAlpha(n > 0 ? 1f : 0.5f); }

    void save() {
        int n = chosen();
        for (JSONObject g : found) {
            if (off.contains(g.optInt("id"))) continue;
            try { Store.save(this, g, new JSONObject().put("status", state).put("platform", g.optInt("platform")).put("copy", g.optString("copy"))); } catch (JSONException ignored) { }
        }
        Toast.makeText(this, n == 1 ? "1 juego agregado" : n + " juegos agregados", Toast.LENGTH_LONG).show();
        startActivity(new Intent(this, LibraryActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
        finish();
    }
}
