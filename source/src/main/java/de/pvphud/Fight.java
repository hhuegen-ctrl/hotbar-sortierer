package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
/** Merkt sich, wann man zuletzt von einem anderen Spieler getroffen wurde oder selbst einen getroffen hat. */
final class Fight {
    private static long hit, any; static String last = "";
    static void tick(Minecraft mc) { if (mc.player == null) { hit = any = 0; return; } var s = mc.player.getLastDamageSource(); if (s != null && s.getEntity() instanceof Player p && p != mc.player) { hit = any = System.currentTimeMillis(); last = p.getGameProfile().name(); } }
    static void hitOther(Player p) { last = p.getGameProfile().name(); hitOther(); }
    static void hitOther() { any = System.currentTimeMillis(); }
    /** Von einem Spieler angegriffen worden: danach bleibt die Musik noch 8 Sekunden leise. */
    static boolean attacked() { return hit > 0 && System.currentTimeMillis() - hit < 8000; }
    static boolean recent(int sec) { return any > 0 && System.currentTimeMillis() - any < sec * 1000L; }
}
