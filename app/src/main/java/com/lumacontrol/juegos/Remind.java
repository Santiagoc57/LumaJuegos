package com.lumacontrol.juegos;

import android.Manifest;
import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/** Notices with a day and an hour: releases of what you want to play, the ones you ask for and a game left running. Kept in pref «alarms». */
final class Remind {
    static final String RELEASE = "estrenos", MINE = "recordatorios", TIMER = "partidas", PLAY = "jugar";
    static final int LONG = 3;

    static LocalTime time(Context c) { try { return LocalTime.parse(Store.s(c, "remind_time", "18:00")); } catch (Exception e) { return LocalTime.of(18, 0); } }

    static String hour(LocalTime t) { int h = t.getHour() % 12 == 0 ? 12 : t.getHour() % 12; return h + ":" + String.format(Locale.ROOT, "%02d", t.getMinute()) + (t.getHour() < 12 ? " a. m." : " p. m."); }

    static boolean on(Context c, String kind) { return Store.p(c).getBoolean("n_" + kind, true); }

    static long ms(LocalDateTime t) { return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); }

    static LocalDateTime at(JSONObject x) { return Instant.ofEpochMilli(x.optLong("at")).atZone(ZoneId.systemDefault()).toLocalDateTime(); }

    /** Saturday; during the weekend, the next one. */
    static LocalDate weekend(LocalDate d) { return d.with(TemporalAdjusters.next(DayOfWeek.SATURDAY)); }

    // ---------- kept on the phone ----------
    static synchronized List<JSONObject> all(Context c) {
        List<JSONObject> l = new ArrayList<>();
        try { JSONArray a = new JSONArray(Store.s(c, "alarms", "[]")); for (int i = 0; i < a.length(); i++) l.add(a.getJSONObject(i)); } catch (JSONException ignored) { }
        l.sort((x, y) -> Long.compare(x.optLong("at"), y.optLong("at")));
        return l;
    }

    private static synchronized void save(Context c, List<JSONObject> l) { Store.put(c, "alarms", new JSONArray(l).toString()); arm(c); }

    private static JSONObject make(String kind, JSONObject g, String text, LocalDateTime at) throws JSONException { return new JSONObject().put("tag", kind + g.optInt("id")).put("kind", kind).put("game", Store.basic(g)).put("text", text).put("at", ms(at)); }

    static synchronized void put(Context c, String kind, JSONObject g, String text, LocalDateTime at) {
        try { JSONObject n = make(kind, g, text, at); List<JSONObject> l = all(c); l.removeIf(x -> x.optString("tag").equals(n.optString("tag"))); l.add(n); save(c, l); } catch (JSONException ignored) { }
    }

    static synchronized void remove(Context c, String kind, int id) { List<JSONObject> l = all(c); if (l.removeIf(x -> x.optString("tag").equals(kind + id))) save(c, l); }

    // ---------- releases ----------
    static Set<String> muted(Context c) { return new HashSet<>(Store.p(c).getStringSet("mute", new HashSet<>())); }

    static void mute(Context c, int id, boolean on) { Set<String> s = muted(c); if (on) s.add("" + id); else s.remove("" + id); Store.p(c).edit().putStringSet("mute", s).apply(); }

    /** One for each game you want that has a day ahead. */
    static synchronized void sync(Context c) {
        List<JSONObject> l = all(c);
        String before = new JSONArray(l).toString();
        l.removeIf(x -> x.optString("kind").equals(RELEASE) && x.optLong("at") > System.currentTimeMillis());
        if (on(c, RELEASE)) for (JSONObject g : waiting(c)) {
            if (!g.optString("when").isEmpty()) continue;
            LocalDateTime t = LocalDate.parse(g.optString("date")).atTime(time(c));
            if (t.isAfter(LocalDateTime.now())) try { l.add(make(RELEASE, g, "Sale hoy", t)); } catch (JSONException ignored) { }
        }
        // your hours to play: the next time of each one; the ones put off stay
        l.removeIf(x -> x.optString("kind").equals(PLAY) && !x.optBoolean("later") && x.optLong("at") > System.currentTimeMillis());
        if (on(c, PLAY)) for (JSONObject r : Routine.all(c)) try {
            LocalDateTime t = Routine.next(r.optString("days"), LocalTime.parse(r.optString("time")), LocalDateTime.now().plusSeconds(30));
            if (t != null) l.add(new JSONObject().put("tag", PLAY + r.optInt("n")).put("kind", PLAY).put("game", r.has("game") ? r.getJSONObject("game") : new JSONObject()).put("text", "").put("at", ms(t)));
        } catch (Exception ignored) { }
        l.sort((x, y) -> Long.compare(x.optLong("at"), y.optLong("at")));
        if (!new JSONArray(l).toString().equals(before)) save(c, l);
    }

    static List<JSONObject> waiting(Context c) {
        List<JSONObject> l = Store.in(c, Store.STATUS[0]);
        String today = LocalDate.now().toString();
        Set<String> no = muted(c);
        l.removeIf(g -> g.optString("date").length() != 10 || g.optString("date").compareTo(today) < 0 || no.contains("" + g.optInt("id")));
        return l;
    }

    /** Dates move: once a day, and when one is due, they're asked for again. Not on the main thread. */
    static void refresh(Context c, boolean now) {
        if (Igdb.ready(c) && (now || System.currentTimeMillis() - Store.p(c).getLong("dates", 0) > 86400_000L)) try {
            List<Integer> ids = new ArrayList<>();
            for (JSONObject g : waiting(c)) ids.add(g.optInt("id"));
            if (!ids.isEmpty()) {
                Map<Integer, JSONObject> m = Igdb.fresh(c, ids);
                for (JSONObject g : waiting(c)) {
                    JSONObject f = m.get(g.optInt("id"));
                    if (f != null && !(f.optString("date") + f.optString("when")).equals(g.optString("date") + g.optString("when"))) Store.dates(c, g.optInt("id"), f);
                }
            }
            Store.p(c).edit().putLong("dates", System.currentTimeMillis()).apply();
        } catch (Exception ignored) { }
        sync(c);
    }

    // ---------- the alarm ----------
    static void arm(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 61, new Intent(c, RemindReceiver.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        List<JSONObject> l = all(c);
        if (l.isEmpty()) { am.cancel(pi); return; }
        long at = l.get(0).optLong("at");
        if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }

    /** Shows what's due and leaves the next one set. */
    static void fire(Context c) {
        boolean release = false;
        long soon = System.currentTimeMillis() + 30_000;
        for (JSONObject x : all(c)) release |= x.optLong("at") <= soon && x.optString("kind").equals(RELEASE);
        if (release) refresh(c, true);
        List<JSONObject> due = new ArrayList<>(), keep = new ArrayList<>();
        synchronized (Remind.class) {
            for (JSONObject x : all(c)) (x.optLong("at") <= soon ? due : keep).add(x);
            if (due.isEmpty()) arm(c); else save(c, keep);
        }
        sync(c);
        for (JSONObject x : due) {
            JSONObject g = x.optJSONObject("game"), me = Store.find(c, g.optInt("id"));
            if (!on(c, x.optString("kind"))) continue;
            // the phone was off at that hour, or you're already playing
            if (x.optString("kind").equals(PLAY)) { if (System.currentTimeMillis() - x.optLong("at") < 2 * 3600_000L && !Routine.busy(c)) play(c, g); continue; }
            // it was put off, or you no longer want it
            if (x.optString("kind").equals(RELEASE) && (me == null || !me.optString("date").equals(at(x).toLocalDate().toString()))) continue;
            post(c, x);
        }
    }

    /** «Es hora de jugar», with what you're on, and buttons to start or put it off. */
    static void play(Context c, JSONObject fixed) {
        JSONObject g = fixed.optInt("id") > 0 ? fixed : Routine.pick(c), me = g == null ? null : Store.find(c, g.optInt("id"));
        double h = me == null ? 0 : me.optDouble("hours", 0);
        String text = g == null ? "Elige uno de tus juegos y dale a Empezar" : (me != null && me.optString("status").equals(Store.STATUS[1]) ? "¿Seguimos con " : "¿Le damos a ") + g.optString("title") + "?" + (h > 0 ? " Llevas " + Ui.num(h) + " h" : "");
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(PLAY, "Mi hora de jugar", NotificationManager.IMPORTANCE_DEFAULT));
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        Intent open = g == null ? new Intent(c, HomeActivity.class) : new Intent(c, GameActivity.class).putExtra("game", g.toString());
        Notification.Builder b = new Notification.Builder(c, PLAY).setSmallIcon(R.drawable.ic_pad).setColor(Ui.DEEP).setContentTitle("Es hora de jugar").setContentText(text).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 71, open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), fl));
        if (me != null) b.addAction(new Notification.Action.Builder(null, "Empezar", PendingIntent.getActivity(c, 72, new Intent(c, HomeActivity.class).putExtra("start", g.optInt("id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP), fl)).build());
        b.addAction(new Notification.Action.Builder(null, "En una hora", PendingIntent.getBroadcast(c, 73, new Intent(c, RemindReceiver.class).putExtra("later", g == null ? "{}" : Store.basic(g).toString()), fl)).build());
        if (g != null) try { byte[] raw = Net.req("GET", Igdb.IMG + "t_cover_big/" + Store.poster(c, g) + ".jpg", null); b.setLargeIcon(android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length)); } catch (Exception ignored) { }
        nm.notify(PLAY, 0, b.build());
    }

    static synchronized void later(Context c, String game) {
        c.getSystemService(NotificationManager.class).cancel(PLAY, 0);
        try { List<JSONObject> l = all(c); l.removeIf(x -> x.optBoolean("later")); l.add(new JSONObject().put("tag", "later").put("kind", PLAY).put("later", true).put("game", new JSONObject(game)).put("text", "").put("at", System.currentTimeMillis() + 3600_000L)); save(c, l); } catch (JSONException ignored) { }
    }

    static void post(Context c, JSONObject x) {
        String kind = x.optString("kind");
        JSONObject g = x.optJSONObject("game");
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(kind, kind.equals(RELEASE) ? "Estrenos" : kind.equals(TIMER) ? "Partidas" : "Recordatorios", NotificationManager.IMPORTANCE_DEFAULT));
        Intent i = kind.equals(TIMER) ? new Intent(c, HomeActivity.class) : new Intent(c, GameActivity.class).putExtra("game", g.toString());
        Notification.Builder b = new Notification.Builder(c, kind).setSmallIcon(R.drawable.ic_pad).setColor(Ui.DEEP).setContentTitle(g.optString("title")).setContentText(x.optString("text")).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, g.optInt("id"), i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        try { byte[] raw = Net.req("GET", Igdb.IMG + "t_cover_big/" + Store.poster(c, g) + ".jpg", null); b.setLargeIcon(android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length)); } catch (Exception ignored) { }
        nm.notify(kind, g.optInt("id"), b.build());
    }

    // ---------- asking ----------
    static boolean allowed(Context c) { return android.os.Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED; }

    static void permission(Activity a) { if (!allowed(a)) a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7); }

    static boolean any(Context c, int id) { for (JSONObject x : all(c)) if (x.optJSONObject("game").optInt("id") == id && !x.optString("kind").equals(TIMER)) return true; return false; }

    /** «¿Cuándo te aviso?» for one game. */
    static void ask(Activity a, JSONObject g) {
        LocalTime t = time(a);
        LocalDate today = LocalDate.now();
        int id = g.optInt("id");
        List<String> n = new ArrayList<>();
        List<Runnable> go = new ArrayList<>();
        if (g.optString("date").compareTo(today.toString()) > 0) { n.add("El día que salga" + (g.optString("when").isEmpty() ? " · " + Ui.date(g.optString("date")) : " · aún sin día exacto")); go.add(() -> release(a, g)); }
        if (today.atTime(t).isAfter(LocalDateTime.now())) { n.add("Hoy a las " + hour(t)); go.add(() -> mine(a, g, today.atTime(t))); }
        else { n.add("Hoy, en una hora"); go.add(() -> mine(a, g, LocalDateTime.now().plusHours(1))); }
        LocalDate we = weekend(today);
        n.add("El sábado · " + we.getDayOfMonth() + " " + Ui.MONTHS[we.getMonthValue() - 1]); go.add(() -> mine(a, g, we.atTime(t)));
        n.add("Todos los días, a una hora…"); go.add(() -> Routine.edit(a, null, g));
        n.add("Elegir fecha y hora…"); go.add(() -> {
            DatePickerDialog p = new DatePickerDialog(a, (v, y, m, d) -> new TimePickerDialog(a, (w, h, min) -> {
                LocalDateTime when = LocalDate.of(y, m + 1, d).atTime(h, min);
                if (when.isAfter(LocalDateTime.now())) mine(a, g, when); else Ui.notice(a, "Esa hora ya pasó", null, null);
            }, t.getHour(), t.getMinute(), false).show(), today.getYear(), today.getMonthValue() - 1, today.getDayOfMonth());
            p.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            p.show();
        });
        if (any(a, id)) { n.add("Quitar los avisos"); go.add(() -> { remove(a, MINE, id); mute(a, id, true); remove(a, RELEASE, id); List<JSONObject> rs = Routine.all(a); if (rs.removeIf(x -> x.optJSONObject("game") != null && x.optJSONObject("game").optInt("id") == id)) Routine.save(a, rs); Sheet.done(a); Ui.notice(a, "Avisos quitados", null, null); }); }
        Ui.show(Ui.dialog(a, "¿Cuándo te aviso?").setItems(n.toArray(new String[0]), (d, i) -> go.get(i).run()));
    }

    private static void mine(Activity a, JSONObject g, LocalDateTime at) {
        put(a, MINE, g, "Hoy querías jugarlo", at);
        Store.p(a).edit().putBoolean("n_" + MINE, true).apply();
        Sheet.done(a);
        Ui.notice(a, "Te aviso el " + Ui.date(at.toLocalDate().toString()) + " a las " + hour(at.toLocalTime()), null, null);
        permission(a);
    }

    /** Releases are told for what you want to play, so it goes there. */
    private static void release(Activity a, JSONObject g) {
        mute(a, g.optInt("id"), false);
        Store.p(a).edit().putBoolean("n_" + RELEASE, true).apply();
        JSONObject me = Store.find(a, g.optInt("id"));
        if (me == null || !me.optString("status").equals(Store.STATUS[0])) Store.mark(a, Collections.singletonList(g), Store.STATUS[0]);
        sync(a);
        Sheet.done(a);
        Ui.notice(a, (g.optString("when").isEmpty() ? "Te aviso el " + Ui.date(g.optString("date")) : "Te aviso cuando tenga fecha y salga") + ". Está en Quiero jugar", null, null);
        permission(a);
    }
}
