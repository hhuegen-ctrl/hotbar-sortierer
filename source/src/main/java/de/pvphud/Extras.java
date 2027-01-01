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
        if (mc.player == null) { level = null; go = 0; return; } count(mc); int w = Config.get().invWarn, f = free(mc); if (mc.level != level) { level = mc.level; full = f <= w; return; } if (w == 0 || Arena.here() || f > w + 1) { full = false; return; }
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
    static Gift lastGift; private static final Map<String, Long> starRate = new HashMap<>();
    /** Sterne für den eigenen Skin oder ein geschenkter Umhang. */
    static void small(Friends.Friend f, FriendEvent e) { long now = System.currentTimeMillis(); String n = f.name.isEmpty() ? "Freund" : f.name; if (now - starRate.getOrDefault(f.code, 0L) < 2000) return; starRate.put(f.code, now); if (e.k.equals("star")) { String s = n + " gibt deinem Skin " + "★".repeat(e.x) + "☆".repeat(5 - e.x); SkinMore.stars = s; Alerts.show(s, 0xFFD54F, 4000); PvpMod.chat(s); return; } int[] p = Cape.unpack(e.data); if (p == null) return; CapeMore.gift = new CapeMore.Gift(n, p); Alerts.show(n + " schenkt dir einen Umhang!", 0x7BE38B, 4000); }
    // ---- Kits verschicken ----
    record KitGift(String code, String name, String kit, Map<Integer, com.google.gson.JsonElement> slots) {} static final Map<String, KitGift> kits = new LinkedHashMap<>(); private static class KitData { String name; Map<Integer, com.google.gson.JsonElement> slots; } private static long kitSend;
    static String zip(String s) { Deflater d = new Deflater(9); d.setInput(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)); d.finish(); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] t = new byte[4096]; while (!d.finished()) o.write(t, 0, d.deflate(t)); d.end(); return Base64.getEncoder().encodeToString(o.toByteArray()); }
    /** Höchstens 300 KB, sonst null. */
    static String unzip(String s) { Inflater f = new Inflater(); try { f.setInput(Base64.getDecoder().decode(s)); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192]; while (!f.finished()) { int r = f.inflate(b); if (r == 0) return null; o.write(b, 0, r); if (o.size() > 300_000) return null; } return o.toString(java.nio.charset.StandardCharsets.UTF_8); } catch (DataFormatException | IllegalArgumentException e) { return null; } finally { f.end(); } }
    /** null, wenn es geklappt hat. */
    static String sendKit(Friends.Friend to, String name, Map<Integer, com.google.gson.JsonElement> slots) { if (Friends.state(to) == null) return to.name + " ist gerade offline."; long now = System.currentTimeMillis(); if (now - kitSend < 5000) return "Warte kurz."; KitData k = new KitData(); k.name = name; k.slots = slots; String s = zip(new com.google.gson.Gson().toJson(k)); int n = (s.length() + PART - 1) / PART; if (n > 6) return "Dieses Kit ist zu groß zum Verschicken."; kitSend = now; for (int i = 0; i < n; i++) { FriendEvent e = new FriendEvent(); e.k = "kit"; e.rev = now; e.i = i; e.n = n; e.data = s.substring(i * PART, Math.min(s.length(), (i + 1) * PART)); Friends.event(to.code, e); } return null; }
    private static void kit(Friends.Friend f, String n, String all) { String j = unzip(all); if (j == null) return; try { KitData k = new com.google.gson.Gson().fromJson(j, KitData.class); if (k == null || k.slots == null || k.slots.size() > 80) return; k.slots.entrySet().removeIf(x -> x.getKey() == null || x.getKey() < 0 || x.getKey() >= 130 || x.getValue() == null); kits.put(f.code, new KitGift(f.code, n, FriendEvent.text(k.name, 14), new TreeMap<>(k.slots))); } catch (com.google.gson.JsonParseException e) { return; } Alerts.show(n + " schickt dir ein Kit! Drück " + PvpMod.name(PvpMod.MENU), 0x7BE38B, 5000); Alerts.sound(SoundEvents.PLAYER_LEVELUP, .6f, 1.4f); }
    static void receive(Friends.Friend f, FriendEvent e) {
        long now = System.currentTimeMillis(); String n = f.name.isEmpty() ? "Freund" : f.name;
        if (e.k.equals("go")) { if (!Config.get().goTimer || Minecraft.getInstance().player == null || now - goRate.getOrDefault(f.code, 0L) < 2500) return; goRate.put(f.code, now); run(e.x, n); return; }
        boolean kit = e.k.equals("kit"); String pk = f.code + (kit ? "k" : ""); Parts p = parts.get(pk); if (p == null || p.rev != e.rev || p.p.length != e.n) { if (now - skinRate.getOrDefault(pk, 0L) < 4000) return; skinRate.put(pk, now); p = new Parts(); p.rev = e.rev; p.p = new String[e.n]; parts.put(pk, p); } p.p[e.i] = e.data; for (String x : p.p) if (x == null) return; parts.remove(pk); if (kit) { kit(f, n, String.join("", p.p)); return; }
        int[] px = unpack(String.join("", p.p)); if (px == null) return; gifts.remove(f.code); lastGift = new Gift(f.code, n, px, e.slim); gifts.put(f.code, lastGift); Alerts.show(n + " schickt dir einen Skin! Drück " + PvpMod.name(PvpMod.MENU), 0x7BE38B, 5000); Alerts.sound(SoundEvents.PLAYER_LEVELUP, .6f, 1.4f);
    }
    static List<Gift> open() { gifts.values().removeIf(g -> Friends.data().list.stream().noneMatch(f -> f.code.equals(g.code))); return new ArrayList<>(gifts.values()); }
}
