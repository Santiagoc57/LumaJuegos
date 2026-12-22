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
    TextView status, add, pick, write;
    EditText names;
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
        box.addView(Ui.backBar(this, "Agregar varios juegos"));
        status = Ui.text(this, "Elige fotos de tu repisa, de las cajas o de la biblioteca de la consola. Que se lean los títulos. Las fotos se envían a " + (Ai.ready(this) ? Ai.name(this) : "la IA que conectes") + " con tu clave para reconocerlos.", 15, Ui.SOFT);
        box.addView(status, Ui.lp(this, -1, -2, 0, 18, 0, 14));
        boolean ok = Ai.ready(this) && Igdb.ready(this);
        if (!ok) status.setText(Igdb.ready(this) ? "Para reconocer las fotos necesito una IA. Hay una gratis: conéctala en Ajustes." : "Para agregar juegos necesito tu acceso a IGDB" + (Ai.ready(this) ? "" : " y una IA (hay una gratis)") + ". Ponlo en Ajustes.");
        pick = Ui.button(this, ok ? "Elegir fotos" : "Abrir Ajustes", true, v -> { if (ok) choose(); else { startActivity(new Intent(this, SettingsActivity.class)); finish(); } });
        box.addView(pick);
        box.addView(Ui.mono(this, "O escribe una lista"), Ui.lp(this, -1, -2, 0, 26, 0, 8));
        names = Ui.field(this, "Un juego por línea. Si quieres, con su consola y año:\nSuper Mario 64 | N64 | 1996", "");
        names.setMinLines(3);
        names.setMaxLines(6);
        names.setGravity(Gravity.TOP);
        names.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        box.addView(names);
        box.addView(Ui.text(this, "Una línea que empiece con # pone los siguientes en una lista tuya con ese nombre.", 12, Ui.DIM), Ui.lp(this, -1, -2, 0, 6, 0, 10));
        write = Ui.button(this, "Buscar estos juegos", false, v -> typed());
        box.addView(write);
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
                        JSONObject g = Igdb.byName(getApplicationContext(), x.optString("title"), plat, "");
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

    /** «Nombre | consola | año», one per line (or split by «;»). */
    void typed() {
        if (!Igdb.ready(this)) { status.setText("Primero pon la clave de IGDB en Ajustes."); return; }
        String[] lines = names.getText().toString().split("[\\n;]");
        ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(names.getWindowToken(), 0);
        write.setEnabled(false);
        write.setAlpha(0.5f);
        Ui.WORK.submit(() -> {
            List<String> lost = new ArrayList<>();
            String list = "", bad = "";
            for (int i = 0; i < lines.length; i++) {
                String t = lines[i].trim();
                if (t.isEmpty()) continue;
                if (t.startsWith("#")) { list = t.substring(1).trim(); continue; }
                String[] p = t.split("\\|");
                String name = p[0].trim(), year = p.length > 2 ? p[2].trim() : "";
                int k = i + 1, plat = p.length > 1 ? Consoles.id(p[1].trim()) : 0;
                Ui.H.post(() -> write.setText("Buscando " + k + " de " + lines.length + "…"));
                try {
                    JSONObject g = Igdb.byName(getApplicationContext(), name, plat, year);
                    if (g == null) { lost.add(name); continue; }
                    // a PS4 game is played on the PS5 too
                    if (plat > 0 && Igdb.on(g, plat)) g.put("platform", plat);
                    else for (int c : Consoles.mine(this)) if (Igdb.has(g, c)) { g.put("platform", c); break; }
                    g.put("list", list);
                    Ui.H.post(() -> { for (JSONObject o : found) if (o.optInt("id") == g.optInt("id")) return; found.add(g); if (Store.find(this, g.optInt("id")) != null) off.add(g.optInt("id")); });
                } catch (Exception e) { bad = Ui.error(e); lost.add(name); }
            }
            String err = bad;
            Ui.H.post(() -> {
                if (isDestroyed()) return;
                write.setEnabled(true);
                write.setAlpha(1f);
                write.setText("Buscar estos juegos");
                status.setText((found.isEmpty() ? "No encontré ninguno." : "Encontré " + found.size() + ". Quita los que no sean y toca Agregar, al final.") + (lost.isEmpty() ? "" : "\nNo encontré: " + String.join(", ", lost) + ".") + (err.isEmpty() ? "" : "\n" + err));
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
            Ui.cover(iv, Store.poster(this, g), "cover_big", Ui.dp(this, 118));
            r.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 64)));
            LinearLayout t = Ui.col(this);
            t.setPadding(Ui.dp(this, 12), 0, 0, 0);
            t.addView(Ui.one(Ui.bold(this, g.optString("title"), 15)));
            boolean had = Store.find(this, g.optInt("id")) != null;
            t.addView(Ui.text(this, g.optString("year") + (g.optInt("platform") > 0 ? " · " + Consoles.name(g.optInt("platform")) : "") + (g.optString("copy").isEmpty() ? "" : " · " + g.optString("copy")) + (g.optString("list").isEmpty() ? "" : " · " + g.optString("list")) + (had ? " · Ya lo tienes" : ""), 13, had ? Ui.LIVE : Ui.DIM));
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
        Map<String, List<JSONObject>> into = new LinkedHashMap<>();
        Store.hold = true;
        for (JSONObject g : found) {
            if (off.contains(g.optInt("id"))) continue;
            if (!g.optString("list").isEmpty()) into.computeIfAbsent(g.optString("list"), k -> new ArrayList<>()).add(g);
            try { Store.save(this, g, new JSONObject().put("status", state).put("platform", g.optInt("platform")).put("copy", g.optString("copy"))); } catch (JSONException ignored) { }
        }
        Store.release(this);
        if (!into.isEmpty()) Store.enlist(this, into);
        Toast.makeText(this, n == 1 ? "1 juego agregado" : n + " juegos agregados", Toast.LENGTH_LONG).show();
        startActivity(new Intent(this, LibraryActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
        finish();
    }
}
