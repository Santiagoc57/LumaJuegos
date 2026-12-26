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
    static final String CODE = "XQ7";

    static String hide(String s, String title) { return title.length() < 3 ? s : s.replaceAll("(?<![\\p{L}\\d])" + java.util.regex.Pattern.quote(title) + "(?![\\p{L}\\d])", CODE); }

    static int count(String s, String of) { return s.split(of, -1).length; }

    /** Kept for good. Off the main thread. */
    static synchronized String spanish(Context c, int id, String title, String en) throws Exception {
        File dir = new File(c.getFilesDir(), "es"), f = new File(dir, id + ".g2.txt");
        if (f.exists()) return Store.read(f);
        Translator t = Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.ENGLISH).setTargetLanguage(TranslateLanguage.SPANISH).build());
        try {
            Tasks.await(t.downloadModelIfNeeded(new DownloadConditions.Builder().requireWifi().build()), 3, TimeUnit.MINUTES);
            StringBuilder sb = new StringBuilder();
            for (String p : en.split("\n\n")) {
                // the name of the game goes as a code, or «Dreams» would come back as «Los sueños»
                String es = Tasks.await(t.translate(hide(p, title)), 30, TimeUnit.SECONDS);
                if (count(es, CODE) != count(hide(p, title), CODE)) es = Tasks.await(t.translate(p), 30, TimeUnit.SECONDS);
                sb.append(sb.length() == 0 ? "" : "\n\n").append(es.replace(CODE, title));
            }
            dir.mkdirs();
            Store.write(f, sb.toString());
            return sb.toString();
        } finally { t.close(); }
    }
}
