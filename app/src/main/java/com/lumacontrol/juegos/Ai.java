package com.lumacontrol.juegos;

import android.content.Context;
import android.graphics.Bitmap;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;

/** An AI with your own key (OpenAI, or Google's for free): reads photos of your games and puts summaries in Spanish. */
final class Ai {
    static final String MODEL = "gpt-6-luna";

    static final String API = "https://api.openai.com/v1/", GAPI = "https://generativelanguage.googleapis.com/v1beta/openai/";
    /** The free ones, best first: when one is busy or gone, the next. */
    static final String[] FREE = {"gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-3.6-flash"};

    static boolean pro(Context c) { return !Store.s(c, "openai").isEmpty(); }

    static boolean ready(Context c) { return pro(c) || !Store.s(c, "gemini").isEmpty(); }

    /** Who gets what you send. */
    static String name(Context c) { return pro(c) ? "OpenAI" : "Google"; }

    /** Null when that service takes the key; otherwise, what to tell. */
    static String check(String which, String key) {
        try { Net.get((which.equals("gemini") ? GAPI : API) + "models", "Authorization", "Bearer " + key); return null; }
        catch (Exception e) { return badKey(e.getMessage()) ? "No aceptan esa clave. Si la acabas de crear, espera un minuto." : "No se pudo comprobar. Revisa tu internet."; }
    }

    /** Google says 400 for a wrong key; the others, 401. */
    static boolean badKey(String error) { return error != null && (error.startsWith("HTTP 401") || error.startsWith("HTTP 403") || error.startsWith("HTTP 400") && error.toLowerCase().contains("api key")); }

    /** The JSON inside an answer, without the words some models put around it. */
    static String only(String s) { int a = s.indexOf('{'), b = s.lastIndexOf('}'); return a < 0 || b < a ? s : s.substring(a, b + 1); }

    private static String chat(Context c, Object content, boolean json) throws Exception {
        JSONObject body = new JSONObject().put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", content)));
        if (json) body.put("response_format", new JSONObject().put("type", "json_object"));
        else body.put("reasoning_effort", "low");
        if (pro(c)) return answer(API, body.put("model", MODEL), Store.s(c, "openai"), json);
        String last = "";
        for (String m : FREE) for (int i = 0; i < 2; i++) try {
            return answer(GAPI, body.put("model", m), Store.s(c, "gemini"), json);
        } catch (java.io.IOException e) {
            last = String.valueOf(e.getMessage());
            if (badKey(last)) throw new Exception("Google no acepta la clave. Revísala en Ajustes");
            // some model may not know one of the extras: once more without them
            if (i == 0 && last.startsWith("HTTP 400")) { body.remove("response_format"); body.remove("reasoning_effort"); continue; }
            if (!last.matches("(?s)HTTP (400|404|429|5).*")) throw e;
            break;
        }
        throw new Exception(last.startsWith("HTTP 429") ? "La IA gratis llegó a su límite por ahora. Prueba más tarde" : "La IA de Google no respondió. Prueba en un rato");
    }

    private static String answer(String api, JSONObject body, String key, boolean json) throws Exception {
        String t = new JSONObject(Net.post(api + "chat/completions", body.toString(), "Authorization", "Bearer " + key)).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim();
        return json ? only(t) : t;
    }

    /** Kept for good: a summary is translated once. */
    static String spanish(Context c, int id, String en) throws Exception {
        File dir = new File(c.getFilesDir(), "es"), f = new File(dir, id + ".txt");
        if (L.en || !f.exists() && !ready(c)) return en;
        if (f.exists()) return Store.read(f);
        String es = chat(c, "Traduce al español latino neutro esta descripción de un videojuego. Conserva los nombres propios, no agregues nada y responde solo con la traducción:\n\n" + en, false);
        dir.mkdirs();
        Store.write(f, es);
        return es;
    }

    /** Every game seen in a photo: a shelf, the console's library, a box… [{title, platform, physical}] */
    static JSONArray games(Context c, Bitmap img) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        img.compress(Bitmap.CompressFormat.JPEG, 85, bo);
        StringBuilder names = new StringBuilder();
        for (Object[] x : Consoles.ALL) names.append(names.length() == 0 ? "" : ", ").append(x[1]);
        JSONArray content = new JSONArray()
                .put(new JSONObject().put("type", "text").put("text", "Esta foto muestra videojuegos: una repisa con cajas o cartuchos, la biblioteca de una consola, una lista o una carátula. Lee todos los títulos que se distingan, también los lomos. "
                        + "Incluye solo los que reconozcas con seguridad. Deduce la consola por la caja, el color del lomo, el cartucho o la interfaz; usa exactamente uno de estos nombres o vacío: " + names + ". "
                        + "Responde solo JSON: {\"items\":[{\"title\":\"título oficial en inglés\",\"platform\":\"\",\"physical\":true}]}. physical es false si es la pantalla de una consola. Si no hay ninguno, items vacío."))
                .put(new JSONObject().put("type", "image_url").put("image_url", new JSONObject().put("url", "data:image/jpeg;base64," + android.util.Base64.encodeToString(bo.toByteArray(), android.util.Base64.NO_WRAP))));
        JSONArray a = new JSONObject(chat(c, content, true)).optJSONArray("items");
        return a == null ? new JSONArray() : a;
    }
}
