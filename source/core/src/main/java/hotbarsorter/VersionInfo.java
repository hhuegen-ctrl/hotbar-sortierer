package hotbarsorter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fabricmc.loader.api.FabricLoader;

/** Welche Version laeuft, und ist schon eine neuere heruntergeladen? */
public final class VersionInfo {
    private static final Pattern FILE = Pattern.compile("core-(\\d+(?:\\.\\d+)*)\\.jar");
    private static String current;

    private VersionInfo() {
    }

    /** Die laufende Version, z. B. "1.0.4". */
    public static String current() {
        if (current == null) {
            current = "?";
            try (InputStream in = VersionInfo.class.getResourceAsStream("/hotbarsorter-version.txt")) {
                if (in != null) {
                    current = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
                }
            } catch (IOException e) {
                // bleibt "?"
            }
        }
        return current;
    }

    /** Neuere, schon heruntergeladene Version (gilt nach Neustart) oder null. */
    public static String pending() {
        String best = null;
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("hotbar-sortierer-core");
        if (!Files.isDirectory(dir)) {
            return null;
        }
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir)) {
            for (Path p : ds) {
                Matcher m = FILE.matcher(p.getFileName().toString());
                if (m.matches() && compare(m.group(1), current()) > 0
                        && !Files.exists(dir.resolve("bad-" + m.group(1) + ".txt"))
                        && (best == null || compare(m.group(1), best) > 0)) {
                    best = m.group(1);
                }
            }
        } catch (IOException e) {
            return null;
        }
        return best;
    }

    static int compare(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int xi = i < x.length ? parse(x[i]) : 0;
            int yi = i < y.length ? parse(y[i]) : 0;
            if (xi != yi) {
                return Integer.compare(xi, yi);
            }
        }
        return 0;
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
