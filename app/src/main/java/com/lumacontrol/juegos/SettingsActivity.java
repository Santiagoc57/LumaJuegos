package com.lumacontrol.juegos;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Your consoles, your keys (they never leave the phone) and the backup. */
public class SettingsActivity extends Base {
    LinearLayout box;
    EditText id, secret, openai, gemini;
    final java.util.Map<String, TextView> state = new HashMap<>();
    TextView said;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        box = Ui.col(this);
        int p = Ui.dp(this, 16);
        box.setPadding(p, Ui.dp(this, 14), p, Ui.dp(this, 40));
        box.setFocusableInTouchMode(true);
        sv.addView(box);
        setContentView(sv);
        box.addView(Ui.backBar(this, "Ajustes"));

        head("Mis consolas");
        note("Con ellas se filtran los estrenos, los populares y las búsquedas.");
        consoles(false);
        consoles(true);

        head("Apariencia");
        box.addView(Ui.chips(this, Ui.THEME_NAMES, i -> Ui.THEMES[i].equals(Store.s(this, "theme", "dark")), i -> { if (Ui.THEMES[i].equals(Store.s(this, "theme", "dark"))) return; Store.put(this, "theme", Ui.THEMES[i]); Ui.tell(this); recreate(); }), Ui.lp(this, -1, -2, 0, 8, 0, 0));

        head("Idioma");
        String[] ln = new String[L.NAMES.length];
        for (int i = 0; i < ln.length; i++) ln[i] = L.NAMES[i][1];
        box.addView(Ui.chips(this, ln, i -> L.NAMES[i][0].equals(L.get(this)), i -> { if (!L.NAMES[i][0].equals(L.get(this))) L.set(this, L.NAMES[i][0]); }), Ui.lp(this, -1, -2, 0, 6, 0, 0));

        head("Base de juegos (IGDB)");
        note("Es gratis. En la consola de Twitch crea una aplicación y copia aquí el ID de cliente y el secreto.");
        id = key("ID de cliente", "igdb_id");
        secret = key("Secreto de cliente", "igdb_secret");
        LinearLayout r = new LinearLayout(this);
        r.addView(Ui.button(this, "Guardar y probar", true, v -> test()), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(0, -2, 1);
        rl.leftMargin = Ui.dp(this, 10);
        r.addView(Ui.button(this, "Abrir Twitch", false, v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://dev.twitch.tv/console/apps")))), rl);
        box.addView(r, Ui.lp(this, -1, -2, 0, 12, 0, 0));
        said = Ui.text(this, "", 14, Ui.SOFT);
        box.addView(said, Ui.lp(this, -1, -2, 0, 10, 0, 0));
        if (Igdb.ready(this)) test(true);

        head("IA (opcional)");
        note("Reconoce tus juegos en fotos y pone los resúmenes en español. Las fotos y los resúmenes se envían a la que conectes; si están las dos, se usa OpenAI.");
        gemini = ai("Gratis · Google Gemini", "Clave de Gemini", "gemini", "https://aistudio.google.com/apikey");
        openai = ai("Pro · OpenAI", "Clave de OpenAI", "openai", "https://platform.openai.com/api-keys");

        head("Copia de seguridad");
        note("Tus juegos, diario y listas viven en este teléfono. Guarda una copia de vez en cuando. No incluye las claves.");
        LinearLayout c = new LinearLayout(this);
        c.addView(Ui.button(this, "Guardar copia", false, v -> file(true)), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1);
        cl.leftMargin = Ui.dp(this, 10);
        c.addView(Ui.button(this, "Restaurar", false, v -> file(false)), cl);
        box.addView(c);
        TextView wk = Ui.text(this, "Copia automática cada semana\n" + Weekly.state(this), 15, Weekly.bad(this) ? Ui.BAD : Ui.FG);
        wk.setLineSpacing(0, 1.2f);
        wk.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 16));
        wk.setOnClickListener(v -> {
            if (!Weekly.on(this)) { Weekly.pick(this, 3); return; }
            Ui.show(Ui.dialog(this, "Copia automática").setItems(new String[]{"Cambiar de carpeta", "Apagar"}, (d, w) -> { if (w == 0) Weekly.pick(this, 3); else { Weekly.off(this); recreate(); } }));
        });
        box.addView(wk);
        TextView cd = Ui.text(this, "Copia semanal en Google Drive\n" + Cloud.state(this), 15, Cloud.bad(this) ? Ui.BAD : Ui.FG);
        cd.setLineSpacing(0, 1.2f);
        cd.setPadding(0, 0, 0, Ui.dp(this, 16));
        cd.setOnClickListener(v -> cloud());
        box.addView(cd);

        TextView ver = Ui.text(this, "Luma Juegos " + BuildConfig.VERSION_NAME + "\nDatos de IGDB.com", 12, Ui.DIM);
        ver.setGravity(Gravity.CENTER);
        box.addView(ver, Ui.lp(this, -1, -2, 0, 30, 0, 0));
        File crash = new File(getFilesDir(), "crash.txt");
        if (crash.exists()) ver.setOnClickListener(v -> { try { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Store.read(crash)), "Compartir el último error")); } catch (Exception ignored) { } });
    }

    @Override protected void onPause() { save(); super.onPause(); }

    void head(String s) { box.addView(Ui.bold(this, s, 18), Ui.lp(this, -1, -2, 0, 28, 0, 4)); }

    void note(String s) { box.addView(Ui.text(this, s, 13, Ui.DIM), Ui.lp(this, -1, -2, 0, 0, 0, 12)); }

    void consoles(boolean classic) {
        List<Object[]> l = new ArrayList<>();
        for (Object[] c : Consoles.ALL) if ((boolean) c[2] == classic) l.add(c);
        // yours first, so they are seen without scrolling
        List<Integer> have = Consoles.mine(this);
        l.sort(Comparator.comparing(c -> !have.contains((int) c[0])));
        String[] n = new String[l.size()];
        for (int i = 0; i < n.length; i++) n[i] = (String) l.get(i)[1];
        if (classic) box.addView(Ui.text(this, "Clásicas", 13, Ui.SOFT), Ui.lp(this, -1, -2, 0, 12, 0, 8));
        int half = classic ? (n.length + 1) / 2 : n.length;
        for (int from = 0; from < n.length; from += half) {
            int f = from;
            box.addView(Ui.chips(this, Arrays.copyOfRange(n, f, Math.min(n.length, f + half)), i -> Consoles.mine(this).contains((int) l.get(f + i)[0]), i -> {
                List<Integer> on = Consoles.mine(this);
                Integer c = (Integer) l.get(f + i)[0];
                if (!on.remove(c)) on.add(c);
                Store.put(this, "consoles", on.isEmpty() ? "0" : android.text.TextUtils.join(",", on));
            }), Ui.lp(this, -1, -2, 0, 0, 0, 8));
        }
    }

    EditText key(String hint, String k) {
        EditText e = Ui.field(this, hint, Store.s(this, k));
        e.setSingleLine();
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        e.setTypeface(Ui.font);
        e.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        box.addView(e, Ui.lp(this, -1, -2, 0, 0, 0, 10));
        return e;
    }

    /** One AI: its key, whether it works and where to get it. */
    EditText ai(String name, String hint, String k, String url) {
        box.addView(Ui.text(this, name, 14, Ui.SOFT), Ui.lp(this, -1, -2, 0, 8, 0, 8));
        EditText e = key(hint, k);
        LinearLayout r = new LinearLayout(this);
        r.addView(Ui.button(this, "Comprobar", false, v -> { save(); check(k); }), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -2, 1);
        l.leftMargin = Ui.dp(this, 10);
        r.addView(Ui.button(this, "Sacar la clave", false, v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)))), l);
        box.addView(r);
        TextView t = Ui.text(this, "", 14, Ui.SOFT);
        box.addView(t, Ui.lp(this, -1, -2, 0, 8, 0, 8));
        state.put(k, t);
        if (!Store.s(this, k).isEmpty()) check(k);
        return e;
    }

    /** ✓ or ✕, asking that service. */
    void check(String k) {
        TextView t = state.get(k);
        String v = Store.s(this, k);
        t.setTextColor(Ui.SOFT);
        t.setText(v.isEmpty() ? "Pega la clave primero" : "Comprobando…");
        if (!v.isEmpty()) Ui.WORK.submit(() -> { String e = Ai.check(k, v); Ui.H.post(() -> { if (!isDestroyed()) { t.setText(e == null ? "✓ Conectada" : "✕ " + e); t.setTextColor(e == null ? Ui.GOOD : Ui.BAD); } }); });
    }

    void save() {
        String i = id.getText().toString().trim(), s = secret.getText().toString().trim();
        if (!i.equals(Store.s(this, "igdb_id")) || !s.equals(Store.s(this, "igdb_secret"))) { Store.put(this, "igdb_id", i); Store.put(this, "igdb_secret", s); Store.put(this, "igdb_token", ""); }
        Store.put(this, "openai", openai.getText().toString().trim());
        Store.put(this, "gemini", gemini.getText().toString().trim());
    }

    void test() { save(); test(false); }

    void test(boolean quiet) {
        said.setText("Probando…");
        Ui.WORK.submit(() -> {
            String m;
            try { if (!quiet) Igdb.token(getApplicationContext(), true); m = Igdb.ask(getApplicationContext(), "games", "fields name; limit 1;").length() > 0 ? "✓ Conectada" : "✕ IGDB no devolvió juegos."; }
            catch (Exception e) { m = "✕ " + Ui.error(e); }
            String t = m;
            Ui.H.post(() -> { if (!isDestroyed()) { said.setText(t); said.setTextColor(t.startsWith("✓") ? Ui.GOOD : Ui.BAD); } });
        });
    }

    void cloud() {
        if (!Cloud.on(this)) { Ui.show(Ui.dialog(this, "Copia en Google Drive").setMessage("Se abre el selector de archivos: toca ☰ arriba, elige Drive y luego «Guardar».\n\nCada semana reemplazo ese mismo archivo.").setPositiveButton("Elegir", (d, w) -> Cloud.pick(this, 4)).setNegativeButton("Cancelar", null)); return; }
        Ui.show(Ui.dialog(this, "Copia en Google Drive").setItems(new String[]{"Guardar ahora", "Elegir otro archivo", "Apagar"}, (d, w) -> {
            if (w == 0) new Thread(() -> cloud(Cloud.save(this, true) ? null : "No pude guardar en Drive")).start();
            else if (w == 1) Cloud.pick(this, 4);
            else { Cloud.off(this); recreate(); }
        }));
    }
    private void cloud(String bad) { runOnUiThread(() -> { if (isDestroyed()) return; android.widget.Toast.makeText(this, bad == null ? "Copia guardada en Drive" : bad, android.widget.Toast.LENGTH_LONG).show(); recreate(); }); }

    void file(boolean out) {
        Intent i = out ? new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE, "luma-juegos-" + java.time.LocalDate.now() + ".json") : new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*");
        try { startActivityForResult(i.addCategory(Intent.CATEGORY_OPENABLE), out ? 1 : 2); } catch (Exception e) { Ui.notice(this, "No hay una app de archivos", null, null); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        if (req == 4) { new Thread(() -> cloud(Cloud.chosen(this, data.getData()))).start(); return; }
        if (req == 3) {
            new Thread(() -> { boolean ok = Weekly.chosen(this, data.getData()); runOnUiThread(() -> { if (isDestroyed()) return; android.widget.Toast.makeText(this, ok ? "Copia guardada. Haré una cada semana" : "No pude guardar en esa carpeta", android.widget.Toast.LENGTH_LONG).show(); recreate(); }); }).start();
            return;
        }
        try {
            if (req == 1) {
                try (OutputStream o = getContentResolver().openOutputStream(data.getData(), "wt")) { o.write(Store.export(this).toString(1).getBytes(StandardCharsets.UTF_8)); }
                Ui.notice(this, "Copia guardada: " + Store.all(this).size() + " juegos", null, null);
            } else {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                try (InputStream in = getContentResolver().openInputStream(data.getData())) { byte[] b = new byte[16384]; int n; while ((n = in.read(b)) > 0) bo.write(b, 0, n); }
                int n = Store.restore(this, new JSONObject(new String(bo.toByteArray(), StandardCharsets.UTF_8)));
                Ui.notice(this, "Restaurados " + n + " juegos", null, null);
            }
        } catch (Exception e) { Ui.notice(this, "No se pudo: " + e.getMessage(), null, null); }
    }
}
