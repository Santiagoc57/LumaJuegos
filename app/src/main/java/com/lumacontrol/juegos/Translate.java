package com.lumacontrol.juegos;

import android.content.Context;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import java.io.File;
import java.util.concurrent.TimeUnit;

/** English to Spanish inside the phone, free and without a key (Google's ML Kit). The first time it brings the language, some 30 MB, only over Wi-Fi. */
final class Translate {
    /** Kept for good. Off the main thread. */
    static synchronized String spanish(Context c, int id, String en) throws Exception {
        File dir = new File(c.getFilesDir(), "es"), f = new File(dir, id + ".g.txt");
        if (f.exists()) return Store.read(f);
        Translator t = Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.ENGLISH).setTargetLanguage(TranslateLanguage.SPANISH).build());
        try {
            Tasks.await(t.downloadModelIfNeeded(new DownloadConditions.Builder().requireWifi().build()), 3, TimeUnit.MINUTES);
            StringBuilder sb = new StringBuilder();
            for (String p : en.split("\n\n")) sb.append(sb.length() == 0 ? "" : "\n\n").append(Tasks.await(t.translate(p), 30, TimeUnit.SECONDS));
            dir.mkdirs();
            Store.write(f, sb.toString());
            return sb.toString();
        } finally { t.close(); }
    }
}
