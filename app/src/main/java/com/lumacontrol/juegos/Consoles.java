package com.lumacontrol.juegos;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;

/** The consoles this app knows (IGDB ids) and which ones you have. */
final class Consoles {
    /** id, short name, classic */
    static final Object[][] ALL = {
            {167, "PS5", false}, {130, "Switch", false}, {508, "Switch 2", false}, {48, "PS4", false}, {169, "Xbox Series", false}, {49, "Xbox One", false}, {6, "PC", false},
            {18, "NES", true}, {19, "SNES", true}, {4, "N64", true}, {21, "GameCube", true}, {5, "Wii", true}, {41, "Wii U", true},
            {33, "Game Boy", true}, {22, "GB Color", true}, {24, "GBA", true}, {20, "DS", true}, {37, "3DS", true},
            {7, "PS1", true}, {8, "PS2", true}, {9, "PS3", true}, {38, "PSP", true}, {46, "PS Vita", true},
            {64, "Master System", true}, {29, "Mega Drive", true}, {35, "Game Gear", true}, {32, "Saturn", true}, {23, "Dreamcast", true},
            {11, "Xbox", true}, {12, "Xbox 360", true}, {59, "Atari 2600", true}, {80, "Neo Geo", true}, {52, "Arcade", true}};

    static final String DEFAULT = "167,130,18,19,4,24,7,8,29";

    static String name(int id) { for (Object[] c : ALL) if ((int) c[0] == id) return (String) c[1]; return ""; }

    static int id(String name) { for (Object[] c : ALL) if (c[1].equals(name)) return (int) c[0]; return 0; }

    static boolean classic(int id) { for (Object[] c : ALL) if ((int) c[0] == id) return (boolean) c[2]; return false; }

    static List<Integer> mine(Context c) { return parse(Store.s(c, "consoles", DEFAULT)); }

    static List<Integer> parse(String s) {
        List<Integer> out = new ArrayList<>();
        for (String x : s.split(",")) try { out.add(Integer.parseInt(x.trim())); } catch (NumberFormatException ignored) { }
        return out;
    }

    static List<Integer> mine(Context c, boolean classic) {
        List<Integer> out = new ArrayList<>();
        for (int id : mine(c)) if (classic(id) == classic) out.add(id);
        return out;
    }

    /** «(167,130)» for a query: any of them. Never empty, which IGDB rejects. */
    static String in(List<Integer> l) { return l.isEmpty() ? "(167,130)" : "(" + android.text.TextUtils.join(",", l) + ")"; }
}
