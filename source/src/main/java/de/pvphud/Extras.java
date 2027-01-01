package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.sounds.SoundEvents;
import java.io.*;
import java.util.*;
import java.util.zip.*;
/** Inventar-Warnung, gemeinsamer Countdown und Skins von Freunden. */
final class Extras {
    // ---- Inventar fast voll ----
    private static boolean full; private static Object level;
    static int free(Minecraft mc) { int n = 0; for (var s : mc.player.getInventory().getNonEquipmentItems()) if (s.isEmpty()) n++; return n; }
    static void tick(Minecraft mc) {
        if (mc.player == null) { level = null; go = 0; return; } count(mc); int w = Config.get().invWarn, f = free(mc); if (mc.level != level) { level = mc.level; full = f <= w; return; } if (w == 0 || f > w + 1) { full = false; return; }
        if (f <= w && !full && !(mc.screen instanceof AbstractContainerScreen<?>) && mc.player.isAlive()) { full = true; Alerts.show(f == 0 ? "Inventar voll!" : f == 1 ? "Nur noch 1 Platz frei!" : "Nur noch " + f + " Plätze frei!", 0xFFB74D, 2500); Alerts.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 1, 1.2f); }
    }
    // ---- 3, 2, 1, los ----
    private static long go; private static int said = -1; static String lastWord = ""; private static long mySend; private static final Map<String, Long> goRate = new HashMap<>(), skinRate = new HashMap<>();
    /** null, wenn es geklappt hat. */
    static String start() { long now = System.currentTimeMillis(); if (now - mySend < 3000) return "Warte kurz."; mySend = now; int s = Config.get().goSec; for (var f : Talk.online()) { FriendEvent e = new FriendEvent(); e.k = "go"; e.x = s; Friends.event(f.code, e); } run(s, null); return null; }
    private static void run(int s, String who) { go = System.currentTimeMillis() + s * 1000L; said = -1; if (who != null) PvpMod.chat(who + " startet einen Countdown"); }
    private static void count(Minecraft mc) { if (go == 0) return; long l = go - System.currentTimeMillis(); int s = (int) Math.ceil(l / 1000.0); if (l <= 0) { go = 0; lastWord = "LOS!"; Alerts.show("LOS!", 0x7BE38B, 1500); Alerts.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1, 2); return; } if (s == said) return; said = s; lastWord = String.valueOf(s); Alerts.show(lastWord, s <= 3 ? 0xFFD54F : 0xF2F4F7, 1000); Alerts.sound(SoundEvents.NOTE_BLOCK_PLING.value(), .8f, 1); }
    // ---- Skins tauschen ----
    record Gift(String code, String name, int[] pix, boolean slim) {} static final Map<String, Gift> gifts = new LinkedHashMap<>(); private static final int PART = 8000; private static long skinSend; private static class Parts { long rev; String[] p; } private static final Map<String, Parts> parts = new HashMap<>();
    static String pack(int[] px) { byte[] b = new byte[16384]; for (int i = 0; i < 4096; i++) for (int k = 0; k < 4; k++) b[i * 4 + k] = (byte) (px[i] >>> k * 8); Deflater d = new Deflater(9); d.setInput(b); d.finish(); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] t = new byte[4096]; while (!d.finished()) o.write(t, 0, d.deflate(t)); d.end(); return Base64.getEncoder().encodeToString(o.toByteArray()); }
    /** null, wenn die Daten kaputt sind. Packt nie mehr als einen Skin aus. */
    static int[] unpack(String s) { Inflater f = new Inflater(); try { f.setInput(Base64.getDecoder().decode(s)); byte[] b = new byte[16385]; int n = 0; while (n < b.length && !f.finished()) { int r = f.inflate(b, n, b.length - n); if (r == 0) break; n += r; } if (n != 16384 || !f.finished()) return null; int[] p = new int[4096]; for (int i = 0; i < 4096; i++) for (int k = 0; k < 4; k++) p[i] |= (b[i * 4 + k] & 255) << k * 8; return p; } catch (DataFormatException | IllegalArgumentException e) { return null; } finally { f.end(); } }
    static String sendSkin(Friends.Friend to, int[] px, boolean slim) {
        if (Friends.state(to) == null) return to.name + " ist gerade offline."; long now = System.currentTimeMillis(); if (now - skinSend < 5000) return "Warte kurz, bevor du noch einen schickst."; skinSend = now; String s = pack(px); int n = (s.length() + PART - 1) / PART;
        for (int i = 0; i < n; i++) { FriendEvent e = new FriendEvent(); e.k = "skin"; e.rev = now; e.i = i; e.n = n; e.slim = slim; e.data = s.substring(i * PART, Math.min(s.length(), (i + 1) * PART)); Friends.event(to.code, e); } return null;
    }
    static void receive(Friends.Friend f, FriendEvent e) {
        long now = System.currentTimeMillis(); String n = f.name.isEmpty() ? "Freund" : f.name;
        if (e.k.equals("go")) { if (!Config.get().goTimer || Minecraft.getInstance().player == null || now - goRate.getOrDefault(f.code, 0L) < 2500) return; goRate.put(f.code, now); run(e.x, n); return; }
        Parts p = parts.get(f.code); if (p == null || p.rev != e.rev || p.p.length != e.n) { if (now - skinRate.getOrDefault(f.code, 0L) < 4000) return; skinRate.put(f.code, now); p = new Parts(); p.rev = e.rev; p.p = new String[e.n]; parts.put(f.code, p); } p.p[e.i] = e.data; for (String x : p.p) if (x == null) return; parts.remove(f.code);
        int[] px = unpack(String.join("", p.p)); if (px == null) return; gifts.remove(f.code); gifts.put(f.code, new Gift(f.code, n, px, e.slim)); Alerts.show(n + " schickt dir einen Skin! Drück " + PvpMod.name(PvpMod.MENU), 0x7BE38B, 5000); Alerts.sound(SoundEvents.PLAYER_LEVELUP, .6f, 1.4f);
    }
    static List<Gift> open() { gifts.values().removeIf(g -> Friends.data().list.stream().noneMatch(f -> f.code.equals(g.code))); return new ArrayList<>(gifts.values()); }
}
