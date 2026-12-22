package com.lumacontrol.juegos;

import static org.junit.Assert.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import java.util.List;

public class ParseTest {
    static final String ANSWER = "[{\"id\":7346,\"name\":\"The Legend of Zelda: Breath of the Wild\",\"first_release_date\":1488499200,\"cover\":{\"id\":1,\"image_id\":\"co3p2d\"},\"platforms\":[41,130],\"genres\":[{\"id\":31,\"name\":\"Adventure\"}],\"aggregated_rating\":97.4},"
            + "{\"id\":2,\"name\":\"Zelda\",\"platforms\":[{\"id\":18,\"name\":\"NES\"}]},{\"id\":3}]";

    @Test public void readsGames() throws Exception {
        List<JSONObject> l = Igdb.parse(new JSONArray(ANSWER));
        assertEquals(2, l.size());
        JSONObject z = l.get(0);
        assertEquals("2017-03-03", z.getString("date"));
        assertEquals("co3p2d", z.getString("poster"));
        assertEquals("Aventura", z.getJSONArray("genres").getString(0));
        assertEquals(97, z.getInt("critic"));
        assertTrue(Igdb.has(z, 130));
        assertTrue("platforms as objects", Igdb.has(l.get(1), 18));
        assertEquals("", l.get(1).getString("year"));
    }

    @Test public void picksTheRightGame() throws Exception {
        List<JSONObject> l = Igdb.parse(new JSONArray("[{\"id\":1,\"name\":\"Mario Kart 8 Deluxe Booster\",\"platforms\":[130]},{\"id\":2,\"name\":\"Mario Kart 8\",\"platforms\":[41]},{\"id\":3,\"name\":\"Mario Kart 8 Deluxe\",\"platforms\":[130]}]"));
        assertEquals(3, Igdb.closest(l, "MARIO KART 8: Deluxe", 130, "").getInt("id"));
        assertNull(Igdb.closest(l, "Celeste", 130, ""));
    }

    @Test public void vagueDates() throws Exception {
        assertEquals("En 2026", Igdb.vague("2026"));
        assertEquals("ene–mar 2027", Igdb.vague("Q1 2027"));
        assertEquals("feb 2027", Igdb.vague("Feb 2027"));
        assertEquals("", Igdb.vague("Dec 31, 2026"));
        assertEquals("", Igdb.vague("TBD"));
        assertEquals("one exact date is enough", "", Igdb.when(new JSONArray("[{\"date\":5,\"human\":\"2026\"},{\"date\":5,\"human\":\"Dec 31, 2026\"}]"), 5));
    }

    @Test public void steamAndStates() throws Exception {
        assertEquals(782330, Steam.app(new JSONObject("{\"websites\":[{\"url\":\"https://doom.com\"},{\"url\":\"https://store.steampowered.com/app/782330/DOOM\"}]}")));
        assertEquals(0, Steam.app(new JSONObject("{}")));
        assertEquals(7.5, Rate.at(74, 100), 0.001);
        assertEquals(0.5, Rate.at(-3, 100), 0.001);
        assertEquals("21 dic", GameActivity.shortDate("2026-12-21", 2026));
        assertEquals("mar 2024", GameActivity.shortDate("2024-03-05", 2026));
        java.time.LocalDateTime mon = java.time.LocalDateTime.of(2026, 12, 21, 20, 0);
        assertEquals("the hour passed: tomorrow", "2026-12-22T20:00", Routine.next("1234567", java.time.LocalTime.of(20, 0), mon).toString());
        assertEquals("2026-12-21T21:30", Routine.next("1", java.time.LocalTime.of(21, 30), mon).toString());
        assertEquals("only Mondays: in a week", "2026-12-28T19:00", Routine.next("1", java.time.LocalTime.of(19, 0), mon).toString());
        assertNull(Routine.next("", java.time.LocalTime.of(19, 0), mon));
        assertEquals("Lunes, miércoles y sábado", Routine.days("136"));
        assertEquals("Fines de semana", Routine.days("67"));
        assertEquals("Japón", Igdb.region("Japan"));
        assertEquals("Completado", Store.today(new JSONObject("{\"status\":\"Terminado\"}")).optString("status"));
        assertEquals("Jugando", Store.today(new JSONObject("{\"status\":\"En pausa\"}")).optString("status"));
        assertEquals("2026-12-26", Remind.weekend(java.time.LocalDate.of(2026, 12, 21)).toString());
        assertEquals("6:05 p. m.", Remind.hour(java.time.LocalTime.of(18, 5)));
    }

    @Test public void yearInNumbers() throws Exception {
        List<JSONObject> all = new java.util.ArrayList<>();
        for (int i = 1; i < 7; i++) all.add(new JSONObject().put("id", i).put("title", "J" + i).put("status", "Completado").put("finished", i < 6 ? "2026-0" + i + "-10" : "").put("platform", i < 5 ? 18 : 167).put("year", "199" + i).put("score", i).put("genres", new JSONArray().put("Plataformas")));
        all.add(new JSONObject().put("id", 9).put("status", "Quiero jugar"));
        JSONArray s = new JSONArray("[{\"id\":1,\"date\":\"2026-03-01\",\"min\":60},{\"id\":2,\"date\":\"2026-03-02\",\"min\":90},{\"id\":2,\"date\":\"2026-05-02\",\"min\":30},{\"id\":2,\"date\":\"2025-05-02\",\"min\":999}]");
        Year y = Year.of(all, s, 2026);
        assertEquals(5, y.done.size());
        assertEquals(6, y.total);
        assertEquals(180, y.played);
        assertEquals(3, y.days);
        assertEquals(2, y.streak);
        assertEquals(150, y.months[2]);
        assertTrue("few this year", y.whole);
        assertEquals("J5", y.best.get(0).optString("title"));
        assertEquals("Alma retro", Year.type(y)[0]);
        assertTrue("a year with nothing talks about the collection", Year.of(all, s, 2024).whole);
    }

    @Test public void streakAndHours() {
        java.time.LocalDate d = java.time.LocalDate.of(2026, 12, 21);
        java.util.Set<String> days = new java.util.HashSet<>(java.util.Arrays.asList("2026-12-20", "2026-12-19", "2026-12-17"));
        assertEquals("today still counts tomorrow", 2, Store.streak(days, d));
        days.add("2026-12-21");
        assertEquals(3, Store.streak(days, d));
        assertEquals(0, Store.streak(new java.util.HashSet<>(), d));
        assertEquals(2.5, Store.hours(1, 90), 0.001);
        assertEquals(0, Store.hours(0.5, -60), 0.001);
        assertEquals("1 h 30", Sheet.span(90));
    }

    @Test public void consolesAndTimes() {
        assertEquals("PS5", Consoles.name(167));
        assertTrue(Consoles.classic(Consoles.id("SNES")));
        assertEquals(3, Consoles.parse("167, 130,,18").size());
        assertEquals("—", Igdb.hours(0));
        assertEquals("30 min", Igdb.hours(1800));
        assertEquals("12 h", Igdb.hours(43200));
        assertEquals("a b", Igdb.esc("a\"b"));
    }

    @Test public void invitations() {
        String id = "abcdefghij0123456789abcdefghij", sec = "zyxwvutsrq9876543210zyxwvutsrq";
        String[] k = Invite.read("Te invito 🎮\n\n" + Invite.code(id, sec) + "\n");
        assertArrayEquals(new String[]{id, sec}, k);
        assertNull(Invite.read("hola"));
        assertNull(Invite.read(null));
        assertNull(Invite.read(Invite.TAG + "xx"));
    }

    @Test public void answersOfTheAi() {
        assertEquals("{\"a\":1}", Ai.only("```json\n{\"a\":1}\n```"));
        assertTrue(Ai.badKey("HTTP 400: API key not valid"));
        assertFalse(Ai.badKey("HTTP 400: unknown field"));
    }
}
