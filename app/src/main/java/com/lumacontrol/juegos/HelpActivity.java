package com.lumacontrol.juegos;

import android.content.Intent;
import android.widget.TextView;

/** Help of Luma Juegos. */
public class HelpActivity extends Help {
    @Override String name() { return "Luma Juegos"; }
    @Override int accent() { return Ui.LIVE; }
    @Override boolean light() { return Ui.light; }
    @Override String credits() { return "Datos y carátulas de IGDB.com"; }
    @Override TextView text(String s, float sp, int color) { TextView t = super.text(s, sp, color); t.setTypeface(Ui.font); return t; }
    @Override TextView bold(String s, float sp, int color) { TextView t = super.bold(s, sp, color); t.setTypeface(Ui.strong); return t; }

    @Override String[][] how() {
        return new String[][]{
                {"👆", "Deja hundida una carátula", "Eliges varias a la vez y les pones estado, lista o las quitas."},
                {"➕", "El botón +", "Estado, consola, tu nota y el corazón, todo en un solo lugar."},
                {"⏱️", "Empezar", "Cuenta el tiempo que juegas y lo suma al juego."},
                {"📷", "Varios de una", "Tómale una foto a tu repisa y reconozco los títulos. Necesita una IA."},
                {"🏆", "Tu año", "En Perfil, tus números listos para compartir."}};
    }

    @Override String[][] privacy() {
        return new String[][]{
                {"📱", "Se queda en tu teléfono", "Tus juegos, diario, horas, listas y claves. No hay servidor propio ni anuncios."},
                {"☁️", "Tu copia de Google", "Si la tienes encendida, Android guarda tu biblioteca ahí. Las claves nunca van."},
                {"🎮", "IGDB", "Le llega lo que buscas, para traer fichas y carátulas."},
                {"🤖", "La IA que conectes", "Solo le llegan las fotos que elijas y los resúmenes para traducir. En el plan gratis, Google puede usarlos para mejorar sus productos."},
                {"🔤", "El traductor", "Las descripciones se traducen dentro de tu teléfono. A Google le llegan datos técnicos de uso, no los textos."},
                {"⬆️", "Versiones nuevas", "Una vez al día la app mira en GitHub si hay versión nueva. No manda datos tuyos."}};
    }

    @Override String wipe() {
        int n = Store.all(this).size();
        return (n == 0 ? "Se borran" : "Se borran " + (n == 1 ? "tu juego" : "tus " + n + " juegos") + ",") + " tu diario, tus listas y tus claves. Si los quieres conservar, primero ve a Ajustes y toca «Guardar copia».";
    }

    @Override void invite() {
        dialog("Invitar a alguien").setItems(new String[]{"1. Enviar la app", "2. Enviar la invitación"}, (d, w) -> { if (w == 0) sendApp(); else code(); }).show();
    }

    void code() {
        if (!Igdb.ready(this)) { android.widget.Toast.makeText(this, "Primero conecta IGDB en Ajustes", android.widget.Toast.LENGTH_LONG).show(); return; }
        dialog("Enviar la invitación").setMessage("Lleva tu acceso a IGDB (ID y secreto), para que esa persona no tenga que sacar el suyo. No lleva tus juegos ni tus notas.\n\nMándala solo a alguien de confianza. Si algún día quieres anularla, crea un secreto nuevo en Twitch.")
                .setPositiveButton("Enviar", (d, w) -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,
                        "Te invito a Luma Juegos 🎮\n\n1. Instala la app que te mandé.\n2. Copia este mensaje completo.\n3. En la app toca «Pegar invitación».\n\n" + Invite.code(Store.s(this, "igdb_id"), Store.s(this, "igdb_secret"))), "Enviar invitación")))
                .setNegativeButton("Cancelar", null).show();
    }
}
