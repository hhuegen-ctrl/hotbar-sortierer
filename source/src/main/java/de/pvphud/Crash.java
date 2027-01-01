package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
/** Erklärt nach einem Absturz in einfachen Worten, was wahrscheinlich los war. */
class Crash extends Panel {
    static Path newest() { Path best = null; long t = 0; Path d = Perf.game().resolve("crash-reports"); if (Files.isDirectory(d)) try (var s = Files.list(d)) { for (Path p : s.toList()) if (p.getFileName().toString().endsWith(".txt")) { long m = Files.getLastModifiedTime(p).toMillis(); if (m > t) { t = m; best = p; } } } catch (IOException ignored) {} return best; }
    /** Beim ersten Startbildschirm: gab es seit dem letzten Mal einen Absturz? */
    static Path fresh() { Config c = Config.get(); Path p = newest(); long t = 0; try { if (p != null) t = Files.getLastModifiedTime(p).toMillis(); } catch (IOException ignored) {} boolean neu = p != null && t > c.crashSeen && c.crashSeen > 0; if (t > c.crashSeen || c.crashSeen == 0) { c.crashSeen = Math.max(t, 1); Config.save(); } return neu ? p : null; }
    record Why(String title, String[] text) {}
    static Why why(String s) {
        String l = s.toLowerCase(Locale.ROOT); if (l.contains("outofmemoryerror") || l.contains("gc overhead")) return new Why("Der Arbeitsspeicher war voll", new String[]{"Gib Minecraft im Launcher 4 GB oder mehr.", "Mach andere Programme zu, zum Beispiel den Browser."});
        if (l.contains("glfw error") || l.contains("opengl") || l.contains("gpu device") || l.contains("driver") && l.contains("nvoglv")) return new Why("Die Grafikkarte hatte ein Problem", new String[]{"Lade den neuesten Grafiktreiber von Nvidia, AMD oder Intel.", "Schalte Shader aus, falls du welche benutzt."});
        if (l.contains("ticking entity") || l.contains("ticking block entity")) return new Why("Etwas in deiner Welt ist kaputt", new String[]{"Ein Tier oder ein Block hat das Spiel angehalten.", "Lade zur Sicherheit eine Sicherung der Welt."});
        Set<String> ids = new LinkedHashSet<>(); Matcher m = Pattern.compile("(?:mixin (?:apply|transformation) .*?from mod |provided by '|from mod )([a-z0-9_-]{2,64})").matcher(l); while (m.find() && ids.size() < 3) ids.add(m.group(1)); ids.removeAll(Set.of("minecraft", "fabricloader", "java")); if (ids.isEmpty() && l.contains("de.pvphud")) ids.add("pvphud");
        if (!ids.isEmpty()) return new Why("Wahrscheinlich war eine Mod schuld", new String[]{"Verdächtig: " + String.join(", ", ids), ids.contains("pvphud") ? "Schick Claude den Fehler-Bericht, dann repariere ich es." : "Nimm sie kurz aus dem Mods-Ordner und starte neu."});
        return new Why("Der Grund ist nicht eindeutig", new String[]{"Starte Minecraft neu. Passiert es wieder,", "schick Claude den Fehler-Bericht."});
    }
    private final Path file; private final Why why; private final String line;
    Crash(Screen p, Path f) { super(p, "Minecraft ist abgestürzt", 330, 176); file = f; String s = ""; try { s = Files.readString(f); } catch (IOException | RuntimeException ignored) {} why = why(s); String d = ""; for (String x : s.split("\n")) if (x.startsWith("Description:")) { d = x.substring(12).strip(); break; } line = d; }
    @Override protected void init() { place(); addRenderableWidget(new Ui.Button(px + 12, py + ph - 28, 100, 18, "Fehler-Bericht", () -> { Perf.saveReport(); onClose(); }).accent()); addRenderableWidget(new Ui.Button(px + 116, py + ph - 28, 100, 18, "Datei ansehen", () -> net.minecraft.util.Util.getPlatform().openPath(file))); addRenderableWidget(new Ui.Button(px + pw - 102, py + ph - 28, 90, 18, "Okay", this::onClose)); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); g.drawString(font, why.title, px + 12, py + 34, Draw.BAD, false); for (int i = 0; i < why.text.length; i++) g.drawString(font, font.plainSubstrByWidth(why.text[i], pw - 24), px + 12, py + 52 + i * 14, Draw.TEXT, false); if (!line.isEmpty()) g.drawString(font, font.plainSubstrByWidth("Meldung: " + line, pw - 24), px + 12, py + 92, Draw.MUTED, false); g.drawString(font, file.getFileName().toString(), px + 12, py + 106, Draw.MUTED, false); }
}
