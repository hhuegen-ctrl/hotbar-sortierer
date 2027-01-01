package de.pvphud;
import net.minecraft.client.Minecraft;
import java.time.LocalDate;
/** Wie lange man heute schon spielt, mit Erinnerung an eine Pause. Bleibt nur auf diesem PC. */
final class Playtime {
    static class Data { String day = ""; long sec, since, seen; } private static final java.nio.file.Path FILE = Config.DIR.resolve("spielzeit.json"); private static Data d; private static long last, saved; private static double rest;
    static Data data() { if (d == null) { d = Config.read(FILE, Data.class); if (d == null) d = new Data(); } return d; }
    static void tick(Minecraft mc) { long now = System.currentTimeMillis(); if (mc.player == null) { last = 0; return; } if (last == 0) { last = now; return; } if (now - last < 1000) return; double s = Math.min(5, (now - last) / 1000.0); last = now; add(mc, s, now, LocalDate.now().toString()); }
    static void add(Minecraft mc, double s, long now, String day) {
        Data x = data(); if (!day.equals(x.day)) { x.day = day; x.sec = 0; } if (now - x.seen > 300_000) x.since = 0; x.seen = now; rest += s; long w = (long) rest; rest -= w; x.sec += w; x.since += w;
        int m = Config.get().breakMin; if (m > 0 && x.since >= m * 60L && !Fight.recent(20) && !Fight.attacked()) { x.since = 0; save(); Alerts.show("Zeit für eine kleine Pause!", 0x7BE38B, 6000); Alerts.sound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 1); PvpMod.chat("Du spielst seit " + m + " Minuten am Stück. Kurz aufstehen und etwas trinken?"); }
        if (now - saved > 60_000) save();
    }
    static void save() { if (d == null) return; saved = System.currentTimeMillis(); Config.write(FILE, d); }
    static String nice() { long m = data().sec / 60; return m < 60 ? m + " Min" : m / 60 + " Std " + m % 60 + " Min"; }
}
