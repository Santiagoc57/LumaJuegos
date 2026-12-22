package com.lumacontrol.juegos;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.File;
import java.io.IOException;

/** What players think on Steam and its text in Spanish: Valve's public service, no key. Only for games sold there. */
final class Steam {
    static final java.util.regex.Pattern APP = java.util.regex.Pattern.compile("store\\.steampowered\\.com/app/(\\d+)");

    /** The game's number on Steam, from IGDB's links; 0 if it isn't there. */
    static int app(JSONObject g) {
        JSONArray a = g.optJSONArray("websites");
        for (int i = 0; a != null && i < a.length(); i++) { java.util.regex.Matcher m = APP.matcher(a.optJSONObject(i).optString("url")); if (m.find()) return Integer.parseInt(m.group(1)); }
        return 0;
    }

    private static JSONObject ask(String what, JSONObject q) throws IOException, JSONException { return new JSONObject(Net.get("https://api.steampowered.com/" + what + "/v1/?input_json=" + Net.enc(q.toString()))).getJSONObject("response"); }

    /** {percent, total, about}, kept a day. */
    static JSONObject info(Context c, int app) throws IOException {
        File f = new File(c.getCacheDir(), "q_steam3_" + app + ".json");
        try { if (f.exists() && System.currentTimeMillis() - f.lastModified() < 86400_000L) return new JSONObject(Store.read(f)); } catch (Exception ignored) { }
        try {
            JSONObject sum = ask("IUserReviewsService/GetAppReviews", new JSONObject().put("appid", app).put("languages", new JSONArray().put("all")).put("day_range", 0).put("num_per_page", 1)).optJSONObject("query_summary");
            int good = sum == null ? 0 : sum.optInt("total_positive"), total = sum == null ? 0 : sum.optInt("total_reviews");
            JSONArray it = ask("IStoreBrowseService/GetItems", new JSONObject().put("ids", new JSONArray().put(new JSONObject().put("appid", app))).put("context", new JSONObject().put("language", "latam").put("country_code", "CO"))
                    .put("data_request", new JSONObject().put("include_basic_info", true))).optJSONArray("store_items");
            JSONObject b = it == null || it.length() == 0 ? null : it.getJSONObject(0).optJSONObject("basic_info");
            JSONObject o = new JSONObject().put("percent", total == 0 ? 0 : Math.round(good * 100f / total)).put("total", total).put("about", b == null ? "" : b.optString("short_description").trim());
            Store.write(f, o.toString());
            return o;
        } catch (JSONException e) { throw new IOException("Steam respondió algo inesperado"); }
    }
}
