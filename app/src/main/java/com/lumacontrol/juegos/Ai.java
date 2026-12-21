package com.lumacontrol.juegos;

import android.content.Context;
import android.graphics.Bitmap;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;

/** OpenAI, with your own key: reads photos of your games and puts summaries in Spanish. */
final class Ai {
    static final String MODEL = "gpt-6-luna";

    static boolean ready(Context c) { return !Store.s(c, "openai").isEmpty(); }

    private static String chat(Context c, Object content, boolean json) throws Exception {
        JSONObject body = new JSONObject().put("model", MODEL).put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", content)));
        if (json) body.put("response_format", new JSONObject().put("type", "json_object"));
        else body.put("reasoning_effort", "low");
        JSONObject r = new JSONObject(Net.post("https://api.openai.com/v1/chat/completions", body.toString(), "Authorization", "Bearer " + Store.s(c, "openai")));
        return r.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim();
    }

    /** Kept for good: a summary is translated once. */
    static String spanish(Context c, int id, String en) throws Exception {
        File dir = new File(c.getFilesDir(), "es"), f = new File(dir, id + ".txt");
        if (f.exists()) return Store.read(f);
        if (!ready(c)) return en;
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
