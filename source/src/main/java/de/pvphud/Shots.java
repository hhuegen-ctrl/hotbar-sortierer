package de.pvphud;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
/** Lädt Screenshots im Hintergrund, verkleinert sie und gibt den Grafikspeicher wieder frei. */
final class Shots {
    record File(Path path, long time) { String name() { return path.getFileName().toString(); } } record Pic(Identifier id, int w, int h) {}
    private static final Pic BAD = new Pic(null, 1, 1); private static final Map<String, Pic> pics = new LinkedHashMap<>(16, .75f, true); private static final Set<String> loading = new HashSet<>(); private static int nr, gen;
    static Path dir() { return Minecraft.getInstance().gameDirectory.toPath().resolve(Screenshot.SCREENSHOT_DIR); }
    /** Neueste zuerst. */
    static List<File> list() {
        List<File> l = new ArrayList<>(); if (!Files.isDirectory(dir())) return l;
        try (var s = Files.list(dir())) { s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png") && Files.isRegularFile(p)).forEach(p -> { try { l.add(new File(p, Files.getLastModifiedTime(p).toMillis())); } catch (java.io.IOException ignored) {} }); } catch (java.io.IOException | java.io.UncheckedIOException e) { PvpMod.LOG.warn("Screenshots nicht lesbar", e); }
        l.sort(Comparator.comparingLong(File::time).reversed()); return l;
    }
    /** null, solange das Bild noch lädt. */
    static Pic get(File f, int max) {
        String k = f.path + "|" + f.time + "|" + max; Pic p = pics.get(k); if (p != null || loading.size() >= 4 || !loading.add(k)) return p; int g = gen;
        Util.nonCriticalIoPool().execute(() -> { NativeImage i = null; try (InputStream in = Files.newInputStream(f.path)) { i = shrink(NativeImage.read(in), max); } catch (Exception e) { PvpMod.LOG.warn("Screenshot nicht lesbar: {}", f.name(), e); } NativeImage im = i;
            Minecraft.getInstance().execute(() -> { loading.remove(k); if (g != gen) { if (im != null) im.close(); return; } if (im == null) { pics.put(k, BAD); return; } Identifier id = PvpMod.id("bild/" + nr++); Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "PvP-Mod Bild", im)); pics.put(k, new Pic(id, im.getWidth(), im.getHeight())); trim(); }); });
        return null;
    }
    static boolean bad(Pic p) { return p == BAD; }
    private static void trim() { long big = pics.values().stream().filter(p -> p.w > 300).count(); if (big > 3) for (var it = pics.values().iterator(); it.hasNext() && big > 3; ) { Pic p = it.next(); if (p.w > 300) { it.remove(); free(p); big--; } } var it = pics.values().iterator(); while (pics.size() > 40 && it.hasNext()) { Pic p = it.next(); it.remove(); free(p); } }
    private static void free(Pic p) { if (p.id != null) Minecraft.getInstance().getTextureManager().release(p.id); }
    /** Beim Schließen der Galerie. */
    static void clear() { gen++; loading.clear(); pics.values().forEach(Shots::free); pics.clear(); }
    static int count() { return pics.size(); }
    /** Auf höchstens max Pixel Breite verkleinern (Mittelwert, damit nichts flimmert). */
    static NativeImage shrink(NativeImage a, int max) {
        int w = a.getWidth(), h = a.getHeight(); float z = Math.min(1, max / (float) Math.max(w, h)); if (z >= 1) return a; int nw = Math.max(1, Math.round(w * z)), nh = Math.max(1, Math.round(h * z)); NativeImage b = new NativeImage(nw, nh, false);
        try { for (int y = 0; y < nh; y++) for (int x = 0; x < nw; x++) { int x0 = x * w / nw, x1 = Math.max(x0 + 1, (x + 1) * w / nw), y0 = y * h / nh, y1 = Math.max(y0 + 1, (y + 1) * h / nh), sx = Math.max(1, (x1 - x0) / 4), sy = Math.max(1, (y1 - y0) / 4), r = 0, g = 0, l = 0, n = 0; for (int v = y0; v < y1; v += sy) for (int u = x0; u < x1; u += sx) { int c = a.getPixel(u, v); r += c >> 16 & 255; g += c >> 8 & 255; l += c & 255; n++; } b.setPixel(x, y, 0xFF000000 | r / n << 16 | g / n << 8 | l / n); } return b; } finally { a.close(); }
    }
    /** Passt das Bild mittig in den Kasten. */
    static void draw(GuiGraphics g, Pic p, int x, int y, int w, int h) { float z = Math.min(w / (float) p.w, h / (float) p.h); int a = Math.max(1, Math.round(p.w * z)), b = Math.max(1, Math.round(p.h * z)); g.blit(RenderPipelines.GUI_TEXTURED, p.id, x + (w - a) / 2, y + (h - b) / 2, 0, 0, a, b, p.w, p.h, p.w, p.h); }
}
