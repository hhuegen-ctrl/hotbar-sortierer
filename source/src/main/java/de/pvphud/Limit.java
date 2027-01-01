package de.pvphud;
import net.minecraft.client.Minecraft;
import java.time.LocalDate;
import java.util.regex.*;
/** Tageslimit für DonutSMP: zählt, was man heute ausgibt, und fragt nach, bevor /pay darüber geht. */
final class Limit {
    static class Day { String date = ""; long sum; } private static final java.nio.file.Path FILE = Config.DIR.resolve("ausgaben.json"); private static Day day; private static String ok; static long asked;
    private static final Pattern PAY = Pattern.compile("pay\\s+(\\S+)\\s+(\\S+)(?:\\s.*)?", Pattern.CASE_INSENSITIVE), BUY = Pattern.compile("^\\W*(?:you (?:have )?(?:successfully )?(?:bought|purchased)|du hast .*gekauft)\\b.*?\\$\\s?([\\d.,]+\\s?[kmb]?)", Pattern.CASE_INSENSITIVE);
    static Day day() { if (day == null) { day = Config.read(FILE, Day.class); if (day == null || day.date == null) day = new Day(); } String t = LocalDate.now().toString(); if (!t.equals(day.date)) { day.date = t; day.sum = 0; } return day; }
    static void add(long n) { if (n <= 0) return; Day d = day(); long l = Config.get().dayLimit, b = d.sum; d.sum += n; Config.write(FILE, d); if (l > 0 && d.sum >= l && b < l) { Alerts.show("Tageslimit erreicht!", 0xFF6B6B, 5000); Alerts.sound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), 1, .7f); PvpMod.chat("Du hast heute " + PayScreen.nice(d.sum) + " ausgegeben. Dein Limit ist " + PayScreen.nice(l) + "."); } else if (l > 0 && d.sum >= l * 8 / 10 && b < l * 8 / 10) PvpMod.chat("Schon 80 % von deinem Tageslimit ausgegeben."); }
    static void reset() { day().sum = 0; Config.write(FILE, day); }
    /** Preis aus einer Server-Nachricht: „1,234,567“, „1.5M“; -1, wenn nichts passt. */
    static long price(String s) { Matcher m = BUY.matcher(Fight.plain(s)); if (!m.find()) return -1; String n = m.group(1).replace(" ", "").replaceAll("[.,]$", ""); if (n.matches("\\d{1,3}(,\\d{3})+(\\.\\d+)?")) n = n.replace(",", "").replaceAll("\\..*", ""); else if (n.matches("\\d+\\.\\d+")) n = n.replaceAll("\\..*", ""); return PayScreen.money(n); }
    static void said(String s) { if (Smp.DONUT.here()) { long l = price(s); if (l > 0) add(l); } }
    /** false: der Befehl wird erst nach einer Nachfrage geschickt. */
    static boolean allow(String cmd) {
        if (!Smp.DONUT.here()) return true; Matcher m = PAY.matcher(cmd); if (!m.matches()) return true; long n = PayScreen.money(m.group(2)); if (n <= 0) return true; long l = Config.get().dayLimit, now = day().sum; if (l <= 0 || now + n <= l || cmd.equals(ok)) { ok = null; add(n); return true; }
        asked++; var mc = Minecraft.getInstance(); mc.execute(() -> mc.setScreen(new SureScreen(null, "Über dem Tageslimit!", "Trotzdem", () -> { ok = cmd; if (Smp.sink != null) { if (allow(cmd)) Smp.sink.accept(cmd); } else if (mc.player != null) mc.player.connection.sendCommand(cmd); mc.setScreen(null); }, PayScreen.nice(n) + " an " + m.group(1), "Heute schon ausgegeben: " + PayScreen.nice(now), "Dein Limit: " + PayScreen.nice(l)))); return false;
    }
    static String text() { long l = Config.get().dayLimit; return "Heute " + PayScreen.nice(day().sum) + (l > 0 ? " von " + PayScreen.nice(l) : " ausgegeben"); }
}
