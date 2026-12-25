package com.lumacontrol.juegos;

import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.*;

/** The first minutes of Luma Juegos: your consoles, the base of games, what you've already played, an AI if you want it and your player card. */
public class WelcomeActivity extends Welcome {
    static final int HELLO = 0, CONSOLES = 1, BASE = 2, SEEN = 3, AI = 4, DONE = 5;
    final Set<String> mine = new LinkedHashSet<>();
    final Map<Integer, Integer> marks = new HashMap<>();
    final List<JSONObject> titles = new ArrayList<>();
    final List<String> lovedArt = new ArrayList<>();
    String titlesFor = "";
    TextView said;
    boolean busy;

    @Override int pages() { return DONE + 1; }
    @Override int accent() { return Ui.LIVE; }
    @Override int ink() { return 0xFF1E0A3C; }
    @Override boolean skippable(int p) { return true; }
    @Override Backdrop backdrop() { return new Arcade(this); }
    @Override Typeface face() { return Ui.strong; }
    @Override TextView text(String s, float sp, int color) { TextView t = super.text(s, sp, color); t.setTypeface(Ui.font); return t; }
    @Override TextView bold(String s, float sp, int color) { TextView t = super.bold(s, sp, color); t.setTypeface(Ui.strong); return t; }
    @Override View make(int p) { return p == HELLO ? hello() : p == CONSOLES ? consoles() : p == BASE ? base() : p == SEEN ? seen() : p == AI ? ai() : done(); }

    @Override protected void onCreate(android.os.Bundle b) {
        if (!Store.s(this, "consoles").isEmpty() || !Store.all(this).isEmpty()) for (int id : Consoles.mine(this)) if (id > 0) mine.add("" + id);
        super.onCreate(b);
    }

    @Override int first() { return getIntent().getIntExtra("page", HELLO); }

    /** Without the base there are no covers to choose from. */
    @Override void show(int to) { super.show(to == SEEN && !Igdb.ready(this) ? step > SEEN ? BASE : AI : to); }

    View hello() {
        next("Empezar", true, () -> show(CONSOLES));
        return cover("Luma Juegos", new String[][]{{"🎮", "Tu biblioteca, de la NES a la PS5"}, {"🗓️", "Lo que sale, con aviso el día del estreno"}, {"⏱️", "Tus horas y tu año, para compartir"}}, "Toma unos dos minutos. Funciona sin cuenta.");
    }

    // ---------- 1: what you play on ----------
    View consoles() {
        View[] out = new View[1];
        LinearLayout in = page("¿En qué juegas?", "Las de ahora y las que guardas en el corazón.", true, out);
        Runnable upd = () -> next(mine.isEmpty() ? "Elige al menos una" : "Continuar", !mine.isEmpty(), () -> { Store.put(this, "consoles", android.text.TextUtils.join(",", mine)); show(BASE); });
        for (boolean classic : new boolean[]{false, true}) {
            TextView l = label(in, classic ? "Clásicas" : "De ahora");
            if (classic) l.setPadding(0, dp(24), 0, dp(10));
            Flow f = new Flow(this, dp(10));
            in.addView(f);
            List<String> ids = new ArrayList<>(), names = new ArrayList<>();
            for (Object[] c : Consoles.ALL) if ((boolean) c[2] == classic) { ids.add("" + c[0]); names.add((String) c[1]); }
            chips(f, ids, names, mine, upd);
        }
        upd.run();
        return out[0];
    }

    // ---------- 2: where the games come from ----------
    View base() {
        View[] out = new View[1];
        LinearLayout in = page("Todos los juegos", "Las fichas y carátulas vienen de IGDB, una base gratuita con más de cincuenta años de juegos.", true, out);
        if (Igdb.ready(this)) {
            LinearLayout c = box(in);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(dp(16), dp(28), dp(16), dp(28));
            ImageView ok = check(72);
            c.addView(ok, new LinearLayout.LayoutParams(dp(72), dp(72)));
            pop(ok, 250);
            TextView t = bold("IGDB conectada", 20, FG);
            t.setPadding(0, dp(14), 0, 0);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            c.addView(t);
            next("Continuar", true, () -> show(SEEN));
            return out[0];
        }
        LinearLayout c = box(in);
        c.addView(bold("¿Te mandaron una invitación?", 17, FG));
        TextView t = text("Copia el mensaje completo que te llegó y toca el botón morado de abajo.", 14, SOFT);
        t.setPadding(0, dp(4), 0, 0);
        c.addView(t);
        said = state(c);
        LinearLayout o = box(in), more = column();
        more.setVisibility(View.GONE);
        link(o, "No tengo invitación", () -> { more.setVisibility(more.getVisibility() == View.GONE ? View.VISIBLE : View.GONE); rise(more, 0); });
        o.addView(more);
        more.addView(text("Saca tu propio acceso, es gratis:\n\n1. Entra a Twitch y activa la verificación en dos pasos.\n2. Toca «Registrar aplicación». Nombre: el que quieras. URL de redireccionamiento: https://localhost. Categoría: Application Integration. Tipo de cliente: Confidencial.\n3. Entra en «Administrar», copia el ID de cliente y crea un secreto.", 14, SOFT));
        link(more, "Abrir la página de Twitch ›", () -> web("https://dev.twitch.tv/console/apps"));
        EditText id = field(more, "ID de cliente", false), secret = field(more, "Secreto de cliente", true);
        link(more, "Conectar", () -> tryKey(id.getText().toString().trim(), secret.getText().toString().trim()));
        next("Pegar invitación", true, () -> {
            android.content.ClipData d = getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
            String[] k = Invite.read(d == null || d.getItemCount() == 0 ? "" : String.valueOf(d.getItemAt(0).coerceToText(this)));
            if (k == null) say(said, "✕ No encontré la invitación en lo que copiaste. Copia el mensaje completo.", WRONG); else tryKey(k[0], k[1]);
        });
        return out[0];
    }

    /** Kept only if Twitch takes it. */
    void tryKey(String id, String secret) {
        if (id.isEmpty() || secret.isEmpty() || busy) return;
        busy = true;
        say(said, "Comprobando…", SOFT);
        work.submit(() -> {
            String err = null;
            try { Net.post("https://id.twitch.tv/oauth2/token", "client_id=" + Net.enc(id) + "&client_secret=" + Net.enc(secret) + "&grant_type=client_credentials"); } catch (Exception e) { err = String.valueOf(e.getMessage()); }
            String fe = err;
            h.post(() -> {
                busy = false;
                if (fe == null) {
                    Store.put(this, "igdb_id", id); Store.put(this, "igdb_secret", secret); Store.put(this, "igdb_token", "");
                    if (step == BASE && !isDestroyed()) show(BASE);
                } else say(said, fe.startsWith("HTTP 4") ? "✕ Twitch no acepta esos datos. Revísalos." : "✕ No se pudo comprobar. Revisa tu internet.", WRONG);
            });
        });
    }

    // ---------- 3: what you've played ----------
    View seen() {
        View[] out = new View[1];
        LinearLayout in = page("¿Cuáles ya jugaste?", "Un toque: lo completé. Dos toques: me encantó, y va a tus favoritos.", false, out);
        GridView g = new GridView(this);
        g.setNumColumns(3);
        g.setHorizontalSpacing(dp(10));
        g.setVerticalSpacing(dp(10));
        g.setVerticalScrollBarEnabled(false);
        g.setSelector(new android.graphics.drawable.ColorDrawable(0));
        BaseAdapter ad = new BaseAdapter() {
            @Override public int getCount() { return titles.size(); }
            @Override public Object getItem(int i) { return titles.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup p) { Case t = v instanceof Case ? (Case) v : new Case(WelcomeActivity.this); t.bind(titles.get(i)); return t; }
        };
        g.setAdapter(ad);
        g.setOnItemClickListener((p, v, i, id) -> {
            int k = titles.get(i).optInt("id"), m = (marks.getOrDefault(k, 0) + 1) % 3;
            if (m == 0) marks.remove(k); else marks.put(k, m);
            ((Case) v).mark(m, true);
            seenNext();
        });
        in.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView wait = text(Igdb.ready(this) ? "Buscando juegos de tus consolas…" : "Cuando conectes IGDB los eliges aquí. También puedes agregarlos después, uno por uno o con una foto.", 14, DIM);
        in.addView(wait, 2);
        seenNext();
        String want = android.text.TextUtils.join(",", Consoles.mine(this));
        if (want.equals(titlesFor) && !titles.isEmpty()) wait.setVisibility(View.GONE);
        else if (Igdb.ready(this)) work.submit(() -> {
            List<JSONObject> l = known(Consoles.mine(this));
            h.post(() -> {
                if (isDestroyed()) return;
                titles.clear();
                titles.addAll(l);
                titlesFor = want;
                wait.setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE);
                if (l.isEmpty()) wait.setText("No pude traer juegos. Revisa tu internet o salta este paso.");
                ad.notifyDataSetChanged();
                rise(g, 0);
            });
        });
        return out[0];
    }

    /** The best known of each of your consoles, taking turns, without the ones you already have. */
    List<JSONObject> known(List<Integer> on) {
        List<List<JSONObject>> rows = new ArrayList<>();
        for (int id : on.subList(0, Math.min(10, on.size()))) try { rows.add(Igdb.section(this, "classic", Collections.singletonList(id), 30, 0)); } catch (Exception ignored) { }
        Map<Integer, JSONObject> l = new LinkedHashMap<>();
        for (int i = 0; i < 30; i++) for (List<JSONObject> r : rows) if (i < r.size() && l.size() < 90 && Store.find(this, r.get(i).optInt("id")) == null) l.putIfAbsent(r.get(i).optInt("id"), r.get(i));
        return new ArrayList<>(l.values());
    }

    void seenNext() {
        int n = marks.size();
        next(n == 0 ? "Ninguno, continuar" : "Guardar " + n + " y continuar", true, () -> { saveSeen(); show(AI); });
    }

    void saveSeen() {
        if (marks.isEmpty()) return;
        List<JSONObject> all = new ArrayList<>(), loved = new ArrayList<>();
        for (JSONObject x : titles) { int m = marks.getOrDefault(x.optInt("id"), 0); if (m > 0) all.add(x); if (m == 2) loved.add(x); }
        for (JSONObject x : loved) if (lovedArt.size() < 5) lovedArt.add(x.optString("poster"));
        for (JSONObject x : all) if (lovedArt.size() < 5 && !lovedArt.contains(x.optString("poster"))) lovedArt.add(x.optString("poster"));
        Store.mark(this, all, Store.STATUS[2]);
        for (JSONObject x : loved) try { Store.save(this, x, new JSONObject().put("fav", true)); } catch (JSONException ignored) { }
        titles.removeAll(all);
        marks.clear();
    }

    /** One cover of the grid: a check if you finished it, a heart if you loved it. */
    final class Case extends FrameLayout {
        final ImageView iv = new ImageView(getContext()), m = new ImageView(getContext());
        final View shade = new View(getContext());
        int id;

        Case(Context c) {
            super(c);
            setBackground(round(Ui.CARD, dp(12)));
            setClipToOutline(true);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            addView(iv, new LayoutParams(-1, -1));
            addView(shade, new LayoutParams(-1, -1));
            m.setPadding(dp(13), dp(13), dp(13), dp(13));
            m.setColorFilter(Color.WHITE);
            addView(m, new LayoutParams(dp(52), dp(52), Gravity.CENTER));
        }

        @Override protected void onMeasure(int w, int hh) { super.onMeasure(w, MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(w) * 4 / 3, MeasureSpec.EXACTLY)); }

        void bind(JSONObject x) {
            if (x.optInt("id") != id) { id = x.optInt("id"); Ui.cover(iv, x.optString("poster"), "cover_big", dp(120)); }
            setTag(x.optString("title"));
            mark(marks.getOrDefault(id, 0), false);
        }

        void mark(int how, boolean move) {
            setContentDescription(getTag() + (how == 1 ? ", completado" : how == 2 ? ", me encantó" : ""));
            shade.setBackgroundColor(how == 0 ? 0 : 0x99000000);
            m.setVisibility(how == 0 ? GONE : VISIBLE);
            m.setImageResource(how == 2 ? R.drawable.ic_heart : R.drawable.ic_check);
            m.setBackground(round(how == 2 ? 0xFFE11D48 : Ui.DEEP, dp(26)));
            m.animate().cancel();
            m.setScaleX(1);
            m.setScaleY(1);
            if (move) { tap(this); if (how > 0) pop(m, 0); }
        }
    }

    // ---------- 4: the AI ----------
    View ai() {
        View[] out = new View[1];
        LinearLayout in = page("Un segundo jugador", "Con una IA reconozco tus juegos en una foto y pongo los resúmenes en español. Es opcional.", true, out);
        plan(in, "Gratis", "Google Gemini", "Sin tarjeta. Le tomas una foto a la repisa y agrega todos los que lea.",
                "1. Toca «Abrir la página» y entra con tu cuenta de Google.\n2. Toca «Create API key» y cópiala.\n3. Pégala aquí.\n\nEn el plan gratis, Google puede usar las fotos y textos que mandes para mejorar sus productos.",
                "https://aistudio.google.com/apikey", "gemini");
        plan(in, "Pro", "OpenAI", "Lo mismo, con otro modelo. Pagas por uso en tu cuenta.",
                "1. Toca «Abrir la página» y entra con tu cuenta.\n2. Crea una clave y cópiala.\n3. Pégala aquí.", "https://platform.openai.com/api-keys", "openai");
        next(Ai.ready(this) ? "Continuar" : "Seguir sin IA", true, () -> show(DONE));
        return out[0];
    }

    void plan(LinearLayout in, String tag, String name, String what, String steps, String url, String pref) {
        LinearLayout c = box(in), head = new LinearLayout(this), more = column();
        head.setGravity(Gravity.CENTER_VERTICAL);
        boolean free = pref.equals("gemini"), has = !Store.s(this, pref).isEmpty();
        TextView t = bold(tag, 12, free ? 0xFF1E0A3C : 0xFF451A03);
        t.setBackground(round(free ? Ui.LIVE : 0xFFFBBF24, dp(10)));
        t.setPadding(dp(10), dp(4), dp(10), dp(4));
        TextView n = bold(name, 18, FG);
        n.setPadding(dp(10), 0, 0, 0);
        head.addView(t);
        head.addView(n, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView ch = new ImageView(this);
        ch.setImageResource(R.drawable.ic_chevron);
        head.addView(ch, new LinearLayout.LayoutParams(dp(20), dp(20)));
        c.addView(head);
        TextView w = text(what, 14, SOFT);
        w.setPadding(0, dp(10), 0, 0);
        c.addView(w);
        TextView st = bold(has ? "✓ Ya tiene clave" : "", 14, 0xFF4ADE80);
        st.setPadding(0, dp(8), 0, 0);
        st.setVisibility(has ? View.VISIBLE : View.GONE);
        c.addView(st);
        more.setPadding(0, dp(14), 0, 0);
        more.setVisibility(View.GONE);
        c.addView(more);
        c.setOnClickListener(v -> { boolean on = more.getVisibility() == View.GONE; more.setVisibility(on ? View.VISIBLE : View.GONE); ch.animate().rotation(on ? 90 : 0).setDuration(200); if (on) rise(more, 0); });
        more.addView(text(steps, 14, SOFT));
        link(more, "Abrir la página ›", () -> web(url));
        EditText e = field(more, "Pegar la clave aquí", true);
        link(more, "Conectar", () -> {
            String k = e.getText().toString().trim();
            if (k.isEmpty()) return;
            st.setVisibility(View.VISIBLE);
            st.setTextColor(SOFT);
            st.setText("Comprobando…");
            work.submit(() -> {
                String err = Ai.check(pref, k);
                h.post(() -> {
                    if (isDestroyed()) return;
                    st.setTextColor(err == null ? 0xFF4ADE80 : WRONG);
                    st.setText(err == null ? "✓ Conectada" : "✕ " + err);
                    if (err != null) return;
                    Store.put(this, pref, k);
                    pop(st, 0);
                    more.setVisibility(View.GONE);
                    ch.setRotation(0);
                    if (step == AI) next("Continuar", true, () -> show(DONE));
                });
            });
        });
    }

    // ---------- 5: ready ----------
    View done() {
        List<JSONObject> all = Store.all(this);
        List<String> art = new ArrayList<>(lovedArt);
        for (int round = 0; round < 2; round++) for (JSONObject x : all) { String k = Store.poster(this, x); if (art.size() < 5 && !k.isEmpty() && !art.contains(k) && (round == 1 || x.optBoolean("fav"))) art.add(k); }
        boolean pics = art.size() == 5;
        Pass p = !pics ? new Pass(this) {
            @Override void art(Canvas c, float l, float t, float w, float hh) {
                c.save();
                c.translate(l, t);
                Arcade.draw(c, this.p, w, hh * 1.2f, 1.3f);
                c.restore();
            }
        } : new Pass(this);
        p.face = Ui.strong;
        p.brand = "LUMA JUEGOS";
        p.kind = "PLAYER ONE";
        p.name = phone();
        p.accent = accent();
        p.colors = new int[]{0xFF6D28D9, 0xFF9D174D, 0xFF1E0A3C};
        List<String> on = new ArrayList<>();
        for (int id : Consoles.mine(this)) if (on.size() < 4 && !Consoles.name(id).isEmpty()) on.add(Consoles.name(id));
        int fin = 0;
        for (JSONObject x : all) if (x.optString("status").equals(Store.STATUS[2])) fin++;
        p.rows = new String[][]{{"Juega en", String.join(", ", on)}, {"Con", Ai.ready(this) ? "IA que lee su repisa" : "Memoria propia"}};
        p.stub = new String[][]{{"Completados", "" + fin}, {"Desde", String.valueOf(java.time.LocalDate.now().getYear())}};
        if (pics) {
            p.pics = new Bitmap[5];
            for (int i = 0; i < 5; i++) { int k = i; work.submit(() -> { Bitmap b = Img.get(getApplicationContext(), art.get(k), "cover_big", 264); h.post(() -> { p.pics[k] = b; p.invalidate(); }); }); }
        }
        android.appwidget.AppWidgetManager m = getSystemService(android.appwidget.AppWidgetManager.class);
        android.content.ComponentName w = new android.content.ComponentName(this, PlayWidget.class);
        boolean pin = m.isRequestPinAppWidgetSupported() && m.getAppWidgetIds(w).length == 0;
        return finale("Tu ficha está lista", "Muévela para verla brillar y tira del talón para entrar", p, "Jugar", () -> sharePass(p, "Luma Juegos"), pin ? () -> m.requestPinAppWidget(w, null, null) : null, "Poner el widget");
    }

    @Override void end() { leave(HomeActivity.class); }

    /** An arcade dusk: a sun in stripes, a floor of light that never ends and pixels floating. */
    static final class Arcade extends Backdrop {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Arcade(Context c) { super(c); }

        static final String[][] ART = {
                {".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."},
                {"..XXX..", ".XXOXX.", ".XOXXX.", ".XOXXX.", ".XXOXX.", "..XXX.."},
                {"...X...", "...X...", "XXXXXXX", ".XXXXX.", ".XX.XX.", "XX...XX"},
                {".XXXXXXX.", "XXOXXXOXX", "XOOOXXXXX", "XXOXXXXOX", "XXX...XXX", "XX.....XX"},
                {"XXXX...", "X..X...", "XXXXXXX", "...X.X.", "...X.XX"}};
        static final int[] INK = {0xFFFF5C8A, 0xFFFFD166, 0xFFB07CFF, 0xFF5EEAD4, 0xFFFFD166};

        static void sprite(Canvas c, Paint p, int i, float x, float y, float u, int alpha) {
            String[] a = ART[i];
            // whole pixels, so no seams show between them
            x = Math.round(x); y = Math.round(y); u = Math.max(1, Math.round(u));
            for (int r = 0; r < a.length; r++) for (int k = 0; k < a[r].length(); k++) {
                char ch = a[r].charAt(k);
                if (ch == '.') continue;
                p.setColor(ch == 'O' ? 0xFFFFFFFF : INK[i]);
                p.setAlpha(alpha);
                c.drawRect(x + k * u, y + r * u, x + (k + 1) * u, y + (r + 1) * u, p);
            }
            p.setAlpha(255);
        }

        static void draw(Canvas c, Paint p, float w, float hh, float s) {
            float hor = hh * 0.5f, cx = w / 2;
            p.setShader(new LinearGradient(0, 0, 0, hor, new int[]{0xFF08060D, 0xFF2A0F52, 0xFF8A2A8C}, new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, hor + 1, p);
            p.setShader(null);
            Random r = new Random(9);
            for (int i = 0; i < 46; i++) {
                p.setColor(0xFFFFFFFF);
                p.setAlpha((int) (70 + 130 * Math.abs(Math.sin(s * 0.9 + i * 1.7))));
                float q = w * (0.003f + r.nextFloat() * 0.003f), x = r.nextFloat() * w, y = r.nextFloat() * hor * 0.85f;
                c.drawRect(x, y, x + q, y + q, p);
            }
            p.setAlpha(255);
            // the sun, cut in stripes that go down
            float rad = w * 0.27f, sy = hor - rad * 0.62f;
            p.setShader(new RadialGradient(cx, sy, rad * 1.9f, 0x80FF5CA8, 0x00FF5CA8, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, hor, p);
            p.setShader(new LinearGradient(0, sy - rad, 0, hor, 0xFFFFE08A, 0xFFFF3D8B, Shader.TileMode.CLAMP));
            c.save();
            c.clipRect(0, 0, w, hor);
            float gap = rad * 0.24f, move = (s * rad * 0.06f) % gap;
            for (float y = sy - rad * 0.05f + move; y < hor; y += gap) { float th = gap * (0.12f + 0.5f * (y - sy + rad * 0.05f) / rad); c.clipOutRect(0, y, w, y + th); }
            c.drawCircle(cx, sy, rad, p);
            c.restore();
            p.setShader(new LinearGradient(0, hor, 0, hh, 0xFF3A0F5C, 0xFF08060D, Shader.TileMode.CLAMP));
            c.drawRect(0, hor, w, hh, p);
            p.setShader(null);
            // the floor
            p.setStrokeWidth(Math.max(1, w * 0.0028f));
            for (int i = -14; i <= 14; i++) {
                p.setColor(0xFFB07CFF);
                p.setAlpha(150);
                c.drawLine(cx + i * w * 0.05f, hor, cx + i * w * 0.34f, hh, p);
            }
            for (int i = 0; i < 12; i++) {
                float z = (i / 12f + s * 0.09f) % 1f, y = hor + (hh - hor) * z * z;
                p.setAlpha((int) (40 + 180 * z));
                c.drawLine(0, y, w, y, p);
            }
            p.setColor(0xFFFFB3E0);
            p.setAlpha(230);
            c.drawLine(0, hor, w, hor, p);
            p.setAlpha(255);
            for (int i = 0; i < 7; i++) {
                float k = (i / 7f + s * 0.018f) % 1f, u = w * (0.009f + (i % 3) * 0.003f);
                sprite(c, p, i % ART.length, w * (0.06f + 0.86f * ((i * 0.37f) % 1f)), hor * (1.02f - k) + (float) Math.sin(s * 1.3 + i) * w * 0.012f, u, (int) (235 * Math.sin(Math.PI * k)));
            }
        }

        @Override void paint(Canvas c, int w, int hh, float s) {
            draw(c, p, w, hh * 0.76f, s);
            p.setShader(new LinearGradient(0, hh * 0.36f, 0, hh * 0.64f, BG & 0xFFFFFF, (BG & 0xFFFFFF) | 0xF2000000, Shader.TileMode.CLAMP));
            c.drawRect(0, hh * 0.36f, w, hh, p);
            p.setShader(null);
        }
    }
}
