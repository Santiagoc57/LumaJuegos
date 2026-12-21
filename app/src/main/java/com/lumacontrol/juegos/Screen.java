package com.lumacontrol.juegos;

import android.app.Activity;

/** Every screen: «back» first closes what's open on top (a selection, the «+» menu). */
abstract class Screen extends Activity {
    final Selection picks = new Selection(this);

    @Override public void onBackPressed() { if (picks.active()) picks.clear(); else super.onBackPressed(); }
}
