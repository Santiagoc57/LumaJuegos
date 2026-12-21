package com.lumacontrol.juegos;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/** Your library, diary and lists as JSON files on the phone; keys and settings in preferences. There is no server behind. */
final class Store {
    static final String[] STATUS = {"Quiero jugar", "Jugando", "Terminado", "Completado", "En pausa", "Abandonado"};
    static final int[] COLOR = {0xFF60A5FA, 0xFF22C55E, 0xFFA78BFA, 0xFFFACC15, 0xFFFB923C, 0xFFA1A1AA};
    /** What a list card or a poster needs; the rest of the game is asked for again. */
    static final String[] BASIC = {"id", "title", "year", "date", "poster", "platforms", "genres", "critic", "users"};

    static SharedPreferences p(Context c) { return c.getSharedPreferences("juegos", Context.MODE_PRIVATE); }
    static String s(Context c, String k) { return p(c).getString(k, ""); }
    static String s(Context c, String k, String def) { String v = s(c, k); return v.isEmpty() ? def : v; }
    static void put(Context c, String k, String v) { p(c).edit().putString(k, v).apply(); }

    // ---------- library ----------
    private static LinkedHashMap<Integer, JSONObject> mem;
    /** Goes up with every change, so screens know when to redraw. */
    static volatile int changes;

    static synchronized Map<Integer, JSONObject> lib(Context c) {
        if (mem == null) {
            LinkedHashMap<Integer, JSONObject> m = new LinkedHashMap<>();
            JSONArray a = array(c, "library.json");
            for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o != null) m.put(o.optInt("id"), o); }
            mem = m;
        }
        return mem;
    }

    static synchronized JSONObject find(Context c, int id) { return lib(c).get(id); }

    static synchronized List<JSONObject> all(Context c) { return new ArrayList<>(lib(c).values()); }

    /** Games in a state, last touched first. */
    static List<JSONObject> in(Context c, String status) {
        List<JSONObject> out = new ArrayList<>();
        for (JSONObject o : all(c)) if (o.optString("status").equals(status)) out.add(o);
        out.sort((a, b) -> b.optString("updated").compareTo(a.optString("updated")));
        return out;
    }

    static JSONObject basic(JSONObject g) {
        JSONObject o = new JSONObject();
        for (String k : BASIC) if (g.has(k)) try { o.put(k, g.get(k)); } catch (JSONException ignored) { }
        return o;
    }

    /** Saves the game with what changed («changes» may be empty). Finishing or dropping it goes to the diary. */
    static synchronized JSONObject save(Context c, JSONObject game, JSONObject set) {
        int id = game.optInt("id");
        JSONObject old = lib(c).get(id), o = old == null ? basic(game) : old;
        String was = o.optString("status");
        try {
            if (old != null) for (String k : BASIC) if (game.has(k)) o.put(k, game.get(k));
            for (Iterator<String> it = set.keys(); it.hasNext(); ) { String k = it.next(); o.put(k, set.get(k)); }
            String now = LocalDate.now().toString(), st = o.optString("status");
            if (old == null) o.put("added", now);
            o.put("updated", java.time.LocalDateTime.now().toString());
            if (!st.equals(was)) {
                if (st.equals("Jugando") && o.optString("started").isEmpty()) o.put("started", now);
                if ((st.equals("Terminado") || st.equals("Completado")) && o.optString("finished").isEmpty()) o.put("finished", now);
            }
        } catch (JSONException ignored) { }
        lib(c).put(id, o);
        flush(c);
        if (!o.optString("status").equals(was) && !o.optString("status").isEmpty() && !o.optString("status").equals(STATUS[0])) log(c, o);
        else sync(c, o);
        return o;
    }

    /** Undo of a removal: exactly as it was. */
    static synchronized void putBack(Context c, JSONObject o) { lib(c).put(o.optInt("id"), o); flush(c); }

    static synchronized void remove(Context c, int id) { lib(c).remove(id); flush(c); }

    private static void flush(Context c) {
        JSONArray a = new JSONArray();
        for (JSONObject o : lib(c).values()) a.put(o);
        write(new File(c.getFilesDir(), "library.json"), a.toString());
        changes++;
    }

    // ---------- diary ----------
    static JSONArray diary(Context c) { return array(c, "diary.json"); }

    /** One entry per game, state and day. */
    private static void log(Context c, JSONObject g) {
        JSONArray d = diary(c), out = new JSONArray();
        String day = LocalDate.now().toString(), st = g.optString("status");
        for (int i = 0; i < d.length(); i++) { JSONObject e = d.optJSONObject(i); if (!(e.optInt("id") == g.optInt("id") && e.optString("date").equals(day))) out.put(e); }
        try {
            out.put(new JSONObject().put("id", g.optInt("id")).put("title", g.optString("title")).put("poster", g.optString("poster")).put("year", g.optString("year"))
                    .put("date", day).put("status", st).put("score", g.optDouble("score", 0)).put("platform", g.optInt("platform")).put("hours", g.optDouble("hours", 0)).put("review", g.optString("review")));
        } catch (JSONException ignored) { }
        write(new File(c.getFilesDir(), "diary.json"), out.toString());
    }

    /** Score, hours or review added later: they belong to the last entry of that game. */
    private static void sync(Context c, JSONObject g) {
        JSONArray d = diary(c);
        for (int i = d.length() - 1; i >= 0; i--) {
            JSONObject e = d.optJSONObject(i);
            if (e.optInt("id") != g.optInt("id")) continue;
            try { for (String k : new String[]{"score", "platform", "hours", "review"}) if (g.has(k)) e.put(k, g.get(k)); } catch (JSONException ignored) { }
            write(new File(c.getFilesDir(), "diary.json"), d.toString());
            return;
        }
    }

    static synchronized void unlog(Context c, int id, String date) {
        JSONArray d = diary(c), out = new JSONArray();
        for (int i = 0; i < d.length(); i++) { JSONObject e = d.optJSONObject(i); if (!(e.optInt("id") == id && e.optString("date").equals(date))) out.put(e); }
        write(new File(c.getFilesDir(), "diary.json"), out.toString());
        changes++;
    }

    // ---------- lists: {name, games:[basic]} ----------
    static JSONArray lists(Context c) { return array(c, "lists.json"); }

    static synchronized void saveLists(Context c, JSONArray a) { write(new File(c.getFilesDir(), "lists.json"), a.toString()); changes++; }

    static int at(JSONObject list, int id) {
        JSONArray g = list.optJSONArray("games");
        for (int i = 0; g != null && i < g.length(); i++) if (g.optJSONObject(i).optInt("id") == id) return i;
        return -1;
    }

    // ---------- backup ----------
    static JSONObject export(Context c) throws JSONException {
        JSONArray a = new JSONArray();
        for (JSONObject o : all(c)) a.put(o);
        return new JSONObject().put("app", "Luma Juegos").put("version", 1).put("date", LocalDate.now().toString())
                .put("library", a).put("diary", diary(c)).put("lists", lists(c)).put("consoles", s(c, "consoles", Consoles.DEFAULT));
    }

    /** Adds the copy to what you have; for the same game, the copy wins. */
    static synchronized int restore(Context c, JSONObject b) throws JSONException {
        if (!"Luma Juegos".equals(b.optString("app"))) throw new JSONException("no es una copia de Luma Juegos");
        JSONArray a = b.getJSONArray("library"), d = b.optJSONArray("diary"), l = b.optJSONArray("lists");
        for (int i = 0; i < a.length(); i++) lib(c).put(a.getJSONObject(i).getInt("id"), a.getJSONObject(i));
        flush(c);
        if (d != null) {
            Map<String, JSONObject> m = new TreeMap<>();
            for (JSONArray x : new JSONArray[]{diary(c), d}) for (int i = 0; i < x.length(); i++) { JSONObject e = x.getJSONObject(i); m.put(e.optString("date") + "|" + e.optInt("id"), e); }
            write(new File(c.getFilesDir(), "diary.json"), new JSONArray(m.values()).toString());
        }
        if (l != null) {
            Map<String, JSONObject> m = new LinkedHashMap<>();
            for (JSONArray x : new JSONArray[]{lists(c), l}) for (int i = 0; i < x.length(); i++) m.put(x.getJSONObject(i).optString("name"), x.getJSONObject(i));
            saveLists(c, new JSONArray(m.values()));
        }
        if (!b.optString("consoles").isEmpty()) put(c, "consoles", b.optString("consoles"));
        return a.length();
    }

    // ---------- files ----------
    static JSONArray array(Context c, String name) {
        File f = new File(c.getFilesDir(), name);
        if (!f.exists()) return new JSONArray();
        try { return new JSONArray(read(f)); }
        catch (Exception e) { f.renameTo(new File(f.getPath() + ".roto")); return new JSONArray(); }  // kept aside, never overwritten
    }

    static String read(File f) throws IOException { return new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }
    static void write(File f, String s) { write(f, s.getBytes(StandardCharsets.UTF_8)); }

    static void write(File f, byte[] b) {
        File tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(b); o.getFD().sync(); } catch (IOException e) { tmp.delete(); return; }
        if (!tmp.renameTo(f)) tmp.delete();
    }
}
