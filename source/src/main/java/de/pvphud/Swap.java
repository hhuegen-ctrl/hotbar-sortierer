package de.pvphud;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;
/** Läuft als eigener kleiner Prozess, nachdem Minecraft zu ist: ersetzt die alte Mod-Datei. Ohne Minecraft-Klassen! */
public final class Swap {
    public static void main(String[] a) throws Exception {
        long pid = Long.parseLong(a[0]); Path neu = Path.of(a[1]), ziel = Path.of(a[2]), log = neu.resolveSibling("ergebnis.txt"); String sha = a[3];
        try {
            var p = ProcessHandle.of(pid); if (p.isPresent()) p.get().onExit().get(180, TimeUnit.SECONDS);
            if (!sha.equals(sha(neu)) || !Files.isRegularFile(ziel)) { Files.writeString(log, "Abgebrochen: Datei passt nicht"); return; }
            Path tmp = ziel.resolveSibling(ziel.getFileName() + ".neu"); Files.copy(neu, tmp, StandardCopyOption.REPLACE_EXISTING);
            // Virenscanner oder ein schneller Neustart können die Datei kurz sperren.
            for (int i = 0; ; i++) try { Files.move(tmp, ziel, StandardCopyOption.REPLACE_EXISTING); Files.writeString(log, "OK"); return; } catch (java.io.IOException e) { if (i >= 60) { Files.deleteIfExists(tmp); Files.writeString(log, "Datei gesperrt, nächster Versuch beim nächsten Beenden"); return; } Thread.sleep(500); }
        } catch (Exception e) { Files.writeString(log, "Fehler: " + e); }
    }
    static String sha(Path p) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p))); }
}
