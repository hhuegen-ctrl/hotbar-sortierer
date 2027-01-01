package de.pvphud;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
/** Nimmt das Spielbild auf und merkt sich dabei alle Töne und die besten Stellen. */
public final class Rec {
    enum Kind { KILL("Kill", 5), TOTEM("Totem gerettet", 4), GEGNER("Totem vom Gegner", 3), KNAPP("Knapp überlebt", 3), SIEG("Gewonnen", 6), KANONE("Orbital-Kanone", 5), MERKEN("Selbst gemerkt", 12); final String title; final int score; Kind(String t, int s) { title = t; score = s; } }
    static class Mark { double t; String kind; Mark() {} Mark(double t, Kind k) { this.t = t; kind = k.name(); } Kind kind() { try { return Kind.valueOf(kind); } catch (RuntimeException e) { return Kind.MERKEN; } } }
    /** Ein Ton: Zeitpunkt, Datei, Lautstärke, Richtung (-1 links, 1 rechts) und Tonhöhe. */
    static class Snd { double t; String f; float v, p, h; }
    static class Info { int v = 1, fps, w, h; double sec; String name = ""; List<Mark> marks = new ArrayList<>(); List<Snd> sounds = new ArrayList<>(); }
    static Path dir() { return Perf.game().resolve("PvP-Mod Aufnahmen"); } static Path raw() { return dir().resolve("Rohaufnahmen"); }
    static volatile boolean on; private static long start, lastFrame; private static int fps, W, H, inFlight; private static Info info; static Path file; private static Process proc; private static OutputStream out; private static BlockingQueue<Shot> queue; private static ArrayBlockingQueue<byte[]> pool; private static ArrayDeque<GpuBuffer> buffers = new ArrayDeque<>(); private static Thread writer; private static volatile String broken; static int captured, doubled; private static boolean wantHud;
    private record Shot(byte[] data, int times) {} private static final byte[] END = new byte[0];
    static double time() { return !on ? 0 : ((pausedAt != 0 ? pausedAt : System.nanoTime()) - start) / 1e9; } static String clock() { int s = (int) time(); return s / 60 + ":" + String.format("%02d", s % 60); }
    private static final SoundEventListener EARS = Rec::heard; private static boolean starting;
    /** Startet die Aufnahme. Fehlt FFmpeg noch, wird es zuerst geladen. */
    static void toggle() { if (on) stop(true); else begin(); }
    static void begin() {
        var mc = Minecraft.getInstance(); if (mc.level == null || on || starting) { if (mc.level == null) PvpMod.LOG.info("Aufnahme nur in einer Welt"); return; } if (Cut.busy()) { PvpMod.msg("Warte kurz, dein Video wird gerade geschnitten"); return; } if (Ff.path() == null) { Ff.install(Rec::begin); PvpMod.chat(Ff.percent >= 0 ? "FFmpeg wird geladen (92 MB). Die Aufnahme startet danach von selbst." : "FFmpeg fehlt: " + Ff.status()); return; }
        if (mc.gameDirectory.getUsableSpace() < 6L << 30) { PvpMod.chat("Zu wenig Platz auf der Festplatte. Mach mindestens 6 GB frei."); return; } starting = true; Thread t = new Thread(() -> { String e = Ff.encoder(); mc.execute(() -> { starting = false; if (mc.level != null && !on) open(mc, e); }); }, "PvP-Mod Aufnahme-Start"); t.setDaemon(true); t.start();
    }
    private static void open(Minecraft mc, String enc) {
        Config c = Config.get(); var w = mc.getMainRenderTarget(); W = w.width; H = w.height; fps = c.recFps; if (W < 64 || H < 64) return; int oh = Math.min(H, new int[]{720, 1080, 2160}[c.recSize]) / 2 * 2; info = new Info(); info.fps = fps; info.name = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss").format(LocalDateTime.now());
        try { Files.createDirectories(raw()); file = raw().resolve("Aufnahme " + info.name + ".mkv"); int mbit = Math.round((oh >= 2000 ? 60 : oh >= 1000 ? 24 : 12) * (fps > 30 ? 1 : .65f)); List<String> a = new ArrayList<>(List.of(Ff.path(), "-hide_banner", "-loglevel", "warning", "-y", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", W + "x" + H, "-r", "" + fps, "-i", "-", "-an", "-vf", "vflip,scale=-2:" + oh + ",format=yuv420p")); a.addAll(Ff.quality(true, mbit)); a.addAll(List.of("-g", "" + fps, file.toString())); proc = new ProcessBuilder(a).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(raw().resolve("ffmpeg.log").toFile()).start(); } catch (IOException e) { PvpMod.LOG.warn("Aufnahme startet nicht", e); PvpMod.chat("Die Aufnahme ließ sich nicht starten."); return; }
        info.h = oh; info.w = Math.round(W * (oh / (float) H) / 2) * 2; out = new BufferedOutputStream(proc.getOutputStream(), 1 << 20); int n = W * H > 3_000_000 ? 4 : 7; queue = new LinkedBlockingQueue<>(); pool = new ArrayBlockingQueue<>(n); for (int i = 0; i < n; i++) pool.add(new byte[W * H * 4]); inFlight = captured = doubled = 0; lastFrame = -1; broken = null; lastHp = 99; lastKills = 0; writer = new Thread(Rec::write, "PvP-Mod Aufnahme"); writer.setDaemon(true); writer.start(); mc.getSoundManager().addListener(EARS); start = System.nanoTime(); pausedAt = 0; signal(1.2f); on = true; PvpMod.LOG.info("Aufnahme {}x{} mit {} FPS über {}", W, H, fps, enc);
    }
    private static void write() { var q = queue; var p = pool; try { while (true) { Shot s = q.take(); if (s.data == END) break; for (int i = 0; i < s.times; i++) out.write(s.data); p.offer(s.data); } out.close(); } catch (IOException e) { broken = "Die Aufnahme wurde unterbrochen."; PvpMod.LOG.warn("Aufnahme unterbrochen", e); } catch (InterruptedException ignored) {} }
    /** Nach der Welt (ohne Anzeige) oder ganz am Ende vom Bild (mit Anzeige). */
    public static void frame(boolean end) {
        if (!on) return; if (!end) pause(); if (pausedAt != 0) return; if (end == Config.get().recHud) grab(); if (end) { var mc = Minecraft.getInstance(); RenderTarget t = mc.getMainRenderTarget(); int z = Math.max(10, H / 60); // Roter Punkt nur auf dem Bildschirm, nicht im Video
            if (on && t.width == W && t.height == H && System.currentTimeMillis() % 1400 < 900) RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(t.getColorTexture(), 0xFFFF2D2D, t.getDepthTexture(), 1, W - z * 2, H - z * 2, z, z); }
    }
    /** In den Menüs der Mod stehen echte Koordinaten: dort macht die Aufnahme Pause. */
    private static long pausedAt; static boolean paused() { return pausedAt != 0; }
    private static void pause() { var sc = Minecraft.getInstance().screen; boolean p = Config.get().recMask && sc != null && sc.getClass().getName().startsWith("de.pvphud."); if (p && pausedAt == 0) pausedAt = System.nanoTime(); else if (!p && pausedAt != 0) { start += System.nanoTime() - pausedAt; pausedAt = 0; } }
    private static void grab() {
        var mc = Minecraft.getInstance(); RenderTarget t = mc.getMainRenderTarget(); if (t.width != W || t.height != H) { PvpMod.chat("Fenstergröße geändert: Die Aufnahme wurde gespeichert."); stop(false); return; } if (broken != null) { PvpMod.chat(broken); stop(false); return; }
        long n = (long) ((System.nanoTime() - start) / 1e9 * fps); if (n <= lastFrame || inFlight >= 4) return; byte[] data = pool.poll(); if (data == null) return; int times = (int) Math.min(fps * 20L, n - lastFrame); lastFrame = n; captured++; doubled += times - 1; inFlight++;
        var dev = RenderSystem.getDevice(); GpuBuffer b = buffers.poll(); if (b == null || b.size() != (long) W * H * 4) { if (b != null) b.close(); b = dev.createBuffer(() -> "PvP-Mod Aufnahme", 9, (long) W * H * 4); } GpuBuffer buf = b; var q = queue; var enc = dev.createCommandEncoder(); enc.copyTextureToBuffer(t.getColorTexture(), buf, 0, () -> { try (var v = enc.mapBuffer(buf, true, false)) { v.data().get(0, data); } inFlight--; if (buffers.size() < 5) buffers.add(buf); else buf.close(); q.add(new Shot(data, times)); }, 0);
    }
    /** Beendet die Aufnahme; danach kann man gleich schneiden. */
    static void stop(boolean ask) {
        if (!on) return; var mc = Minecraft.getInstance(); double sec = time(); on = false; mc.getSoundManager().removeListener(EARS); info.sec = sec; Info i = info; Path f = file; Process p = proc; var q = queue; Thread w = writer;
        Runnable done = () -> { Thread t = new Thread(() -> { q.add(new Shot(END, 0)); boolean ok = false; try { w.join(60_000); ok = p.waitFor(60, TimeUnit.SECONDS) && p.exitValue() == 0; if (!ok) p.destroy(); Config.write(meta(f), i); ok &= Files.isRegularFile(f) && Files.size(f) > 1000; } catch (InterruptedException | IOException e) { PvpMod.LOG.warn("Aufnahme-Ende", e); } boolean good = ok; mc.execute(() -> { saved = true; if (!good) { PvpMod.chat("Bei der Aufnahme ging etwas schief. Erstell bitte einen Fehler-Bericht."); return; } PvpMod.chat("Aufnahme gespeichert: " + len(i.sec) + ", " + i.marks.size() + (i.marks.size() == 1 ? " besondere Stelle" : " besondere Stellen")); if (ask && mc.player != null && !Fight.attacked() && (mc.screen == null || mc.screen instanceof MenuScreen)) mc.setScreen(new CutScreen(mc.screen, f, i)); }); }, "PvP-Mod Aufnahme-Ende"); t.start(); }; saved = false;
        // Die letzten Bilder kommen noch von der Grafikkarte
        late = done; lateAt = System.currentTimeMillis() + 400; if (mc.level == null) flush();
    }
    static boolean saved = true; private static Runnable late; private static long lateAt; private static void flush() { if (late != null) { Runnable r = late; late = null; r.run(); } }
    /** Beim Beenden vom Spiel: noch sauber abschließen. */
    static void quit() { if (on) stop(false); flush(); for (int i = 0; i < 100 && writer != null && (writer.isAlive() || proc != null && proc.isAlive()); i++) try { Thread.sleep(100); } catch (InterruptedException e) { return; } }
    static Path meta(Path f) { return f.resolveSibling(f.getFileName().toString().replaceFirst("\\.mkv$", "") + ".json"); }
    static String len(double s) { int n = (int) Math.round(s); return n < 60 ? n + " Sekunden" : n / 60 + ":" + String.format("%02d", n % 60) + " Minuten"; }
    // ---- Besondere Stellen ----
    private static float lastHp; private static int lastKills;
    static void mark(Kind k) { if (!on) return; double t = time(); for (int i = info.marks.size() - 1; i >= 0 && info.marks.get(i).t > t - .3; i--) if (info.marks.get(i).kind() == k) return; if (info.marks.size() < 2000) info.marks.add(new Mark(t, k)); if (k == Kind.MERKEN) signal(1.6f); }
    /** Nur ein Ton, damit kein Text im Video steht. */
    private static boolean quiet; private static void signal(float pitch) { quiet = true; Alerts.sound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), .7f, pitch); quiet = false; }
    static void tick(Minecraft mc) {
        if (late != null && System.currentTimeMillis() > lateAt) flush(); while (PvpMod.REC.consumeClick()) if (mc.screen == null) toggle(); while (PvpMod.RECMARK.consumeClick()) if (mc.screen == null) { if (on) mark(Kind.MERKEN); else PvpMod.msg("Es läuft keine Aufnahme"); } if (!on) return; if (mc.level == null || mc.player == null) { stop(false); return; } if (time() > 3600) { PvpMod.chat("Eine Stunde ist voll. Die Aufnahme wurde gespeichert."); stop(false); return; }
        if ((int) (time() * 20) % 200 == 0 && mc.gameDirectory.getUsableSpace() < 2L << 30) { PvpMod.chat("Die Festplatte ist fast voll. Die Aufnahme wurde gespeichert."); stop(false); return; }
        float h = mc.player.getHealth(); if (h > 0 && h <= 4 && lastHp > 4) mark(Kind.KNAPP); lastHp = h; var v = Arena.view; int k = v == null ? 0 : v.kills(); if (k > lastKills) mark(Kind.KILL); lastKills = k;
    }
    // ---- Töne ----
    private static void heard(SoundInstance s, WeighedSoundEvents e, float range) {
        if (!on || quiet || pausedAt != 0 || s.getSource() == SoundSource.MUSIC || s.getSource() == SoundSource.RECORDS || s.isLooping() || info.sounds.size() > 200_000) return; Sound q = s.getSound(); if (q == null || q == SoundManager.EMPTY_SOUND || q == SoundManager.INTENTIONALLY_EMPTY_SOUND || s.getIdentifier().getPath().startsWith("musik")) return; var mc = Minecraft.getInstance(); float v, pan = 0; try { v = Mth.clamp(s.getVolume(), 0, 1) * (s.getSource() == SoundSource.MASTER ? 1 : mc.options.getSoundSourceVolume(s.getSource())); if (!s.isRelative() && s.getAttenuation() != SoundInstance.Attenuation.NONE) { var cam = mc.gameRenderer.getMainCamera(); Vec3 d = new Vec3(s.getX(), s.getY(), s.getZ()).subtract(cam.position()); double l = d.length(), far = Math.max(1, s.getVolume()) * q.getAttenuationDistance(); v *= (float) Math.max(0, 1 - l / far); if (l > .5) { double a = Math.toRadians(cam.yRot()); pan = (float) Mth.clamp((-Math.cos(a) * d.x - Math.sin(a) * d.z) / l, -1, 1); } } } catch (RuntimeException x) { return; }
        if (v < .005f) return; Snd o = new Snd(); o.t = Math.round((time() + s.getDelay() / 20.0) * 1000) / 1000.0; o.f = q.getPath().toString(); o.v = Math.round(v * 1000) / 1000f; o.p = Math.round(pan * 100) / 100f; o.h = Math.round(Mth.clamp(s.getPitch(), .5f, 2) * 1000) / 1000f; info.sounds.add(o);
    }
    public static boolean hideChat() { return on && Config.get().recChat; }
    // ---- Verdrehte Zahlen ----
    public static boolean masking() { return on && Config.get().recMask; }
    /** Ersetzt jede Ziffer, jede Sekunde anders und nie durch die echte. */
    public static String mask(String s) { return masking() ? spin(s, System.currentTimeMillis() / 1000) : s; }
    static String spin(String s, long sec) { StringBuilder b = new StringBuilder(s.length()); long h = sec * 0x9E3779B97F4A7C15L + SALT; for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c < '0' || c > '9') { b.append(c); continue; } h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32; int n = (c - '0' + 1 + (int) Math.floorMod(h + i * 31L, 9L)) % 10; if (n == 0 && (i == 0 || !Character.isDigit(s.charAt(i - 1))) && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1))) n = c == '1' ? 7 : 1; b.append((char) ('0' + n)); } return b.toString(); } private static final long SALT = new java.security.SecureRandom().nextLong();
    /** F3: Zeilen mit Orten. */
    public static List<String> debug(List<String> l) { if (!masking()) return l; List<String> r = new ArrayList<>(l); r.replaceAll(s -> s != null && s.matches("(?s).*(XYZ|Block:|Chunk|Facing|Section|Targeted|Region|CH |SH |\\d+ -?\\d+ -?\\d+|-?\\d+, -?\\d+, -?\\d+).*") ? mask(s) : s); return r; }
}
