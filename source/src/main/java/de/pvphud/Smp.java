package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import java.util.*;
/** Befehle für DonutSMP und HugoSMP. Ein Klick schickt genau einen Befehl, nie mehrere und nie von selbst. */
enum Smp {
    DONUT("DonutSMP", "donutsmp.net"), HUGO("HugoSMP", "hugosmp.net");
    final String title, host; static Smp test; static java.util.function.Consumer<String> sink; private static long last;
    Smp(String title, String host) { this.title = title; this.host = host; }
    static class Knobs { List<String> homes = new ArrayList<>(), own = new ArrayList<>(); boolean direct; }
    boolean here() { if (test != null) return test == this; return match(Waypoints.serverIp()); }
    boolean match(String ip) { if (ip == null) return false; int c = ip.lastIndexOf(':'); if (c >= 0) ip = ip.substring(0, c); if (ip.endsWith(".")) ip = ip.substring(0, ip.length() - 1); return ip.equals(host) || ip.endsWith("." + host); }
    Knobs knobs() { return Config.get().smp.computeIfAbsent(name(), k -> { Knobs n = new Knobs(); n.direct = this == DONUT; return n; }); }
    void run(String cmd) {
        Minecraft mc = Minecraft.getInstance(); if (!here() || mc.player == null) { PvpMod.msg("Du bist gerade nicht auf " + title); return; }
        if (!knobs().direct) { mc.setScreen(new ChatScreen("/" + cmd, false)); return; }
        long now = System.currentTimeMillis(); if (now - last < 500) return; last = now; mc.setScreen(null); if (sink != null) sink.accept(cmd); else mc.player.connection.sendCommand(cmd);
    }
    /** null, wenn der Text als Befehl in Ordnung ist. */
    static String check(String c) {
        if (c.isEmpty()) return "Schreib zuerst einen Befehl hinein."; for (char x : c.toCharArray()) if (x < 32 || x == 167 || x == 127) return "Dieses Zeichen geht nicht.";
        return c.toLowerCase(Locale.ROOT).matches("(l|login|reg|register|changepassword|changepw|2fa)( .*)?") ? "Passwörter speichert die Mod nicht." : null;
    }
}
