package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import java.util.*;
import java.util.regex.*;
/** Merkt sich, mit wem man gerade kämpft, und erkennt, wer gewonnen hat. Schaut nur zu, macht im Kampf nichts. */
final class Fight {
    private static long any, result, boom; static String last = ""; private record Foe(Player p, long at) {} private static final Map<UUID, Foe> foes = new LinkedHashMap<>(); private static boolean dead; private static Object level;
    static void tick(Minecraft mc) {
        if (mc.player == null) { any = 0; foes.clear(); dead = false; return; } if (mc.level != level) { level = mc.level; foes.clear(); dead = false; } long now = System.currentTimeMillis();
        var s = mc.player.getLastDamageSource(); if (s != null && s.getEntity() instanceof Player p && p != mc.player) { any = now; met(p); }
        // Habe ich jemanden getroffen? Auch mit Crystal oder Bogen; beim Anchor nennt der Server keinen Namen, da zählt die Nähe.
        for (Player o : mc.level.players()) if (o != mc.player && !o.isDeadOrDying()) { var d = o.getLastDamageSource(); if (d != null && d.getEntity() == mc.player || now - boom < 1500 && o.hurtTime > 0 && o.distanceTo(mc.player) < 12) hitOther(o); }
        foes.values().removeIf(f -> now - f.at > 15_000);
        // Wer steht noch? Ich zuerst: fallen beide gleichzeitig, zählt es als verloren.
        if (!mc.player.isAlive()) { if (!dead) { dead = true; if (!foes.isEmpty()) finish(last, false); } return; } dead = false;
        for (Foe f : List.copyOf(foes.values())) if (f.p.isDeadOrDying() || f.p.deathTime > 0) { foes.remove(f.p.getUUID()); note(f.p.getGameProfile().name(), true); }
    }
    private static void met(Player p) { if (p.isDeadOrDying()) return; last = p.getGameProfile().name(); Report.begin(last); foes.put(p.getUUID(), new Foe(p, System.currentTimeMillis())); }
    static void hitOther(Player p) { met(p); hitOther(); }
    static void hitOther() { any = System.currentTimeMillis(); }
    /** Crystal zerschlagen oder Anchor benutzt. */
    static void boom() { boom = System.currentTimeMillis(); }
    /** Getroffen worden oder selbst getroffen: danach bleibt die Musik noch 8 Sekunden leise. */
    static boolean attacked() { return any > 0 && System.currentTimeMillis() - any < 8000; }
    static boolean recent(int sec) { return any > 0 && System.currentTimeMillis() - any < sec * 1000L; }
    private static void finish(String who, boolean win) { foes.clear(); note(who, win); }
    private static void note(String who, boolean win) { result = System.currentTimeMillis(); boolean rev = win && Foes.revenge().stream().anyMatch(d -> d.who.equalsIgnoreCase(who)); Report.end(who, win); if (win) KillFx.go(who); boolean auto = Config.get().duelAuto; if (!auto || Duels.add(who, win) != null) return; Rank.check(); if (rev) PvpMod.chat("Revanche geschafft! " + who + " steht nicht mehr auf deiner Liste."); PvpMod.msg(win ? "Sieg gegen " + who + " eingetragen" : "Niederlage gegen " + who + " eingetragen"); }

    // ---- Duell-Server, auf denen man nicht wirklich stirbt: Meldung des Servers lesen ----
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ", ABC = "abcdefghijklmnopqrstuvwxyz";
    private static final Pattern WIN = Pattern.compile("\\b(victory|you won|you win|gewonnen|sieg)\\b"), LOSS = Pattern.compile("\\b(defeat|defeated|you lost|you lose|verloren|niederlage)\\b"), WINNER = Pattern.compile("^\\W*(?:match )?(?:winner|gewinner|sieger)\\s*:?\\s+(\\.?[a-z0-9_]{1,16})\\b");
    static String plain(String s) { StringBuilder b = new StringBuilder(); for (char c : s.replaceAll("§.", "").toLowerCase(Locale.ROOT).toCharArray()) { int i = SMALL.indexOf(c); b.append(i >= 0 ? ABC.charAt(i) : c); } return b.toString().strip(); }
    /** 1 gewonnen, -1 verloren, 0 sagt nichts aus. */
    static int verdict(String text, boolean title, String me, String foe) {
        String s = plain(text); Matcher m = WINNER.matcher(s); if (m.find()) return m.group(1).equals(me.toLowerCase(Locale.ROOT)) ? 1 : m.group(1).equals(foe.toLowerCase(Locale.ROOT)) ? -1 : 0;
        if (!title) return 0; boolean w = WIN.matcher(s).find(), l = LOSS.matcher(s).find(); return w == l ? 0 : w ? 1 : -1;
    }
    /** Nur kurz nach einem Kampf, und nur wenn das Ergebnis nicht schon feststeht. */
    static void said(String text, boolean title) { var p = Minecraft.getInstance().player; if (p == null || last.isEmpty() || !recent(15) || System.currentTimeMillis() - result < 10_000) return; int v = verdict(text, title, p.getGameProfile().name(), last); if (v != 0) finish(last, v > 0); }
    static void reset() { foes.clear(); result = any = boom = 0; last = ""; }
}
