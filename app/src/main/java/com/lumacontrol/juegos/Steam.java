package com.lumacontrol.juegos;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.File;
import java.io.IOException;

/** What players write on Steam: Valve's public service, no key. Only for games sold there. */
final class Steam {
    static final java.util.regex.Pattern APP = java.util.regex.Pattern.compile("store\\.steampowered\\.com/app/(\\d+)");

    /** The game's number on Steam, from IGDB's links; 0 if it isn't there. */
    static int app(JSONObject g) {
        JSONArray a = g.optJSONArray("websites");
        for (int i = 0; a != null && i < a.length(); i++) { java.util.regex.Matcher m = APP.matcher(a.optJSONObject(i).optString("url")); if (m.find()) return Integer.parseInt(m.group(1)); }
        return 0;
    }

    private static JSONObject ask(int app, JSONArray languages, int n) throws IOException, JSONException {
        JSONObject q = new JSONObject().put("appid", app).put("languages", languages).put("day_range", 0).put("num_per_page", n);
        return new JSONObject(Net.get("https://api.steampowered.com/IUserReviewsService/GetAppReviews/v1/?input_json=" + Net.enc(q.toString()))).getJSONObject("response");
    }

    /** {percent, total, reviews:[{up, hours, text, es}]}, kept a day. In Spanish; in English if there are none. */
    static JSONObject reviews(Context c, int app) throws IOException {
        File f = new File(c.getCacheDir(), "q_steam2_" + app + ".json");
        try { if (f.exists() && System.currentTimeMillis() - f.lastModified() < 86400_000L) return new JSONObject(Store.read(f)); } catch (Exception ignored) { }
        try {
            JSONObject all = ask(app, new JSONArray().put("all"), 1), es = ask(app, new JSONArray().put("latam").put("spanish"), 40), sum = all.optJSONObject("query_summary");
            JSONArray l = clean(es.optJSONArray("reviews"), true);
            if (l.length() == 0) l = clean(ask(app, new JSONArray().put("english"), 15).optJSONArray("reviews"), false);
            int good = sum == null ? 0 : sum.optInt("total_positive"), total = sum == null ? 0 : sum.optInt("total_reviews");
            JSONObject o = new JSONObject().put("percent", total == 0 ? 0 : Math.round(good * 100f / total)).put("total", total).put("reviews", l);
            Store.write(f, o.toString());
            return o;
        } catch (JSONException e) { throw new IOException("Steam respondió algo inesperado"); }
    }

    static JSONArray clean(JSONArray a, boolean es) throws JSONException {
        JSONArray out = new JSONArray();
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject r = a.getJSONObject(i), who = r.optJSONObject("author");
            String t = plain(r.optString("review"));
            if (t.length() < 70) continue;  // «10/10», drawings and the like say nothing
            out.put(new JSONObject().put("up", r.optBoolean("voted_up")).put("hours", who == null ? 0 : Math.round(who.optInt("playtime_at_review") / 60f)).put("text", t).put("es", es));
        }
        return out;
    }

    /** Without Steam's own marks ([h1], [b]…) nor piles of empty lines. */
    static String plain(String s) { return s.replaceAll("\\[/?(?:h\\d|b|i|u|strike|spoiler|list|olist|quote|code|table|tr|td|th|hr|noparse|url|\\*)(?:=[^\\]]*)?\\]", " ").replaceAll("[ \\t]+", " ").replaceAll("\\s*\\n\\s*", "\n").trim(); }
}
