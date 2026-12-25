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
    static final String[] STATUS = {"Quiero jugar", "Jugando", "Completado", "Abandonado"};
    /** How each one reads; STATUS is what is kept, the same in every language. */
    static final String[] STATE = L.en ? new String[]{"Want to play", "Playing", "Completed", "Dropped"} : STATUS;

    static String state(String st) { for (int i = 0; i < STATUS.length; i++) if (STATUS[i].equals(st)) return STATE[i]; return st; }
    static final int[] COLOR = {0xFF60A5FA, 0xFFC084FC, 0xFFFACC15, 0xFFA1A1AA};
    /** What a list card or a poster needs; the rest of the game is asked for again. */
    static final String[] BASIC = {"id", "title", "year", "date", "when", "poster", "platforms", "genres", "critic", "users"};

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
            for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o != null) m.put(o.optInt("id"), today(o)); }
            mem = m;
        }
        return mem;
    }

    /** States that had another name before 1.4. */
    static JSONObject today(JSONObject o) {
        String s = o.optString("status");
        try { if (s.equals("Terminado")) o.put("status", "Completado"); else if (s.equals("En pausa")) o.put("status", "Jugando"); } catch (JSONException ignored) { }
        org.json.JSONArray g = o.optJSONArray("genres");
        try { for (int i = 0; g != null && i < g.length(); i++) g.put(i, Igdb.genre(g.optString(i))); } catch (JSONException ignored) { }
        return o;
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

    // ---------- the covers you chose: {id: image} ----------
    private static JSONObject covers;

    static synchronized JSONObject covers(Context c) {
        if (covers == null) try { covers = new JSONObject(s(c, "covers", "{}")); } catch (JSONException e) { covers = new JSONObject(); }
        return covers;
    }

    /** The cover to show: yours, or the game's own. */
    static synchronized String poster(Context c, JSONObject g) { return covers(c).optString(String.valueOf(g.optInt("id")), g.optString("poster")); }

    /** Empty goes back to the game's own. */
    static synchronized void cover(Context c, int id, String image) {
        try { if (image.isEmpty()) covers(c).remove("" + id); else covers(c).put("" + id, image); } catch (JSONException ignored) { }
        put(c, "covers", covers(c).toString());
        changes++;
        PlayWidget.update(c);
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
                if (st.equals("Completado") && o.optString("finished").isEmpty()) o.put("finished", now);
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

    /** Many at once: they are from before, so nothing goes to the diary and no date is made up. */
    static synchronized void mark(Context c, List<JSONObject> l, String status) {
        String now = java.time.LocalDateTime.now().toString();
        for (JSONObject g : l) try {
            JSONObject o = find(c, g.optInt("id"));
            if (o == null) {
                o = basic(g).put("added", LocalDate.now().toString());
                for (int k : Consoles.mine(c)) if (Igdb.has(g, k)) { o.put("platform", k); break; }
            }
            lib(c).put(g.optInt("id"), o.put("status", status).put("updated", now));
        } catch (JSONException ignored) { }
        flush(c);
    }

    /** Its release date moved. */
    static synchronized void dates(Context c, int id, JSONObject from) {
        JSONObject o = find(c, id);
        if (o == null) return;
        try { for (String k : new String[]{"date", "when", "year"}) o.put(k, from.optString(k)); } catch (JSONException ignored) { }
        flush(c);
    }

    static synchronized void removeAll(Context c, List<JSONObject> l) { for (JSONObject g : l) lib(c).remove(g.optInt("id")); flush(c); }

    /** Puts these games back exactly as they are now. */
    static synchronized Runnable undo(Context c, List<JSONObject> l) {
        Map<Integer, String> was = new LinkedHashMap<>();
        for (JSONObject g : l) { JSONObject o = find(c, g.optInt("id")); was.put(g.optInt("id"), o == null ? "" : o.toString()); }
        return () -> {
            synchronized (Store.class) {
                for (Map.Entry<Integer, String> e : was.entrySet()) try { if (e.getValue().isEmpty()) lib(c).remove(e.getKey()); else lib(c).put(e.getKey(), new JSONObject(e.getValue())); } catch (JSONException ignored) { }
                flush(c);
            }
        };
    }

    static synchronized void unlist(Context c, String name, List<JSONObject> l) {
        JSONArray a = lists(c);
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optString("name").equals(name)) for (JSONObject g : l) { int at = at(a.optJSONObject(i), g.optInt("id")); if (at >= 0) a.optJSONObject(i).optJSONArray("games").remove(at); }
        saveLists(c, a);
    }

    /** While adding many, the file is written once at the end. */
    static boolean hold;

    static synchronized void release(Context c) { hold = false; flush(c); }

    private static void flush(Context c) {
        if (hold) return;
        JSONArray a = new JSONArray();
        for (JSONObject o : lib(c).values()) a.put(o);
        write(new File(c.getFilesDir(), "library.json"), a.toString());
        changes++;
        PlayWidget.update(c);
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

    /** Taken before a quick change: puts the game and the diary back as they were. */
    static synchronized Runnable undo(Context c, int id) {
        JSONObject o = find(c, id);
        String was = o == null ? null : o.toString(), log = diary(c).toString();
        return () -> {
            try { if (was == null) remove(c, id); else putBack(c, new JSONObject(was)); } catch (JSONException ignored) { }
            write(new File(c.getFilesDir(), "diary.json"), log);
        };
    }

    // ---------- time played: {id, title, poster, date, min, t} ----------
    static JSONArray sessions(Context c) { return array(c, "sessions.json"); }

    /** Adds the time to that day and to the game's hours; a game you play is a game you're playing. */
    static synchronized void play(Context c, JSONObject g, String date, int min) {
        JSONArray a = sessions(c);
        JSONObject me = find(c, g.optInt("id")), set = new JSONObject();
        String st = me == null ? "" : me.optString("status");
        try {
            a.put(new JSONObject().put("id", g.optInt("id")).put("title", g.optString("title")).put("poster", g.optString("poster")).put("date", date).put("min", min).put("t", System.currentTimeMillis()));
            if (st.isEmpty() || st.equals(STATUS[0])) set.put("status", "Jugando");
            set.put("hours", hours(me == null ? 0 : me.optDouble("hours", 0), min));
        } catch (JSONException ignored) { }
        write(new File(c.getFilesDir(), "sessions.json"), a.toString());
        save(c, g, set);
    }

    static double hours(double h, int min) { return Math.max(0, Math.round((h + min / 60.0) * 100) / 100.0); }

    static synchronized void unplay(Context c, long t) {
        JSONArray a = sessions(c), out = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            JSONObject s = a.optJSONObject(i), me = find(c, s.optInt("id"));
            if (s.optLong("t") != t) { out.put(s); continue; }
            if (me != null) try { save(c, me, new JSONObject().put("hours", hours(me.optDouble("hours", 0), -s.optInt("min")))); } catch (JSONException ignored) { }
        }
        write(new File(c.getFilesDir(), "sessions.json"), out.toString());
        changes++;
    }

    /** Days in a row playing, up to today (or yesterday, while today isn't over). */
    static int streak(java.util.Set<String> days, LocalDate today) {
        LocalDate d = days.contains(today.toString()) ? today : today.minusDays(1);
        int n = 0;
        while (days.contains(d.toString())) { n++; d = d.minusDays(1); }
        return n;
    }

    // ---------- lists: {name, games:[basic]} ----------
    static JSONArray lists(Context c) { return array(c, "lists.json"); }

    static synchronized void saveLists(Context c, JSONArray a) { write(new File(c.getFilesDir(), "lists.json"), a.toString()); changes++; }

    static int at(JSONObject list, int id) {
        JSONArray g = list.optJSONArray("games");
        for (int i = 0; g != null && i < g.length(); i++) if (g.optJSONObject(i).optInt("id") == id) return i;
        return -1;
    }

    /** Into the list with that name, made if there is none. */
    static synchronized void enlist(Context c, Map<String, List<JSONObject>> into) {
        JSONArray a = lists(c);
        try {
            for (Map.Entry<String, List<JSONObject>> e : into.entrySet()) {
                JSONObject o = null;
                for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).optString("name").equalsIgnoreCase(e.getKey())) o = a.getJSONObject(i);
                if (o == null) a.put(o = new JSONObject().put("name", e.getKey()).put("games", new JSONArray()));
                for (JSONObject g : e.getValue()) if (at(o, g.optInt("id")) < 0) o.getJSONArray("games").put(basic(g));
            }
        } catch (JSONException ignored) { }
        saveLists(c, a);
    }

    // ---------- backup ----------
    static JSONObject export(Context c) throws JSONException {
        JSONArray a = new JSONArray();
        for (JSONObject o : all(c)) a.put(o);
        return new JSONObject().put("app", "Luma Juegos").put("version", 1).put("date", LocalDate.now().toString())
                .put("library", a).put("diary", diary(c)).put("lists", lists(c)).put("sessions", sessions(c)).put("covers", covers(c)).put("routines", s(c, "routines", "[]")).put("consoles", s(c, "consoles", Consoles.DEFAULT));
    }

    /** Adds the copy to what you have; for the same game, the copy wins. */
    static synchronized int restore(Context c, JSONObject b) throws JSONException {
        if (!"Luma Juegos".equals(b.optString("app"))) throw new JSONException("no es una copia de Luma Juegos");
        JSONArray a = b.getJSONArray("library"), d = b.optJSONArray("diary"), l = b.optJSONArray("lists");
        for (int i = 0; i < a.length(); i++) lib(c).put(a.getJSONObject(i).getInt("id"), today(a.getJSONObject(i)));
        flush(c);
        if (d != null) {
            Map<String, JSONObject> m = new TreeMap<>();
            for (JSONArray x : new JSONArray[]{diary(c), d}) for (int i = 0; i < x.length(); i++) { JSONObject e = x.getJSONObject(i); m.put(e.optString("date") + "|" + e.optInt("id"), e); }
            write(new File(c.getFilesDir(), "diary.json"), new JSONArray(m.values()).toString());
        }
        JSONArray ss = b.optJSONArray("sessions");
        if (ss != null) {
            Map<Long, JSONObject> m = new TreeMap<>();
            for (JSONArray x : new JSONArray[]{sessions(c), ss}) for (int i = 0; i < x.length(); i++) m.put(x.getJSONObject(i).optLong("t"), x.getJSONObject(i));
            write(new File(c.getFilesDir(), "sessions.json"), new JSONArray(m.values()).toString());
        }
        if (l != null) {
            Map<String, JSONObject> m = new LinkedHashMap<>();
            for (JSONArray x : new JSONArray[]{lists(c), l}) for (int i = 0; i < x.length(); i++) m.put(x.getJSONObject(i).optString("name"), x.getJSONObject(i));
            saveLists(c, new JSONArray(m.values()));
        }
        JSONObject cv = b.optJSONObject("covers");
        if (cv != null) for (Iterator<String> it = cv.keys(); it.hasNext(); ) { String k = it.next(); cover(c, Integer.parseInt(k), cv.optString(k)); }
        if (Routine.all(c).isEmpty() && !b.optString("routines").isEmpty()) put(c, "routines", b.optString("routines"));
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
