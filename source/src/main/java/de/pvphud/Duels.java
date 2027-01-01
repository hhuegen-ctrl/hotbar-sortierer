package de.pvphud;
import java.util.*;
/** Duell-Tagebuch: man trägt Siege und Niederlagen selbst ein. Bleibt nur auf diesem PC. */
final class Duels {
    static class Duel { String who = ""; boolean win; long t; } static class Data { List<Duel> list = new ArrayList<>(); }
    record Score(String who, int win, int loss) { int all() { return win + loss; } int percent() { return all() == 0 ? 0 : Math.round(100f * win / all()); } }
    private static final java.nio.file.Path FILE = Config.DIR.resolve("duelle.json"); private static Data data;
    static List<Duel> list() { if (data == null) { data = Config.read(FILE, Data.class); if (data == null || data.list == null) data = new Data(); data.list.removeIf(d -> d == null || d.who == null || !d.who.matches("[.A-Za-z0-9_]{1,17}")); } return data.list; }
    static String add(String who, boolean win) { if (!who.matches("[.A-Za-z0-9_]{1,17}")) return "Schreib den Namen deines Gegners hinein."; Duel d = new Duel(); d.who = who; d.win = win; d.t = System.currentTimeMillis(); list().add(d); while (list().size() > 5000) list().remove(0); save(); int g = Config.get().weekGoal; if (win && g > 0 && week(0)[0] == g) { Alerts.show("Wochenziel geschafft: " + g + " Siege!", 0xFFD54F, 4000); Alerts.sound(net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, .7f, 1); } return null; }
    static void undo() { if (!list().isEmpty()) { list().remove(list().size() - 1); save(); } }
    static void save() { Config.write(FILE, data); }
    static Score total() { int w = 0; for (Duel d : list()) if (d.win) w++; return new Score("", w, list().size() - w); }
    /** Ein Eintrag je Gegner, der mit den meisten Duellen zuerst. */
    static List<Score> scores() { Map<String, int[]> m = new LinkedHashMap<>(); Map<String, String> n = new HashMap<>(); for (Duel d : list()) { String k = d.who.toLowerCase(Locale.ROOT); n.put(k, d.who); m.computeIfAbsent(k, x -> new int[2])[d.win ? 0 : 1]++; } List<Score> l = new ArrayList<>(); m.forEach((k, v) -> l.add(new Score(n.get(k), v[0], v[1]))); l.sort(Comparator.comparingInt(Score::all).reversed()); return l; }
    /** Gegen wen man am besten bzw. schlechtesten ist, ab 3 Duellen. */
    static Score extreme(boolean best) { Score r = null; for (Score s : scores()) if (s.all() >= 3 && (r == null || (best ? s.percent() > r.percent() : s.percent() < r.percent()))) r = s; return r; }
    /** „3 : 1“ gegen diesen Spieler, leer ohne Duelle. */
    static String score(String who) { for (Score s : scores()) if (s.who().equalsIgnoreCase(who)) return s.win() + " : " + s.loss(); return ""; }
    /** Siege und Niederlagen in der Woche vor „back“ Wochen, ab Montag. */
    static int[] week(int back) { var z = java.time.ZoneId.systemDefault(); var m = java.time.LocalDate.now(z).with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)).minusWeeks(back); long a = m.atStartOfDay(z).toInstant().toEpochMilli(), b = m.plusWeeks(1).atStartOfDay(z).toInstant().toEpochMilli(); int w = 0, l = 0; for (Duel d : list()) if (d.t >= a && d.t < b) { if (d.win) w++; else l++; } return new int[]{w, l}; }
    static int streak() { int n = 0; for (int i = list().size() - 1; i >= 0 && list().get(i).win; i--) n++; return n; }
}
