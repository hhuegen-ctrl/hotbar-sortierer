package rucksack.launcher;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/**
 * Laedt den austauschbaren Kern (die eigentliche Mod) und holt beim Start im Hintergrund neuere Versionen.
 * Eine neue Version wird als neue Datei gespeichert und gilt beim naechsten Spielstart.
 * Dadurch wird nie eine Datei ersetzt, die gerade im Spiel benutzt wird (Windows sperrt solche Dateien).
 */
public final class Updater {
    private static final String LOG = "[Rucksack Plus] ";
    private static final Pattern CORE_FILE = Pattern.compile("core-(\\d+(?:\\.\\d+)*)\\.jar");
    private static final int MAX_BYTES = 5_000_000;

    private final Path dir;
    private final String baseUrl;
    private final ClassLoader parent;
    private final String entryClass;
    private final Supplier<InputStream> embedded;
    private final String embeddedVersion;
    private volatile String runningVersion;
    private volatile ClassLoader coreLoader;

    public Updater(Path dir, String baseUrl, ClassLoader parent, String entryClass,
                   Supplier<InputStream> embedded, String embeddedVersion) {
        this.dir = dir;
        this.baseUrl = baseUrl;
        this.parent = parent;
        this.entryClass = entryClass;
        this.embedded = embedded;
        this.embeddedVersion = embeddedVersion;
    }

    /** Laedt den neuesten vorhandenen Kern und startet ihn, danach beginnt die Update-Suche im Hintergrund. */
    public void loadAndRun() {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            log("Ordner konnte nicht angelegt werden: " + e);
        }

        // Neueste schon heruntergeladene Version suchen (muss neuer sein als die eingebaute)
        Path cached = null;
        String cachedVersion = embeddedVersion;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "core-*.jar")) {
            for (Path p : ds) {
                String v = versionOf(p);
                if (v != null && isMarkedBad(v)) {
                    deleteQuietly(p);
                    continue;
                }
                if (v != null && compare(v, cachedVersion) > 0) {
                    cached = p;
                    cachedVersion = v;
                }
            }
        } catch (IOException ignored) {
            // kein Problem, dann gilt die eingebaute Version
        }

        boolean started = false;
        if (cached != null && verify(cached)) {
            started = run(cached, cachedVersion);
            if (started) {
                runningVersion = cachedVersion;
            }
        } else if (cached != null) {
            log("Heruntergeladene Version ist kaputt und wird entfernt: " + cached.getFileName());
            deleteQuietly(cached);
        }

        if (!started) {
            Path own = dir.resolve("core-" + embeddedVersion + ".jar");
            if (!Files.exists(own)) {
                try (InputStream in = embedded.get()) {
                    Path tmp = dir.resolve("embedded.tmp");
                    Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                    Files.move(tmp, own, StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) {
                    log("Eingebaute Version konnte nicht entpackt werden: " + e);
                    return;
                }
            }
            if (verify(own) && run(own, embeddedVersion)) {
                runningVersion = embeddedVersion;
            }
        }

        removeOlderThanRunning();
        checkForUpdateAsync();
    }

    /** Startet den Client-Teil des Kerns (Tasten usw.), falls der Kern geladen ist. */
    public void callClient() {
        ClassLoader cl = coreLoader;
        if (cl == null) {
            return;
        }
        try {
            cl.loadClass("rucksack.CoreClient").getMethod("init").invoke(null);
        } catch (Throwable t) {
            log("Client-Teil des Kerns konnte nicht starten: " + root(t));
        }
    }

    private static Throwable root(Throwable t) {
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        return t;
    }

    public String runningVersion() {
        return runningVersion;
    }

    // ---------- Laden ----------

    private boolean verify(Path jar) {
        try (ZipFile z = new ZipFile(jar.toFile())) {
            return z.getEntry(entryClass.replace('.', '/') + ".class") != null;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean run(Path jar, String version) {
        java.lang.reflect.Method init;
        try {
            URLClassLoader cl = new URLClassLoader(new URL[] { jar.toUri().toURL() }, parent);
            init = cl.loadClass(entryClass).getMethod("init");
            coreLoader = cl;
        } catch (Throwable t) {
            log("Kern konnte nicht geladen werden (" + jar.getFileName() + "): " + t);
            return false; // dann darf die eingebaute Version einspringen
        }
        try {
            init.invoke(null);
        } catch (Throwable t) {
            // Der Kern hat evtl. schon Tasten angelegt. Ein zweiter Start waere schlimmer, darum kein Rueckfall.
            log("Kern ist beim Start abgestuerzt (" + jar.getFileName() + "): " + root(t));
            root(t).printStackTrace(System.out);
            if (!version.equals(embeddedVersion)) {
                markBad(version); // beim naechsten Start gilt wieder die eingebaute Version
            }
        }
        return true;
    }

    private void removeOlderThanRunning() {
        String running = runningVersion;
        if (running == null) {
            return;
        }
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "core-*.jar")) {
            for (Path p : ds) {
                String v = versionOf(p);
                if (v != null && compare(v, running) < 0) {
                    deleteQuietly(p);
                }
            }
        } catch (IOException ignored) {
            // Aufraeumen ist nicht wichtig
        }
    }

    // ---------- Update-Suche ----------

    private void checkForUpdateAsync() {
        Thread t = new Thread(this::checkForUpdate, "rucksack-update");
        t.setDaemon(true);
        t.start();
    }

    /** Sichtbar fuer Tests: fragt update.json ab und laedt eine neuere Version herunter. */
    void checkForUpdate() {
        try {
            String running = runningVersion;
            if (running == null) {
                return;
            }
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();

            String manifest = new String(get(client, baseUrl + "update.json"), StandardCharsets.UTF_8);
            String version = field(manifest, "version");
            String file = field(manifest, "file");
            String sha = field(manifest, "sha256");
            if (version == null || file == null || sha == null) {
                return;
            }
            Matcher m = CORE_FILE.matcher(file);
            if (!m.matches() || !m.group(1).equals(version)) {
                return; // nur Dateien nach dem erwarteten Muster
            }
            if (compare(version, running) <= 0) {
                return; // nichts Neues
            }
            Path target = dir.resolve(file);
            if (Files.exists(target) || isMarkedBad(version)) {
                return;
            }

            byte[] data = get(client, baseUrl + file);
            String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
            if (!actual.equalsIgnoreCase(sha.trim())) {
                log("Update verworfen: Pruefsumme stimmt nicht.");
                return;
            }
            Path tmp = dir.resolve("download.tmp");
            Files.write(tmp, data);
            if (!verify(tmp)) {
                Files.deleteIfExists(tmp);
                log("Update verworfen: Datei ist keine gueltige Mod.");
                return;
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            log("Neue Version " + version + " geladen. Sie gilt nach dem naechsten Spielstart.");
        } catch (Throwable t) {
            // Kein Internet oder Server nicht erreichbar: still ignorieren, die Mod laeuft trotzdem.
        }
    }

    private static byte[] get(HttpClient client, String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).GET().build();
        HttpResponse<byte[]> res = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() != 200 || res.body().length > MAX_BYTES) {
            throw new IOException("HTTP " + res.statusCode());
        }
        return res.body();
    }

    private static String field(String json, String name) {
        Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }

    // ---------- Hilfen ----------

    static String versionOf(Path p) {
        Matcher m = CORE_FILE.matcher(p.getFileName().toString());
        return m.matches() ? m.group(1) : null;
    }

    static int compare(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? Integer.parseInt(x[i]) : 0;
            int q = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (p != q) {
                return Integer.compare(p, q);
            }
        }
        return 0;
    }

    private boolean isMarkedBad(String version) {
        return Files.exists(dir.resolve("bad-" + version + ".txt"));
    }

    private void markBad(String version) {
        try {
            Files.writeString(dir.resolve("bad-" + version + ".txt"), "abgestuerzt");
        } catch (IOException ignored) {
            // dann eben nicht
        }
    }

    private static void deleteQuietly(Path p) {
        try {
            Files.deleteIfExists(p);
        } catch (IOException ignored) {
            // z. B. von einem anderen laufenden Spiel benutzt
        }
    }

    private static void log(String s) {
        System.out.println(LOG + s);
    }
}
