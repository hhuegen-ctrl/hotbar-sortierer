package de.pvphud;
import net.minecraft.util.Util;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.zip.*;
/** FFmpeg: macht aus Bildern ein Video. Wird einmal geladen, mit fester Version und Prüfsumme. */
final class Ff {
    private static final String URL = "https://github.com/GyanD/codexffmpeg/releases/download/7.1.1/ffmpeg-7.1.1-essentials_build.zip", SHA = "04861d3339c5ebe38b56c19a15cf2c0cc97f5de4fa8910e4d47e5e6404e4a2d4"; private static final long SIZE = 92_234_348;
    static final Path DIR = Config.DIR.resolve("ffmpeg"); static volatile int percent = -1; static volatile String error = ""; private static volatile String encoder;
    private static boolean windows() { return Util.getPlatform() == Util.OS.WINDOWS; }
    /** Pfad zum Programm oder null, wenn es noch fehlt. */
    static String path() { if (windows()) { Path p = DIR.resolve("ffmpeg.exe"); return Files.isRegularFile(p) ? p.toAbsolutePath().toString() : null; } for (String d : new String[]{"/usr/bin/ffmpeg", "/usr/local/bin/ffmpeg", "/opt/homebrew/bin/ffmpeg"}) if (Files.isExecutable(Path.of(d))) return d; return null; }
    static String status() { return path() != null ? "Ist da" : percent >= 0 ? "Lädt " + percent + " %" : !error.isEmpty() ? error : windows() ? "Fehlt noch, 92 MB" : "Bitte selbst installieren"; }
    static synchronized void install(Runnable then) { if (path() != null) { if (then != null) then.run(); return; } if (percent >= 0 || !windows()) return; percent = 0; error = ""; Thread t = new Thread(() -> { try { load(URL, SHA, DIR.resolve("ffmpeg.exe")); net.minecraft.client.Minecraft.getInstance().execute(() -> { PvpMod.chat("FFmpeg ist da. Jetzt kannst du aufnehmen!"); if (then != null) then.run(); }); } catch (Exception e) { error = "Laden ging nicht"; PvpMod.LOG.warn("FFmpeg nicht geladen", e); } finally { percent = -1; } }, "PvP-Mod FFmpeg"); t.setDaemon(true); t.start(); }
    /** Lädt das Archiv, prüft es und packt nur ffmpeg.exe und die Lizenz aus. */
    static void load(String url, String sha, Path to) throws Exception {
        Files.createDirectories(to.getParent()); Path zip = to.resolveSibling("ffmpeg.zip"); try (HttpClient h = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(15)).build()) {
            var r = h.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(20)).build(), HttpResponse.BodyHandlers.ofInputStream()); if (r.statusCode() != 200) throw new IOException("Status " + r.statusCode()); long all = r.headers().firstValueAsLong("content-length").orElse(SIZE), n = 0; try (InputStream in = r.body(); OutputStream o = Files.newOutputStream(zip)) { byte[] b = new byte[65536]; for (int k; (k = in.read(b)) > 0; ) { o.write(b, 0, k); n += k; percent = (int) Math.min(99, n * 100 / Math.max(1, all)); if (n > 200_000_000) throw new IOException("Zu groß"); } }
            var d = java.security.MessageDigest.getInstance("SHA-256"); try (InputStream in = Files.newInputStream(zip)) { byte[] b = new byte[65536]; for (int k; (k = in.read(b)) > 0; ) d.update(b, 0, k); } if (!HexFormat.of().formatHex(d.digest()).equals(sha)) throw new IOException("Prüfsumme falsch");
            Path tmp = to.resolveSibling(to.getFileName() + ".neu"); boolean ok = false; try (ZipInputStream z = new ZipInputStream(new BufferedInputStream(Files.newInputStream(zip)))) { for (ZipEntry e; (e = z.getNextEntry()) != null; ) { if (e.getName().endsWith("/bin/ffmpeg.exe")) { Files.copy(z, tmp, StandardCopyOption.REPLACE_EXISTING); ok = true; } else if (e.getName().endsWith("/LICENSE")) Files.copy(z, to.resolveSibling("LICENSE.txt"), StandardCopyOption.REPLACE_EXISTING); } } if (!ok) throw new IOException("ffmpeg.exe fehlt im Archiv"); Files.move(tmp, to, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(zip); }
    }
    /** Sucht den schnellsten Weg: Grafikkarte von Nvidia, AMD oder Intel, sonst der Prozessor. */
    static String encoder() { if (encoder != null) return encoder; String f = path(); if (f == null) return "libx264"; for (String e : new String[]{"h264_nvenc", "h264_amf", "h264_qsv"}) try { Process p = new ProcessBuilder(f, "-hide_banner", "-loglevel", "error", "-f", "lavfi", "-i", "color=black:s=640x360:r=30:d=0.2", "-pix_fmt", "yuv420p", "-c:v", e, "-f", "null", "-").redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start(); p.getOutputStream().close(); if (p.waitFor(8, TimeUnit.SECONDS)) { if (p.exitValue() == 0) return encoder = e; } else p.destroyForcibly(); } catch (IOException x) { break; } catch (InterruptedException x) { Thread.currentThread().interrupt(); break; } return encoder = "libx264"; }
    /** Einstellungen je Weg: fast heißt beim Spielen, sonst schöner fürs fertige Video. */
    static List<String> quality(boolean fast, int mbit) { String r = mbit + "M", m = mbit * 3 / 2 + "M", b = mbit * 2 + "M"; return switch (encoder()) { case "h264_nvenc" -> List.of("-c:v", "h264_nvenc", "-preset", fast ? "p3" : "p5", "-b:v", r, "-maxrate", m, "-bufsize", b); case "h264_amf" -> List.of("-c:v", "h264_amf", "-quality", fast ? "speed" : "quality", "-b:v", r, "-maxrate", m, "-bufsize", b); case "h264_qsv" -> List.of("-c:v", "h264_qsv", "-preset", fast ? "veryfast" : "medium", "-b:v", r, "-maxrate", m, "-bufsize", b); default -> List.of("-c:v", "libx264", "-preset", fast ? "ultrafast" : "veryfast", "-crf", fast ? "20" : "21", "-maxrate", m, "-bufsize", b); }; }
}
