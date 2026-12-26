package com.lumacontrol.juegos;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

/** IGDB (igdb.com, by Twitch): the games database. Read only, 4 questions per second. */
final class Igdb {
    static final String IMG = "https://images.igdb.com/igdb/image/upload/";
    static final String CARD = "fields name,first_release_date,cover.image_id,platforms,genres.name,total_rating_count,aggregated_rating,rating,release_dates.date,release_dates.human; ";
    /** Whole games: not DLC, seasons, mods or special editions. */
    static final String REAL = "version_parent = null & game_type = (0,4,8,9,10,11)";

    static boolean ready(Context c) { return !Store.s(c, "igdb_id").isEmpty() && !Store.s(c, "igdb_secret").isEmpty(); }

    // ---------- talking to IGDB ----------
    private static long last;

    /** Spaces the questions so there are never more than 4 per second. */
    private static synchronized void turn() {
        long wait = last + 260 - System.currentTimeMillis();
        if (wait > 0) try { Thread.sleep(wait); } catch (InterruptedException ignored) { }
        last = System.currentTimeMillis();
    }

    static synchronized String token(Context c, boolean fresh) throws IOException {
        String t = Store.s(c, "igdb_token");
        long until = Store.p(c).getLong("igdb_until", 0);
        if (!fresh && !t.isEmpty() && System.currentTimeMillis() < until) return t;
        try {
            JSONObject r = new JSONObject(Net.post("https://id.twitch.tv/oauth2/token", "client_id=" + Net.enc(Store.s(c, "igdb_id")) + "&client_secret=" + Net.enc(Store.s(c, "igdb_secret")) + "&grant_type=client_credentials"));
            t = r.getString("access_token");
            Store.p(c).edit().putString("igdb_token", t).putLong("igdb_until", System.currentTimeMillis() + (r.optLong("expires_in", 3600) - 600) * 1000).apply();
            return t;
        } catch (JSONException e) { throw new IOException("Twitch respondió algo inesperado"); }
        catch (IOException e) { throw String.valueOf(e.getMessage()).matches("HTTP 4\\d\\d.*") ? new IOException("Twitch no aceptó la clave. Revisa el ID y el secreto en Ajustes.") : e; }
    }

    static JSONArray ask(Context c, String what, String query) throws IOException {
        if (!ready(c)) throw new IOException("Falta la clave de IGDB. Ponla en Ajustes.");
        for (int n = 0; ; n++) {
            turn();
            try { return new JSONArray(Net.post("https://api.igdb.com/v4/" + what, query, "Client-ID", Store.s(c, "igdb_id"), "Authorization", "Bearer " + token(c, false), "Accept", "application/json")); }
            catch (JSONException e) { throw new IOException("IGDB respondió algo inesperado"); }
            catch (IOException e) {
                String m = String.valueOf(e.getMessage());
                if (n > 1) throw e;
                if (m.startsWith("HTTP 401")) token(c, true);
                else if (m.startsWith("HTTP 429") || m.startsWith("HTTP 5")) try { Thread.sleep(700); } catch (InterruptedException ignored) { }
                else throw e;
            }
        }
    }

    /** The same question within «hours» is answered from the phone; without network, the last answer is used. */
    static List<JSONObject> games(Context c, String query, int hours) throws IOException {
        File f = new File(c.getCacheDir(), "q_" + Integer.toHexString(query.hashCode()) + "_" + query.length() + ".json");
        try { if (f.exists() && System.currentTimeMillis() - f.lastModified() < hours * 3600_000L) return parse(new JSONArray(Store.read(f))); } catch (Exception ignored) { }
        try {
            JSONArray a = ask(c, "games", query);
            Store.write(f, a.toString());
            return parse(a);
        } catch (IOException e) {
            if (f.exists()) try { return parse(new JSONArray(Store.read(f))); } catch (Exception ignored) { }
            throw e;
        }
    }

    // ---------- reading the answers ----------
    static List<JSONObject> parse(JSONArray a) {
        List<JSONObject> out = new ArrayList<>();
        for (int i = 0; a != null && i < a.length(); i++) { JSONObject g = a.optJSONObject(i); if (g != null && !g.optString("name").isEmpty()) out.add(card(g)); }
        return out;
    }

    static JSONObject card(JSONObject g) {
        try {
            String date = g.optLong("first_release_date") == 0 ? "" : day(g.optLong("first_release_date"));
            String when = when(g.optJSONArray("release_dates"), g.optLong("first_release_date"));
            JSONObject cv = g.optJSONObject("cover");
            JSONArray genres = new JSONArray(), gs = g.optJSONArray("genres");
            for (int i = 0; gs != null && i < gs.length(); i++) if (gs.optJSONObject(i) != null) genres.put(genre(gs.optJSONObject(i).optString("name")));
            return new JSONObject().put("id", g.optInt("id")).put("title", g.optString("name")).put("date", date).put("when", when).put("year", date.isEmpty() ? "" : date.substring(0, 4))
                    .put("poster", cv == null ? "" : cv.optString("image_id")).put("platforms", ids(g.optJSONArray("platforms"))).put("genres", genres)
                    .put("critic", (int) Math.round(g.optDouble("aggregated_rating", 0))).put("users", (int) Math.round(g.optDouble("rating", 0)));
        } catch (JSONException e) { return new JSONObject(); }
    }

    /** When only the month, quarter or year is known, IGDB gives its last day: here it's said as it is. Empty if the day is exact. */
    static String when(JSONArray dates, long first) {
        String out = "";
        for (int i = 0; dates != null && first > 0 && i < dates.length(); i++) {
            JSONObject d = dates.optJSONObject(i);
            if (d == null || d.optLong("date") != first) continue;
            out = vague(d.optString("human"));
            if (out.isEmpty()) return "";
        }
        return out;
    }

    static final String[] EN = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
    static final String[] MONTHS = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"};
    static final String[] QUARTER = {"ene–mar", "abr–jun", "jul–sep", "oct–dic"};

    static String vague(String h) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:(Q[1-4])|([A-Z][a-z]{2})[a-z]*)?\\s*(\\d{4})").matcher(h.trim());
        if (!m.matches()) return "";
        if (m.group(1) != null) return QUARTER[m.group(1).charAt(1) - '1'] + " " + m.group(3);
        if (m.group(2) != null) { int k = Arrays.asList(EN).indexOf(m.group(2)); return k < 0 ? "" : MONTHS[k] + " " + m.group(3); }
        return "En " + m.group(3);
    }

    static String day(long unix) { return Instant.ofEpochSecond(unix).atZone(ZoneOffset.UTC).toLocalDate().toString(); }

    /** Platforms come as numbers or, when asked for their name, as objects. */
    static JSONArray ids(JSONArray a) {
        JSONArray out = new JSONArray();
        for (int i = 0; a != null && i < a.length(); i++) out.put(a.optJSONObject(i) == null ? a.optInt(i) : a.optJSONObject(i).optInt("id"));
        return out;
    }

    static final String[][] GENRES = {{"Role-playing (RPG)", "Rol", "RPG"}, {"Shooter", "Disparos", "Shooter"}, {"Adventure", "Aventura", "Adventure"}, {"Platform", "Plataformas", "Platform"}, {"Puzzle", "Puzle", "Puzzle"}, {"Racing", "Carreras", "Racing"},
            {"Sport", "Deportes", "Sports"}, {"Fighting", "Pelea", "Fighting"}, {"Strategy", "Estrategia", "Strategy"}, {"Turn-based strategy (TBS)", "Por turnos", "Turn-based"}, {"Real Time Strategy (RTS)", "Estrategia en tiempo real", "Real-time strategy"}, {"Tactical", "Táctica", "Tactical"},
            {"Simulator", "Simulación", "Simulation"}, {"Hack and slash/Beat 'em up", "Acción", "Action"}, {"Music", "Música", "Music"}, {"Visual Novel", "Novela visual", "Visual novel"}, {"Card & Board Game", "Cartas y mesa", "Card and board"}, {"Point-and-click", "Point and click", "Point and click"}, {"Quiz/Trivia", "Preguntas", "Trivia"}};

    static String genre(String en) { for (String[] g : GENRES) if (g[0].equals(en) || g[1].equals(en) || g[2].equals(en)) return g[L.en ? 2 : 1]; return en; }

    // ---------- what the screens ask for ----------
    static long now() { return System.currentTimeMillis() / 3600_000L * 3600L; }  // by the hour, so the saved answer is found again

    static long today() { return LocalDate.now().atStartOfDay(ZoneOffset.UTC).toEpochSecond(); }

    static String esc(String s) { return s.replace("\\", " ").replace("\"", " ").replace(";", " ").trim(); }

    static List<JSONObject> search(Context c, String q, List<Integer> on) throws IOException {
        return games(c, CARD + "search \"" + esc(q) + "\"; where " + REAL + (on == null ? "" : " & platforms = " + Consoles.in(on)) + "; limit 60;", 24);
    }

    /** One of the rows of the home screen, or its «Ver todo». */
    static List<JSONObject> section(Context c, String id, List<Integer> on, int limit, int offset) throws IOException {
        String base = CARD + "where " + REAL + " & cover != null & platforms = " + Consoles.in(on), page = " limit " + limit + "; offset " + offset + ";";
        long t = today(), day = 86400;
        if (id.startsWith("g:")) return games(c, base + " & genres = (" + id.substring(2) + ") & total_rating_count > 10; sort total_rating_count desc;" + page, 72);
        switch (id) {
            case "soon": {
                // with a month at least: «sometime this year» says nothing
                List<JSONObject> l = games(c, base + " & first_release_date > " + t + " & first_release_date < " + (t + 300 * day) + " & hypes > 4; sort first_release_date asc; limit 300;", 12);
                l.removeIf(g -> g.optString("when").startsWith("En "));
                return offset >= l.size() ? new ArrayList<>() : new ArrayList<>(l.subList(offset, Math.min(l.size(), offset + limit)));
            }
            case "new": return games(c, base + " & first_release_date <= " + t + " & first_release_date > " + (t - 100 * day) + " & total_rating_count > 1; sort total_rating_count desc;" + page, 12);
            case "best": return games(c, base + " & total_rating_count > 150; sort total_rating desc;" + page, 72);
            case "gems": return games(c, base + " & aggregated_rating_count > 4 & aggregated_rating > 82 & total_rating_count < 90 & rating > 74; sort aggregated_rating desc;" + page, 72);
            case "year": return games(c, base + " & first_release_date >= " + LocalDate.now().withDayOfYear(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond() + " & first_release_date <= " + t + " & total_rating_count > 15 & aggregated_rating_count > 2; sort aggregated_rating desc;" + page, 24);
            case "coop": return games(c, base + " & (multiplayer_modes.offlinecoop = true | game_modes = (4)) & total_rating_count > 20; sort total_rating_count desc;" + page, 72);
            case "short": {
                JSONArray a = ask(c, "game_time_to_beats", "fields game_id,normally; where normally > 3600 & normally < 36000 & count > 15; sort count desc; limit 400;");
                return games(c, base + " & id = (" + join(a, "game_id") + ") & total_rating > 74; sort total_rating_count desc;" + page, 72);
            }
            case "pop": {
                // what people are playing now, in IGDB's own order; only from the last six months, or the same old ones would always win
                File f = new File(c.getCacheDir(), "q_pop.json");
                JSONArray a;
                try { if (System.currentTimeMillis() - f.lastModified() > 12 * 3600_000L) throw new IOException(); a = new JSONArray(Store.read(f)); }
                catch (Exception e) { a = ask(c, "popularity_primitives", "fields game_id,value; where popularity_type = 3; sort value desc; limit 400;"); Store.write(f, a.toString()); }
                if (a.length() == 0) return new ArrayList<>();
                String half = " & first_release_date <= " + t + " & first_release_date > " + (t - 183 * day);
                List<JSONObject> l = games(c, base + half + " & id = (" + join(a, "game_id") + "); limit 400;", 12);
                Map<Integer, Integer> rank = new HashMap<>();
                for (int i = 0; i < a.length(); i++) rank.putIfAbsent(a.optJSONObject(i).optInt("game_id"), i);
                l.sort(Comparator.comparingInt(g -> rank.getOrDefault(g.optInt("id"), 9999)));
                // if few of them are that new, the most talked about of those months come after
                Set<Integer> have = new HashSet<>();
                for (JSONObject g : l) have.add(g.optInt("id"));
                if (l.size() < 30) for (JSONObject g : games(c, base + half + " & total_rating_count > 1; sort total_rating_count desc; limit 60;", 12)) if (have.add(g.optInt("id"))) l.add(g);
                return offset >= l.size() ? new ArrayList<>() : new ArrayList<>(l.subList(offset, Math.min(l.size(), offset + limit)));
            }
            default: return games(c, base + " & total_rating_count > 15; sort total_rating_count desc;" + page, 72);  // «classic»: the best known of those consoles
        }
    }

    /** The same games with «wide», a picture that lies down: art without being too long, or a screenshot. */
    static List<JSONObject> wide(Context c, List<JSONObject> l) {
        if (l.isEmpty()) return l;
        StringBuilder ids = new StringBuilder();
        for (JSONObject g : l) ids.append(ids.length() == 0 ? "" : ",").append(g.optInt("id"));
        File f = new File(c.getCacheDir(), "q_wide_" + Integer.toHexString(ids.toString().hashCode()) + ".json");
        try {
            JSONArray a;
            if (f.exists()) a = new JSONArray(Store.read(f));
            else { a = ask(c, "games", "fields artworks.image_id,artworks.width,artworks.height,screenshots.image_id; where id = (" + ids + "); limit 50;"); Store.write(f, a.toString()); }
            for (JSONObject g : l) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optInt("id") == g.optInt("id")) g.put("wide", lying(a.optJSONObject(i)));
        } catch (Exception ignored) { }  // then they show their cover
        return l;
    }

    static String lying(JSONObject g) {
        JSONArray a = g.optJSONArray("artworks"), s = g.optJSONArray("screenshots");
        for (int i = 0; a != null && i < a.length(); i++) { JSONObject x = a.optJSONObject(i); double r = x.optInt("width") / (double) Math.max(1, x.optInt("height")); if (r > 1.4 && r < 2.2) return x.optString("image_id"); }
        return s != null && s.length() > 0 ? s.optJSONObject(0).optString("image_id") : "";
    }

    static String join(JSONArray a, String k) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length(); i++) sb.append(i == 0 ? "" : ",").append(a.optJSONObject(i).optInt(k));
        return sb.length() == 0 ? "0" : sb.toString();
    }

    /** The dates of these games as IGDB has them now: {id: {date, when}}. */
    static Map<Integer, JSONObject> fresh(Context c, List<Integer> ids) throws IOException {
        Map<Integer, JSONObject> m = new HashMap<>();
        for (int i = 0; i < ids.size(); i += 400) for (JSONObject g : parse(ask(c, "games", CARD + "where id = (" + android.text.TextUtils.join(",", ids.subList(i, Math.min(ids.size(), i + 400))) + "); limit 400;"))) m.put(g.optInt("id"), g);
        return m;
    }

    static String region(String en) {
        switch (en) { case "Japan": return "Japón"; case "Korea": return "Corea"; case "Europe": case "EU": return "Europa"; case "Brazil": return "Brasil"; case "Taiwan": return "Taiwán"; default: return en; }
    }

    /** Other covers of the same game, {image: name}: other countries, special editions, other versions and upright art. */
    static LinkedHashMap<String, String> covers(Context c, JSONObject full) throws IOException {
        int id = full.optInt("id");
        LinkedHashMap<String, String> m = new LinkedHashMap<>();
        if (full.optJSONObject("cover") != null) m.put(full.optJSONObject("cover").optString("image_id"), "Original");
        JSONArray a = ask(c, "game_localizations", "fields region.name,cover.image_id; where game = " + id + " & cover != null; limit 20;");
        for (int i = 0; i < a.length(); i++) { JSONObject x = a.optJSONObject(i), r = x.optJSONObject("region"); add(m, x, r == null ? "Otro país" : region(r.optString("name"))); }
        a = ask(c, "games", "fields name,cover.image_id; where version_parent = " + id + " & cover != null; limit 30;");
        for (int i = 0; i < a.length(); i++) add(m, a.optJSONObject(i), a.optJSONObject(i).optString("name"));
        for (String k : new String[]{"ports", "remasters", "remakes", "expanded_games"}) { JSONArray v = full.optJSONArray(k); for (int i = 0; v != null && i < v.length(); i++) add(m, v.optJSONObject(i), v.optJSONObject(i).optString("name")); }
        a = ask(c, "artworks", "fields image_id,width,height; where game = " + id + "; limit 50;");
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optInt("height") > a.optJSONObject(i).optInt("width") * 1.15) m.putIfAbsent(a.optJSONObject(i).optString("image_id"), "Arte");
        return m;
    }

    private static void add(Map<String, String> m, JSONObject x, String name) { JSONObject cv = x.optJSONObject("cover"); if (cv != null && !cv.optString("image_id").isEmpty()) m.putIfAbsent(cv.optString("image_id"), name); }

    /** Everything for the game's page, kept a week. */
    static JSONObject full(Context c, int id) throws IOException {
        File f = new File(c.getCacheDir(), "q_game3_" + id + ".json");
        try { if (f.exists() && System.currentTimeMillis() - f.lastModified() < 7 * 86400_000L) return new JSONObject(Store.read(f)); } catch (Exception ignored) { }
        try {
            String mini = ".name,%1$s.first_release_date,%1$s.cover.image_id,%1$s.platforms";
            StringBuilder q = new StringBuilder(CARD.replace("; ", ",summary,storyline,themes.name,game_modes.name,player_perspectives.name,involved_companies.developer,involved_companies.publisher,involved_companies.company.name,"
                    + "videos.name,videos.video_id,screenshots.image_id,artworks.image_id,collections,franchises,language_supports.language.locale,language_supports.language_support_type.name,"
                    + "multiplayer_modes.offlinecoop,multiplayer_modes.offlinecoopmax,multiplayer_modes.offlinemax,multiplayer_modes.onlinecoop,multiplayer_modes.onlinemax,multiplayer_modes.splitscreen,release_dates.platform,total_rating,rating_count,aggregated_rating_count,websites.url"));
            for (String k : new String[]{"similar_games", "remakes", "remasters", "ports", "expanded_games", "parent_game", "dlcs", "expansions"}) q.append(",").append(k).append(String.format(mini, k));
            JSONArray a = ask(c, "games", q + "; where id = " + id + ";");
            if (a.length() == 0) throw new IOException("IGDB no tiene este juego");
            JSONObject g = a.getJSONObject(0);
            try { JSONArray t = ask(c, "game_time_to_beats", "fields hastily,normally,completely,count; where game_id = " + id + ";"); if (t.length() > 0) g.put("time", t.getJSONObject(0)); } catch (IOException ignored) { }
            JSONArray col = g.optJSONArray("collections"), fr = g.optJSONArray("franchises");
            String in = col != null && col.length() > 0 ? "collections = (" + col.join(",") + ")" : fr != null && fr.length() > 0 ? "franchises = (" + fr.join(",") + ")" : "";
            if (!in.isEmpty()) try { g.put("saga", ask(c, "games", CARD + "where " + in + " & " + REAL + " & first_release_date != null; sort first_release_date asc; limit 40;")); } catch (IOException ignored) { }
            Store.write(f, g.toString());
            return g;
        } catch (JSONException e) { throw new IOException("IGDB respondió algo inesperado"); }
        catch (IOException e) {
            if (f.exists()) try { return new JSONObject(Store.read(f)); } catch (Exception ignored) { }
            throw e;
        }
    }

    /** The game a photo names: the one whose title is closest, preferring the console seen. */
    static JSONObject byName(Context c, String title, int platform, String year) throws IOException {
        List<JSONObject> l = search(c, title, null);
        JSONObject g = closest(l, title, platform, year);
        if (g != null && norm(g.optString("title")).equals(norm(title)) && (platform == 0 || on(g, platform))) return g;
        // collections and per-console editions are left out of the normal search
        l.addAll(games(c, CARD + "search \"" + esc(title) + "\"; where game_type = (0,3,4,8,9,10,11); limit 60;", 24));
        return closest(l, title, platform, year);
    }

    /** What came out for PS4 is played on a PS5. */
    static boolean on(JSONObject g, int platform) { return has(g, platform) || platform == 167 && has(g, 48); }

    static JSONObject closest(List<JSONObject> l, String title, int platform, String year) {
        String t = norm(title);
        JSONObject best = null;
        int top = 0;
        for (int i = 0; i < l.size(); i++) {
            JSONObject g = l.get(i);
            String n = norm(g.optString("title"));
            int pts = n.equals(t) ? 100 : n.startsWith(t) || t.startsWith(n) ? 60 : n.contains(t) || t.contains(n) ? 40 : 0;
            if (pts == 0) continue;
            pts += (on(g, platform) ? 30 : 0) + (!year.isEmpty() && year.equals(g.optString("year")) ? 35 : 0) - Math.min(i, 15);
            if (pts > top) { top = pts; best = g; }
        }
        return best;
    }

    static boolean has(JSONObject g, int platform) {
        JSONArray p = g.optJSONArray("platforms");
        for (int i = 0; p != null && i < p.length(); i++) if (p.optInt(i) == platform) return true;
        return false;
    }

    static String norm(String s) { return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", ""); }

    /** «12 h» from seconds. */
    static String hours(long sec) { return sec <= 0 ? "—" : sec < 5400 ? Math.round(sec / 60f) + " min" : Math.round(sec / 3600f) + " h"; }
}
