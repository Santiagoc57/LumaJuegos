package com.lumacontrol.juegos;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;
import java.util.List;

/** What you're playing, on the home screen: «Empezar» starts the stopwatch and «Terminar» saves the time, without opening the app. */
public class PlayWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { later(c); }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) { later(c); }

    private void later(Context c) {
        PendingResult r = goAsync();
        Context app = c.getApplicationContext();
        new Thread(() -> { try { draw(app); } catch (Exception ignored) { } finally { if (r != null) r.finish(); } }).start();
    }

    static void update(Context c) {
        Context app = c.getApplicationContext();
        if (AppWidgetManager.getInstance(app).getAppWidgetIds(new ComponentName(app, PlayWidget.class)).length > 0) Ui.WORK.submit(() -> { try { draw(app); } catch (Exception ignored) { } });
    }

    /** The one it shows: with the stopwatch on, that one; if not, the one you left it on. */
    static JSONObject shown(Context c, List<JSONObject> l) {
        JSONObject on = Timer.game(c);
        if (on != null) return on;
        int id = Store.p(c).getInt("widget_id", 0);
        for (JSONObject g : l) if (g.optInt("id") == id) return g;
        return l.isEmpty() ? last(c) : l.get(0);
    }

    /** With nothing marked as «Jugando»: the last one you played, if it was in the past two weeks. */
    static JSONObject last(Context c) {
        org.json.JSONArray a = Store.sessions(c);
        JSONObject s = null;
        for (int i = 0; i < a.length(); i++) if (s == null || a.optJSONObject(i).optLong("t") > s.optLong("t")) s = a.optJSONObject(i);
        return s == null || System.currentTimeMillis() - s.optLong("t") > 14 * 86400_000L ? null : Store.find(c, s.optInt("id"));
    }

    /** From its buttons (they reach RemindReceiver, which other apps can't call). */
    static void act(Context c, String what, int id) {
        List<JSONObject> l = Store.in(c, Store.STATUS[1]);
        JSONObject g = shown(c, l);
        if (what.equals("next") && Timer.game(c) == null && l.size() > 1) Store.p(c).edit().putInt("widget_id", l.get((l.indexOf(g) + 1) % l.size()).optInt("id")).commit();
        else if (what.equals("start") && Timer.game(c) == null && Store.find(c, id) != null) { Store.p(c).edit().putInt("widget_id", id).apply(); Timer.start(c, Store.find(c, id)); }
        else if (what.equals("stop") && Timer.game(c) != null && Timer.minutes(c) <= Timer.LONG) Timer.stop(c);
        draw(c);
    }

    static PendingIntent tell(Context c, int code, String what, int id) { return PendingIntent.getBroadcast(c, code, new Intent(c, RemindReceiver.class).setAction("widget." + what).putExtra("widget", what).putExtra("id", id), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE); }

    static PendingIntent open(Context c, int code, Intent i) { return PendingIntent.getActivity(c, code, i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE); }

    static synchronized void draw(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, PlayWidget.class));
        if (ids.length == 0) return;
        List<JSONObject> l = Store.in(c, Store.STATUS[1]);
        JSONObject g = shown(c, l);
        boolean on = Timer.game(c) != null, late = on && Timer.minutes(c) > Timer.LONG;
        Bitmap pic = g == null ? null : rounded(Img.load(c, Store.poster(c, g), "cover_big", 264));
        for (int id : ids) {
            boolean low = m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 200) < 100;
            RemoteViews v = new RemoteViews(c.getPackageName(), low ? R.layout.widget_low : R.layout.widget);
            Intent home = new Intent(c, HomeActivity.class);
            PendingIntent choose = open(c, 81, new Intent(home).setAction("widget.choose").putExtra("choose", true));
            if (g == null) {
                v.setViewVisibility(R.id.w_pic, View.GONE);
                v.setTextViewText(R.id.w_kick, "LUMA JUEGOS");
                v.setTextViewText(R.id.w_title, "¿Qué vas a jugar?");
                v.setTextViewText(R.id.w_sub, "Elige uno y arranca el cronómetro");
                v.setViewVisibility(R.id.w_time, View.GONE);
                v.setViewVisibility(R.id.w_next, View.GONE);
                v.setTextViewText(R.id.w_go, "Elegir");
                v.setOnClickPendingIntent(R.id.w_go, choose);
                v.setOnClickPendingIntent(R.id.w_box, open(c, 82, home));
            } else {
                v.setViewVisibility(R.id.w_pic, View.VISIBLE);
                if (pic != null) v.setImageViewBitmap(R.id.w_pic, pic);
                v.setContentDescription(R.id.w_pic, g.optString("title"));
                v.setTextViewText(R.id.w_kick, on ? "JUGANDO AHORA" : l.isEmpty() ? "LO ÚLTIMO QUE JUGASTE" : "SEGUIR JUGANDO");
                v.setTextViewText(R.id.w_title, g.optString("title"));
                double h = g.optDouble("hours", 0);
                String con = Consoles.name(g.optInt("platform"));
                v.setTextViewText(R.id.w_sub, (h > 0 ? "Llevas " + Ui.num(h) + " h" : "Sin tiempo anotado") + (con.isEmpty() ? "" : " · " + con));
                v.setViewVisibility(R.id.w_sub, on ? View.GONE : View.VISIBLE);
                v.setViewVisibility(R.id.w_time, on ? View.VISIBLE : View.GONE);
                v.setChronometer(R.id.w_time, android.os.SystemClock.elapsedRealtime() - (on ? System.currentTimeMillis() - Timer.from(c) : 0), null, on);
                v.setViewVisibility(R.id.w_next, !on && l.size() != 1 ? View.VISIBLE : View.GONE);
                v.setOnClickPendingIntent(R.id.w_next, l.isEmpty() ? choose : tell(c, 83, "next", 0));
                v.setTextViewText(R.id.w_go, on ? "Terminar" : "Empezar");
                // left on for many hours: the app asks how long it really was
                v.setOnClickPendingIntent(R.id.w_go, late ? open(c, 84, new Intent(home).setAction("widget.finish").putExtra("finish", true)) : on ? tell(c, 85, "stop", 0) : tell(c, 86, "start", g.optInt("id")));
                v.setOnClickPendingIntent(R.id.w_box, open(c, 87, new Intent(c, GameActivity.class).putExtra("game", Store.basic(g).toString())));
            }
            m.updateAppWidget(id, v);
        }
    }

    /** Widgets can't clip, so the cover itself gets round corners. */
    static Bitmap rounded(Bitmap b) {
        if (b == null) return null;
        Bitmap o = Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        float r = b.getWidth() * 0.09f;
        new Canvas(o).drawRoundRect(0, 0, b.getWidth(), b.getHeight(), r, r, p);
        return o;
    }
}
