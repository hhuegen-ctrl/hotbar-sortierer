package de.pvphud;
import net.fabricmc.loader.api.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.List;
/** Selbst-Update: neue Version von GitHub laden, Prüfsumme prüfen, nach dem Beenden austauschen. */
final class Update {
    static class Info { String version, file, sha256; }
    private static final String BASE = System.getProperty("pvphud.update", "https://raw.githubusercontent.com/hhuegen-ctrl/hotbar-sortierer/pvp-mod/");
    static volatile String status = "Noch nicht geprüft", ready; private static volatile String sha; private static volatile boolean busy;
    private static final Path DIR = Config.DIR.resolve("update"), NEW = DIR.resolve("neu.jar"), OLD = DIR.resolve("alt.jar"), OLDV = DIR.resolve("alt.txt");
    static String old() { try { return Files.isRegularFile(OLD) && Files.isRegularFile(OLDV) ? FriendEvent.text(Files.readString(OLDV), 20) : null; } catch (java.io.IOException e) { return null; } }
    /** Beim Beenden wieder die Version davor einsetzen und das Selbst-Update ausschalten. */
    static void back() { String o = old(); if (o == null || busy) return; try { Files.copy(OLD, NEW, StandardCopyOption.REPLACE_EXISTING); sha = Swap.sha(NEW); ready = "zurück auf " + o; told = true; Config.get().autoUpdate = false; Config.save(); status = "Beim nächsten Start: Version " + o; PvpMod.chat("Beende Minecraft und starte neu, dann hast du wieder Version " + o + ". Das Selbst-Update ist jetzt aus."); } catch (Exception e) { PvpMod.LOG.warn("Zurück geht nicht", e); } }
    static String version() { return FabricLoader.getInstance().getModContainer("pvphud").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?"); }
    /** Die Mod-Datei selbst; null, wenn die Mod nicht als einzelne .jar geladen ist. */
    static Path jar() { String t = System.getProperty("pvphud.target"); if (t != null) return Path.of(t); try { var o = FabricLoader.getInstance().getModContainer("pvphud").orElseThrow().getOrigin(); if (o.getKind() != net.fabricmc.loader.api.metadata.ModOrigin.Kind.PATH) return null; List<Path> p = o.getPaths(); return p.size() == 1 && Files.isRegularFile(p.get(0)) && p.get(0).toString().endsWith(".jar") ? p.get(0).toAbsolutePath() : null; } catch (RuntimeException e) { return null; } }
    static boolean newer(String a, String b) { try { return Version.parse(a).compareTo(Version.parse(b)) > 0; } catch (VersionParsingException e) { return false; } }
    static void check(boolean manual) {
        if (busy || ready != null || !manual && !Config.get().autoUpdate) return; busy = true; status = "Prüfe …";
        Thread t = new Thread(() -> { try { run(); } catch (Exception e) { status = "GitHub nicht erreichbar"; PvpMod.LOG.info("Update-Prüfung fehlgeschlagen: {}", e.toString()); } finally { busy = false; } }, "PvP-Mod Update"); t.setDaemon(true); t.start();
    }
    private static void run() throws Exception {
        try (HttpClient h = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()) {
            var r = h.send(HttpRequest.newBuilder(URI.create(BASE + "version.json")).timeout(Duration.ofSeconds(15)).build(), HttpResponse.BodyHandlers.ofString()); if (r.statusCode() != 200) throw new java.io.IOException("Status " + r.statusCode());
            Info i = Config.GSON.fromJson(r.body(), Info.class); if (i == null || i.version == null || i.file == null || i.sha256 == null || !i.file.matches("[A-Za-z0-9._-]{1,80}\\.jar") || !i.sha256.matches("[0-9a-f]{64}")) throw new java.io.IOException("version.json ungültig");
            if (!newer(i.version, version())) { status = "Neueste Version (" + version() + ")"; return; }
            if (jar() == null) { status = "Version " + i.version + " verfügbar"; return; }
            Files.createDirectories(DIR); status = "Lade " + i.version + " …";
            var d = h.send(HttpRequest.newBuilder(URI.create(BASE + i.file)).timeout(Duration.ofSeconds(60)).build(), HttpResponse.BodyHandlers.ofByteArray()); if (d.statusCode() != 200 || d.body().length > 10_000_000) throw new java.io.IOException("Download " + d.statusCode());
            Files.write(NEW, d.body()); if (!i.sha256.equals(Swap.sha(NEW))) { Files.deleteIfExists(NEW); throw new java.io.IOException("Prüfsumme falsch"); }
            sha = i.sha256; ready = i.version; status = i.version + " bereit: Minecraft neu starten";
        }
    }
    private static boolean told;
    static void tick() { if (ready != null && !told) { told = true; PvpMod.chat("Version " + ready + " ist geladen. Sie wird aktiv, sobald du Minecraft beendest und neu startest."); } }
    static void stopping() {
        Path j = jar(); if (ready == null || sha == null || j == null) return;
        try { if (!ready.startsWith("zurück")) { Files.createDirectories(DIR); Files.copy(j, OLD, StandardCopyOption.REPLACE_EXISTING); Files.writeString(OLDV, version()); } } catch (java.io.IOException e) { PvpMod.LOG.warn("Alte Version nicht gesichert", e); }
        try {
            Path bin = Path.of(System.getProperty("java.home"), "bin"), java = bin.resolve("javaw.exe"); if (!Files.exists(java)) java = bin.resolve("java.exe"); if (!Files.exists(java)) java = bin.resolve("java");
            new ProcessBuilder(java.toString(), "-Xmx64m", "-cp", NEW.toAbsolutePath().toString(), "de.pvphud.Swap", String.valueOf(ProcessHandle.current().pid()), NEW.toAbsolutePath().toString(), j.toString(), sha).directory(DIR.toFile()).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        } catch (Exception e) { PvpMod.LOG.warn("Update konnte nicht vorbereitet werden", e); }
    }
}
