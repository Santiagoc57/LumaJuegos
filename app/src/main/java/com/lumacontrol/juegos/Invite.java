package com.lumacontrol.juegos;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A code with your IGDB access, so whoever you invite skips that step. It never carries your games. */
final class Invite {
    static final String TAG = "LUMAJUEGOS:";

    static String code(String id, String secret) { return TAG + Base64.getUrlEncoder().withoutPadding().encodeToString((id + ":" + secret).getBytes(StandardCharsets.UTF_8)); }

    /** {id, secret} inside a pasted message (the whole chat message will do), or null. */
    static String[] read(String text) {
        Matcher m = Pattern.compile(TAG + "([A-Za-z0-9_-]+)").matcher(text == null ? "" : text);
        try {
            String[] k = m.find() ? new String(Base64.getUrlDecoder().decode(m.group(1)), StandardCharsets.UTF_8).split(":") : new String[0];
            return k.length == 2 && k[0].matches("[a-z0-9]{20,40}") && k[1].matches("[a-z0-9]{20,40}") ? k : null;
        } catch (IllegalArgumentException e) { return null; }
    }
}
