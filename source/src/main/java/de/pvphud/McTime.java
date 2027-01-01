package de.pvphud;
import net.minecraft.client.multiplayer.ClientLevel;
/** Uhrzeit in der Minecraft-Welt: 1000 Ticks sind eine Stunde, Tag 0 beginnt um 6 Uhr. */
final class McTime {
    static String clock(long day) { long t = Math.floorMod(day + 6000, 24000L); return String.format("%02d:%02d", t / 1000, t % 1000 * 60 / 1000); }
    /** Ab 13000 kommen Monster, ab 23500 wird es wieder hell genug. */
    static boolean night(long day) { long t = Math.floorMod(day, 24000L); return t >= 13000 && t < 23500; }
    static String left(long day) { long t = Math.floorMod(day, 24000L), n = (night(day) ? 23500 - t : t >= 23500 ? 24000 - t + 13000 : 13000 - t) / 20; return n / 60 + ":" + String.format("%02d", n % 60); }
    static String line(ClientLevel w) { long d = w.getDayTime(); return clock(d) + " Uhr, " + (night(d) ? "Tag in " : "Nacht in ") + left(d); }
}
