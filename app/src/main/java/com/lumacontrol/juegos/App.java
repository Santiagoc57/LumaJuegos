package com.lumacontrol.juegos;

import android.app.Application;
import java.io.PrintWriter;
import java.io.StringWriter;

/** Keeps the last crash in files/crash.txt so it can be shared from Ajustes. */
public class App extends Application {
    @Override protected void attachBaseContext(android.content.Context c) { super.attachBaseContext(c); L.init(this); }

    @Override public void onCreate() {
        super.onCreate();
        Ui.font = getResources().getFont(R.font.gamer);
        Ui.strong = getResources().getFont(R.font.gamer_bold);
        new Thread(() -> { try { Ui.tell(this); Store.lib(this); Img.trim(this); Remind.refresh(this, false); Weekly.start(this); Cloud.start(this); } catch (Throwable ignored) { } }, "warmup").start();
        Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                StringWriter sw = new StringWriter();
                e.printStackTrace(new PrintWriter(sw));
                Store.write(new java.io.File(getFilesDir(), "crash.txt"), "Luma Juegos " + BuildConfig.VERSION_NAME + " · " + new java.util.Date() + " · Android " + android.os.Build.VERSION.RELEASE + " · " + android.os.Build.MODEL + "\n\n" + sw);
            } catch (Throwable ignored) { }
            if (prev != null) prev.uncaughtException(t, e);
        });
    }
}
