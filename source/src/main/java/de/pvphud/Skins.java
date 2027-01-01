package de.pvphud;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.io.*;
import java.nio.file.*;
import java.util.*;
/** Rechnet aus, welchen Skin-Pixel die Maus auf der 3D-Figur trifft, und liest und speichert Skin-Dateien. */
final class Skins {
    static final Path DIR = Config.DIR.resolve("skins");
    /** Ein Körperteil: Lage im Modell, Größe und Stelle im Skin-Bild. other = Gegenstück auf der anderen Seite. */
    record Box(String name, float x, float y, float z, int w, int h, int d, int u, int v, float grow, boolean outer, int other) {}
    record Hit(int u, int v, int box, int face, float x, float y, float z, float depth) {}
    static List<Box> boxes(boolean slim) {
        int a = slim ? 3 : 4; float r = slim ? -7 : -8; return List.of(new Box("Kopf", -4, -8, -4, 8, 8, 8, 0, 0, 0, false, 0), new Box("Körper", -4, 0, -2, 8, 12, 4, 16, 16, 0, false, 1), new Box("Rechter Arm", r, 0, -2, a, 12, 4, 40, 16, 0, false, 3), new Box("Linker Arm", 4, 0, -2, a, 12, 4, 32, 48, 0, false, 2), new Box("Rechtes Bein", -3.9f, 12, -2, 4, 12, 4, 0, 16, 0, false, 5), new Box("Linkes Bein", -.1f, 12, -2, 4, 12, 4, 16, 48, 0, false, 4),
            new Box("Hut", -4, -8, -4, 8, 8, 8, 32, 0, .5f, true, 6), new Box("Jacke", -4, 0, -2, 8, 12, 4, 16, 32, .25f, true, 7), new Box("Rechter Ärmel", r, 0, -2, a, 12, 4, 40, 32, .25f, true, 9), new Box("Linker Ärmel", 4, 0, -2, a, 12, 4, 48, 48, .25f, true, 8), new Box("Rechtes Hosenbein", -3.9f, 12, -2, 4, 12, 4, 0, 32, .25f, true, 11), new Box("Linkes Hosenbein", -.1f, 12, -2, 4, 12, 4, 0, 48, .25f, true, 10));
    }
    /** Genau dieselbe Lage, mit der Minecraft die Figur zeichnet. */
    static Matrix4f matrix(float w, float h, float f, float rx, float ry, float pivot) { float p = -pivot * f; return new Matrix4f().translate(0, p, 0).rotateX((float) Math.toRadians(rx)).translate(0, -p, 0).translate(w / 2, h, 0).scale(f, f, -f).rotateY((float) Math.toRadians(-ry)).translate(0, -1.601f, 0).scale(1 / 16f); }
    /** Seiten: 0 links(-x), 1 rechts(+x), 2 oben, 3 unten, 4 vorne, 5 hinten. */
    static Hit pick(List<Box> l, Matrix4f m, float mx, float my, boolean outer) {
        Matrix4f inv = new Matrix4f(m).invert(); Vector3f o = inv.transformPosition(new Vector3f(mx, my, 1000)), d = inv.transformDirection(new Vector3f(0, 0, -1)); Hit best = null;
        for (int i = 0; i < l.size(); i++) { Box b = l.get(i); if (b.outer != outer) continue; float g = b.grow; float[] lo = {b.x - g, b.y - g, b.z - g}, hi = {b.x + b.w + g, b.y + b.h + g, b.z + b.d + g}, op = {o.x, o.y, o.z}, dp = {d.x, d.y, d.z}; float tn = -Float.MAX_VALUE, tf = Float.MAX_VALUE; int face = -1; boolean miss = false;
            for (int a = 0; a < 3; a++) { if (Math.abs(dp[a]) < 1e-7f) { if (op[a] < lo[a] || op[a] > hi[a]) miss = true; continue; } float t1 = (lo[a] - op[a]) / dp[a], t2 = (hi[a] - op[a]) / dp[a]; int f = a * 2; if (t1 > t2) { float t = t1; t1 = t2; t2 = t; f++; } if (t1 > tn) { tn = t1; face = f; } tf = Math.min(tf, t2); }
            if (miss || tn > tf || face < 0 || best != null && tn >= best.depth) continue; Hit h = texel(l, i, face, op[0] + dp[0] * tn, op[1] + dp[1] * tn, op[2] + dp[2] * tn, tn); if (h != null) best = h; }
        return best;
    }
    static Hit texel(List<Box> l, int i, int face, float x, float y, float z, float t) {
        Box b = l.get(i); float g = b.grow; int a = cell(x, b.x, b.w, g), c = cell(y, b.y, b.h, g), e = cell(z, b.z, b.d, g), u, v;
        switch (face) { case 0 -> { u = b.u + b.d - 1 - e; v = b.v + b.d + c; } case 1 -> { u = b.u + b.d + b.w + e; v = b.v + b.d + c; } case 2 -> { u = b.u + b.d + a; v = b.v + b.d - 1 - e; } case 3 -> { u = b.u + b.d + b.w + a; v = b.v + b.d - 1 - e; } case 4 -> { u = b.u + b.d + a; v = b.v + b.d + c; } default -> { u = b.u + 2 * b.d + b.w + b.w - 1 - a; v = b.v + b.d + c; } }
        return new Hit(u, v, i, face, x, y, z, t);
    }
    private static int cell(float p, float from, int n, float g) { return Math.max(0, Math.min(n - 1, (int) Math.floor((p - from + g) / (n + 2 * g) * n))); }
    /** Dieselbe Stelle auf der anderen Körperseite. */
    static Hit mirror(List<Box> l, Hit h) { return texel(l, l.get(h.box).other, h.face < 2 ? 1 - h.face : h.face, -h.x, h.y, h.z, 0); }
    /** Die Seite eines Körperteils im Skin-Bild: x, y, Breite, Höhe. */
    static int[] rect(Box b, int f) { return switch (f) { case 0 -> new int[]{b.u, b.v + b.d, b.d, b.h}; case 1 -> new int[]{b.u + b.d + b.w, b.v + b.d, b.d, b.h}; case 2 -> new int[]{b.u + b.d, b.v, b.w, b.d}; case 3 -> new int[]{b.u + b.d + b.w, b.v, b.w, b.d}; case 4 -> new int[]{b.u + b.d, b.v + b.d, b.w, b.h}; default -> new int[]{b.u + 2 * b.d + b.w, b.v + b.d, b.w, b.h}; }; }
    private static int[] pixels(NativeImage i) throws IOException { if (i.getWidth() != 64 || i.getHeight() != 64) throw new IOException("Nur Skins mit 64 x 64 Pixeln gehen"); int[] p = new int[4096]; for (int k = 0; k < 4096; k++) p[k] = i.getPixel(k % 64, k / 64); return p; }
    static int[] read(Path p) throws IOException { if (Files.size(p) > 200_000) throw new IOException("Das ist kein Skin"); try (InputStream in = Files.newInputStream(p); NativeImage i = NativeImage.read(in)) { return pixels(i); } }
    /** Der Skin, den man gerade trägt. */
    static int[] own(PlayerSkin s) throws IOException { var mc = Minecraft.getInstance(); var id = s.body().texturePath(); if (mc.getTextureManager().getTexture(id) instanceof DynamicTexture t && t.getPixels() != null) return pixels(t.getPixels()); var r = mc.getResourceManager().getResource(id).orElseThrow(() -> new IOException("Dein Skin ist noch nicht geladen")); try (InputStream in = r.open(); NativeImage i = NativeImage.read(in)) { return pixels(i); } }
    static Path write(int[] p) throws IOException { Files.createDirectories(DIR); int n = 1; while (Files.exists(DIR.resolve("mein-skin-" + n + ".png"))) n++; Path f = DIR.resolve("mein-skin-" + n + ".png"); try (NativeImage i = new NativeImage(64, 64, false)) { for (int k = 0; k < 4096; k++) i.setPixel(k % 64, k / 64, p[k]); i.writeToFile(f); } return f; }
    static List<Path> files() { if (!Files.isDirectory(DIR)) return List.of(); try (var s = Files.list(DIR)) { return s.filter(x -> x.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")).sorted().toList(); } catch (IOException e) { return List.of(); } }
}
