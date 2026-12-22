package com.lumacontrol.juegos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The hour came, or the phone restarted (which forgets alarms): show what's due and set the next. */
public class RemindReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent i) {
        PendingResult r = goAsync();
        Context c = ctx.getApplicationContext();
        new Thread(() -> { try { if (i.hasExtra("widget")) PlayWidget.act(c, i.getStringExtra("widget"), i.getIntExtra("id", 0)); else if (i.hasExtra("later")) Remind.later(c, i.getStringExtra("later")); else Remind.fire(c); } catch (Exception ignored) { } finally { r.finish(); } }).start();
    }
}
