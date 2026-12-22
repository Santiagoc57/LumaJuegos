package com.lumacontrol.juegos;

import android.content.Context;
import org.json.JSONObject;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** The stopwatch of what you're playing; the home screen, the widget and the notices all use it. */
final class Timer {
    /** Forgetting it on overnight is normal, so more than this is asked about instead of saved. */
    static final int LONG = 600;

    static long from(Context c) { return Store.p(c).getLong("timer", 0); }

    static JSONObject game(Context c) { return from(c) == 0 ? null : Store.find(c, Store.p(c).getInt("timer_id", 0)); }

    static int minutes(Context c) { return (int) Math.round((System.currentTimeMillis() - from(c)) / 60000.0); }

    static String day(Context c) { return Instant.ofEpochMilli(from(c)).atZone(ZoneId.systemDefault()).toLocalDate().toString(); }

    static void start(Context c, JSONObject g) {
        Store.p(c).edit().putLong("timer", System.currentTimeMillis()).putInt("timer_id", g.optInt("id")).apply();
        if (Remind.on(c, Remind.TIMER)) Remind.put(c, Remind.TIMER, g, "Llevas " + Remind.LONG + " horas. ¿Sigues jugando?", LocalDateTime.now().plusHours(Remind.LONG));
        Store.changes++;
        PlayWidget.update(c);
    }

    static void clear(Context c) {
        Remind.remove(c, Remind.TIMER, Store.p(c).getInt("timer_id", 0));
        Store.p(c).edit().remove("timer").remove("timer_id").apply();
        Store.changes++;
        PlayWidget.update(c);
    }

    /** Ends it and keeps the time; the minutes, or 0 if it was less than one. */
    static int stop(Context c) {
        JSONObject g = game(c);
        int m = minutes(c);
        String day = day(c);
        clear(c);
        if (g != null && m > 0) Store.play(c, g, day, m);
        return m;
    }
}
