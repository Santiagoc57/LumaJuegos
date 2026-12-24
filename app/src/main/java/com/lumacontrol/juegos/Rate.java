package com.lumacontrol.juegos;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.*;

/** The rating box: ten stars you tap or drag, half a star at a time, the state and the console. */
final class Rate {
    /** Gold of the stars, and of the empty ones. */
    static int star() { return Ui.light ? 0xFFD99A06 : 0xFFFACC15; }
    static int off() { return Ui.light ? 0xFFDCC27C : 0xFF7A661B; }

    /** Where you touch → stars, in halves, never less than half. */
    static double at(float x, float width) { return Math.max(0.5, Math.min(10, Math.ceil(x / width * 20) / 2)); }

    static void show(Activity a, JSONObject g) {
        int id = g.optInt("id");
        JSONObject me = Store.find(a, id) == null ? new JSONObject() : Store.find(a, id);
        double was = me.optDouble("score", 0);
        double[] v = {was};
        // rating a game says you played it
        String[] st = {me.optString("status").isEmpty() || me.optString("status").equals(Store.STATUS[0]) ? Store.STATUS[2] : me.optString("status")};
        List<Integer> on = new ArrayList<>();
        for (int c : Consoles.mine(a)) if (Igdb.on(g, c)) on.add(c);
        for (Object[] c : Consoles.ALL) if (Igdb.has(g, (int) c[0]) && !on.contains((int) c[0])) on.add((int) c[0]);
        int[] plat = {me.optInt("platform") > 0 ? me.optInt("platform") : on.isEmpty() ? 0 : on.get(0)};
        if (plat[0] > 0 && !on.contains(plat[0])) on.add(0, plat[0]);

        Dialog d = new Dialog(a, Ui.plain());
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = Ui.col(a);
        box.setBackground(Ui.round(Ui.PANEL, Ui.dp(a, 24)));
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 22), Ui.dp(a, 20), Ui.dp(a, 10));
        LinearLayout head = Ui.row(a);
        head.addView(Ui.bold(a, "Calificar", 22), new LinearLayout.LayoutParams(0, -2, 1));
        TextView n = Ui.bold(a, "", 24);
        n.setTextColor(Ui.GOLD);
        head.addView(n);
        box.addView(head);
        box.addView(Ui.one(Ui.text(a, g.optString("title"), 13, Ui.DIM)));
        Runnable draw = () -> n.setText(v[0] > 0 ? Ui.num(v[0]) : "");
        draw.run();
        box.addView(new Stars(a, v, draw), Ui.lp(a, -1, 52, 0, 12, 0, 8));
        box.addView(Ui.pills(a, Sheet.SHORT, Sheet.ICON, Store.COLOR, i -> Store.STATUS[i].equals(st[0]), i -> st[0] = Store.STATUS[i]), Ui.lp(a, -1, -2, 0, 4, 0, 0));
        if (!on.isEmpty()) {
            String[] names = new String[on.size()];
            for (int i = 0; i < names.length; i++) names[i] = Consoles.name(on.get(i));
            box.addView(Ui.chips(a, names, i -> on.get(i) == plat[0], i -> plat[0] = on.get(i)), Ui.lp(a, -1, -2, 0, 12, 0, 8));
        }
        LinearLayout row = Ui.row(a);
        if (was > 0) row.addView(button(a, "Quitar nota", (Ui.light ? Ui.BAD : 0xFFFDBAB0), () -> { d.dismiss(); save(a, g, 0, st[0], plat[0]); }));
        row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
        row.addView(button(a, "Cancelar", Ui.SOFT, d::dismiss));
        row.addView(button(a, "Guardar", Ui.LIVE, () -> { d.dismiss(); save(a, g, v[0], st[0], plat[0]); }));
        box.addView(row);
        d.setContentView(box);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        d.show();
        w.setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels - Ui.dp(a, 32), Ui.dp(a, 420)), ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static void save(Activity a, JSONObject g, double score, String status, int platform) {
        Runnable undo = Store.undo(a, g.optInt("id"));
        try { Store.save(a, g, new JSONObject().put("score", score).put("status", status).put("platform", platform)); } catch (JSONException ignored) { }
        Sheet.done(a);
        Ui.notice(a, score > 0 ? "Tu nota: " + Ui.num(score) : "Guardado: " + status, "Deshacer", () -> { undo.run(); Sheet.done(a); });
    }

    private static TextView button(Context c, String label, int color, Runnable go) {
        TextView t = Ui.bold(c, label, 14);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(c, 10), 0, Ui.dp(c, 10), 0);
        t.setMinHeight(Ui.dp(c, 48));
        t.setOnClickListener(x -> go.run());
        return t;
    }

    static final class Stars extends View {
        final double[] v;
        final Runnable changed;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path star = new Path();

        Stars(Context c, double[] v, Runnable changed) {
            super(c);
            this.v = v;
            this.changed = changed;
            p.setStrokeJoin(Paint.Join.ROUND);
            setContentDescription("Estrellas, de media en media");
        }

        @Override protected void onDraw(Canvas c) {
            float cell = getWidth() / 10f, r = cell * 0.40f, cy = getHeight() / 2f;
            for (int i = 0; i < 10; i++) {
                float cx = cell * (i + 0.5f);
                star.rewind();
                for (int k = 0; k < 10; k++) {
                    double an = -Math.PI / 2 + k * Math.PI / 5, q = k % 2 == 0 ? r : r * 0.46;
                    float x = (float) (cx + q * Math.cos(an)), y = (float) (cy + q * Math.sin(an));
                    if (k == 0) star.moveTo(x, y); else star.lineTo(x, y);
                }
                star.close();
                p.setStrokeWidth(cell * 0.07f);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(off());
                c.drawPath(star, p);
                double fill = Math.max(0, Math.min(1, v[0] - i));
                if (fill <= 0) continue;
                c.save();
                c.clipRect(cx - cell / 2, 0, (float) (cx - cell / 2 + cell * fill), getHeight());
                p.setStyle(Paint.Style.FILL_AND_STROKE);
                p.setColor(star());
                c.drawPath(star, p);
                c.restore();
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
            double n = at(e.getX(), getWidth());
            if (n != v[0]) { v[0] = n; performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); invalidate(); changed.run(); }
            return true;
        }
    }
}
