package de.pvphud;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Verbindung zu Spotify und Amazon Music auf dem PC. Kein Login: ein kleiner Hilfsprozess bedient nur Lautstärke und Medientasten. */
final class Media {
    record State(String app, boolean plays, int volume, String title) {}
    private static final String[] CLASSES = {"MediaHelper", "MediaHelper$Com", "MediaHelper$Session", "MediaHelper$User32"};
    static volatile State state; private static volatile String error; private static Process proc; private static BufferedWriter out; private static boolean leise; private static long last; private static int tries; static List<String> test;
    static boolean windows() { return test != null || net.minecraft.util.Util.getPlatform() == net.minecraft.util.Util.OS.WINDOWS; }
    static boolean on() { return Config.get().media && windows(); }
    /** Läuft dort gerade Musik? Dann schweigt die Musik der Mod. */
    static boolean playing() { State s = state; return on() && s != null && s.plays; }
    static String info() { State s = state; return !windows() ? "Geht nur unter Windows" : !Config.get().media ? "Kein Login nötig" : error != null ? error : s == null ? "Starte zuerst Spotify oder Amazon Music" : s.title.isBlank() ? s.app + (s.plays ? " spielt" : " ist pausiert") : s.title; }
    static void tick() {
        if (!on()) { if (proc != null) stop(); return; }
        if (test == null && (proc == null || !proc.isAlive())) { long now = System.currentTimeMillis(); if (tries >= 4 || now - last < 5000) { if (proc != null && tries >= 4) error = "Verbindung klappt nicht"; return; } last = now; tries++; start(); return; }
        boolean d = Music.ducked(); if (d != leise) { leise = d; send(d ? "leise " + Music.DUCK : "normal"); }
    }
    private static Path jar(Class<?> c) throws Exception { return Path.of(c.getProtectionDomain().getCodeSource().getLocation().toURI()); }
    private static void start() {
        try {
            Path dir = Config.DIR.resolve("helfer"), pack = dir.resolve("de/pvphud"); Files.createDirectories(pack);
            for (String n : CLASSES) try (InputStream i = Media.class.getResourceAsStream("/de/pvphud/" + n + ".class")) { if (i == null) throw new IOException(n + " fehlt"); Files.copy(i, pack.resolve(n + ".class"), StandardCopyOption.REPLACE_EXISTING); }
            Path bin = Path.of(System.getProperty("java.home"), "bin"), java = bin.resolve("javaw.exe"); if (!Files.exists(java)) java = bin.resolve("java.exe");
            String cp = dir.toAbsolutePath() + File.pathSeparator + jar(com.sun.jna.Native.class) + File.pathSeparator + jar(com.sun.jna.platform.win32.Ole32.class);
            Process p = new ProcessBuilder(java.toString(), "-Xmx48m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-cp", cp, "de.pvphud.MediaHelper", dir.resolve("lautstaerke.txt").toAbsolutePath().toString()).directory(dir.toFile()).redirectError(ProcessBuilder.Redirect.to(dir.resolve("fehler.txt").toFile())).start();
            proc = p; out = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8)); leise = false; error = null;
            Thread t = new Thread(() -> { try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) { for (String s; (s = r.readLine()) != null; ) { read(s); tries = 1; } } catch (IOException ignored) {} state = null; }, "PvP-Mod Musik"); t.setDaemon(true); t.start();
        } catch (Exception | LinkageError e) { error = "Verbindung klappt nicht"; PvpMod.LOG.warn("Musik-Verbindung nicht gestartet", e); }
    }
    static void read(String s) { String[] a = s.split("\t", -1); if (a.length < 6 || !a[0].equals("an")) { state = null; return; } try { state = new State(a[1], a[2].equals("1"), Math.max(0, Math.min(100, Integer.parseInt(a[3]))), FriendEvent.text(a[5], 80)); } catch (NumberFormatException e) { state = null; } }
    static void send(String s) { if (test != null) { test.add(s); return; } try { if (out != null) { out.write(s); out.newLine(); out.flush(); } } catch (IOException e) { out = null; } }
    static void volume() { State s = state; if (s == null) return; int v = s.volume >= 100 ? 10 : s.volume / 10 * 10 + 10; state = new State(s.app, s.plays, v, s.title); send("laut " + v); }
    static void retry() { tries = 0; last = 0; error = null; }
    /** Stellt vorher die alte Lautstärke wieder her. */
    static void stop() { send("ende"); Process p = proc; proc = null; out = null; state = null; leise = false; tries = 0; if (p != null) p.onExit().orTimeout(6, TimeUnit.SECONDS).exceptionally(e -> { p.destroy(); return p; }); }
}
