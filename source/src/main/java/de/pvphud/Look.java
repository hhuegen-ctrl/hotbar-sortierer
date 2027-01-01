package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.*;
/** Ein Design: Farben, bewegter Hintergrund und passende Musik. */
record Look(String name, String desc, int top, int bottom, int side, int card, int a, int b, int fx, String track) {
    static final Look[] ALL = {
        new Look("Klassisch", "Ruhig und dunkelblau", 0xF4151B24, 0xF40E1218, 0xF00B0E13, 0xD01C232C, 0x4FC3F7, 0x5C8DF6, 0, "ruhig"),
        new Look("Neon", "Leuchtgitter wie in den 80ern", 0xF4150B2E, 0xF40A0618, 0xF00B0520, 0xC0221540, 0x22E6FF, 0xFF3DCB, 1, "neon"),
        new Look("Inferno", "Glut und fliegende Funken", 0xF41C0B09, 0xF42E0C06, 0xF0140605, 0xC0341611, 0xFF9A2E, 0xFF3B2F, 2, "feuer"),
        new Look("Ender", "Violette Portal-Teilchen", 0xF4120A22, 0xF41B0B30, 0xF00C0618, 0xC0271A3E, 0xC78BFF, 0x6C5CFF, 3, "episch"),
        new Look("Frost", "Eisblau mit Schnee", 0xF410202E, 0xF40B1622, 0xF0081019, 0xC01B3142, 0xA8ECFF, 0x5FA8FF, 4, "ruhig"),
        new Look("Königlich", "Schwarz mit glitzerndem Gold", 0xF4191510, 0xF40D0B08, 0xF00A0806, 0xC02B2418, 0xFFD76A, 0xFF9F43, 5, "episch"),
        new Look("Matrix", "Grüner Zeichenregen", 0xF406140C, 0xF4030A06, 0xF0030805, 0xC00F2719, 0x5CFF8F, 0x19C37D, 6, "dnb"),
        new Look("Regenbogen", "Farben wandern von selbst", 0xF4171720, 0xF40F0F16, 0xF00B0B11, 0xC0242430, 0xFF7AC6, 0x7AD7FF, 7, "neon"), null};
    static final int OWN = 8; static { rebuild(new Config()); }
    /** Das selbst gemischte Design: je Farbe Farbton (0-359) und Kraft (0-100). */
    static void rebuild(Config c) {
        int a = Mth.hsvToRgb(c.own[0] / 360f, c.own[1] / 100f, 1) & 0xFFFFFF, b = Mth.hsvToRgb(c.own[2] / 360f, c.own[3] / 100f, 1) & 0xFFFFFF; float h = c.own[4] / 360f, s = c.own[5] / 100f * .75f; java.util.function.Function<Float, Integer> v = x -> Mth.hsvToRgb(h, s, x) & 0xFFFFFF;
        ALL[OWN] = new Look("Eigenes", "Selbst gemischt", 0xF4000000 | v.apply(.17f), 0xF4000000 | v.apply(.1f), 0xF0000000 | v.apply(.07f), 0xC0000000 | v.apply(.24f), a, b, c.ownFx, Music.TRACKS[c.ownTrack]);
    }
    static int index() { return Mth.clamp(Config.get().design, 0, ALL.length - 1); }
    static Look now() { return ALL[index()]; }
    static void set(int i) { Config.get().design = Math.floorMod(i, ALL.length); Draw.tick(); Config.save(); }
    private static float rnd(int i, int k) { int h = i * 374761393 + k * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65536f; }
    private static float time() { return Config.get().anim ? Util.getMillis() % 3_600_000 / 1000f : 20; }
    private static float frac(float f) { return f - (float) Math.floor(f); }
    /** Bewegter Hintergrund. Rechnet nur aus der Uhrzeit, kostet also außerhalb des Menüs nichts. */
    void scene(GuiGraphics g, int x, int y, int w, int h, float s, int n) {
        float t = time(); int a = Draw.ACCENT, b = Draw.ACCENT2;
        switch (fx) {
            case 1 -> {
                int hor = y + h * 11 / 20, hh = y + h - hor; g.fillGradient(x, hor - hh / 2, x + w, hor, Draw.alpha(b, 0), Draw.alpha(b, .16f * s)); g.fill(x, hor, x + w, hor + 1, Draw.alpha(a, .5f * s));
                for (int i = 0; i < 9; i++) { float p = (i + frac(t * .45f)) / 9; int ly = hor + Math.round(hh * p * p); g.fill(x, ly, x + w, ly + 1, Draw.alpha(b, .42f * p * s)); }
                float cx = x + w / 2f; for (int i = -10; i <= 10; i++) { float x0 = cx + i * w / 26f, dx = i * w / 6.5f; var p = g.pose(); p.pushMatrix(); p.translate(x0, hor); p.rotate((float) -Math.atan2(dx, hh)); g.fillGradient(0, 0, 1, (int) Math.hypot(dx, hh), Draw.alpha(a, .08f * s), Draw.alpha(a, .36f * s)); p.popMatrix(); }
                for (int i = 0; i < n / 2; i++) { float q = .5f + .5f * Mth.sin(t * (1 + rnd(i, 3) * 2) + i); dot(g, x + rnd(i, 1) * w, y + rnd(i, 2) * (hor - y), 1, Draw.alpha(0xFFFFFF, .5f * q * s)); }
            }
            case 2 -> { g.fillGradient(x, y + h * 2 / 3, x + w, y + h, Draw.alpha(b, 0), Draw.alpha(b, (.22f + .05f * Mth.sin(t * 3)) * s)); for (int i = 0; i < n; i++) { float p = frac(t * (.06f + .13f * rnd(i, 2)) + rnd(i, 3)); dot(g, x + rnd(i, 1) * w + Mth.sin(t * 1.7f + i * 2) * 7 * p, y + h - p * h, 1 + (int) (rnd(i, 4) * 2.4f), Draw.alpha(Draw.mix(0xFFFFE08A, Draw.mix(a, b, rnd(i, 5)), Math.min(1, p * 2.2f)), .85f * (1 - p) * s)); } }
            case 3 -> { float cx = x + w / 2f, cy = y + h / 2f; for (int i = 0; i < n * 3 / 2; i++) { float p = frac(t * (.05f + .07f * rnd(i, 2)) + rnd(i, 3)), r = (1 - p) * .62f, an = rnd(i, 1) * 6.283f + p * 3.4f + t * .12f; dot(g, cx + Mth.cos(an) * r * w, cy + Mth.sin(an) * r * h, 1 + (int) (rnd(i, 4) * 2.2f), Draw.alpha(Draw.mix(a, b, rnd(i, 5)), .8f * Mth.sin(p * Mth.PI) * s)); } }
            case 4 -> { for (int i = 0; i < n * 3 / 2; i++) { float v = rnd(i, 2), p = frac(t * (.04f + .08f * v) + rnd(i, 3)); dot(g, x + frac(rnd(i, 1) + Mth.sin(t * .5f + i) * .015f + p * .06f) * w, y + p * h, 1 + (int) (v * 2.3f), Draw.alpha(Draw.mix(0xFFFFFFFF, a, rnd(i, 5)), (.35f + .45f * v) * s)); } }
            case 5 -> { for (int i = 0; i < n; i++) { float q = Mth.sin(t * (.5f + rnd(i, 3)) + rnd(i, 4) * 6.28f); if (q <= 0) continue; q *= q; int sx = (int) (x + rnd(i, 1) * w), sy = (int) (y + frac(rnd(i, 2) + t * .008f) * h), c = Draw.alpha(Draw.mix(a, 0xFFFFFFFF, rnd(i, 5) * .6f), .9f * q * s), d = Draw.alpha(a, .35f * q * s); g.fill(sx, sy, sx + 1, sy + 1, c); g.fill(sx - 1, sy, sx, sy + 1, d); g.fill(sx + 1, sy, sx + 2, sy + 1, d); g.fill(sx, sy - 1, sx + 1, sy, d); g.fill(sx, sy + 1, sx + 1, sy + 2, d); } }
            case 6 -> { var f = net.minecraft.client.Minecraft.getInstance().font; int cols = Math.max(4, Math.min(w / 14, n)); for (int i = 0; i < cols; i++) { float v = 26 + 46 * rnd(i, 2); int len = 5 + (int) (rnd(i, 3) * 5), head = (int) (frac((t * v + rnd(i, 4) * 900) / (h + len * 9 + 40)) * (h + len * 9 + 40)) / 9; for (int k = 0; k < len; k++) { int cy = (head - k) * 9; if (cy < 0 || cy > h - 8) continue; g.drawString(f, "" + "01<>#+=*7X4K".charAt((int) (rnd(i * 31 + head - k, 5 + (int) (t * 2) % 3) * 12)), x + i * w / cols + 3, y + cy, Draw.alpha(k == 0 ? 0xD8FFE4 : a, Math.max(.05f, (1 - k / (float) len) * .62f * s)), false); } } }
            default -> { for (int i = 0; i < n; i++) { float p = frac(t * (.012f + .03f * rnd(i, 2)) + rnd(i, 3)); int c = fx == 7 ? 0xFF000000 | Mth.hsvToRgb(frac(rnd(i, 5) + t * .05f), .6f, 1) : Draw.mix(a, b, rnd(i, 5)); dot(g, x + rnd(i, 1) * w + Mth.sin(t * .4f + i) * 10, y + h - p * h, 1 + (int) (rnd(i, 4) * (fx == 7 ? 2.8f : 1.8f)), Draw.alpha(c, (fx == 7 ? .8f : .42f) * Mth.sin(p * Mth.PI) * s)); } }
        }
    }
    private static void dot(GuiGraphics g, float x, float y, int r, int c) { int a = Math.round(x), b = Math.round(y); g.fill(a, b, a + r, b + r, c); }
    /** Fenster mit Leuchten, Verlauf und einem Licht, das um den Rahmen läuft. */
    static void frame(GuiGraphics g, int x, int y, int w, int h, int side) {
        Look l = now(); float t = time(), pulse = .8f + .2f * Mth.sin(t * 1.6f); int a = Draw.ACCENT, b = Draw.ACCENT2;
        for (int i = 7; i > 0; i--) Draw.grad(g, x - i - 1, y - i - 1, w + 2 * i + 2, h + 2 * i + 2, Draw.alpha(a, .035f * pulse), Draw.alpha(b, .035f * pulse));
        Draw.grad(g, x - 1, y - 1, w + 2, h + 2, Draw.alpha(a, .55f), Draw.alpha(b, .55f));
        int p = 2 * (w + h); for (int k = 0; k < 2; k++) { int s0 = (int) (frac(t * .11f + k * .5f) * p); for (int i = 0; i < 34; i++) spot(g, x - 1, y - 1, w + 1, h + 1, Math.floorMod(s0 - i * 3, p), Draw.alpha(Draw.mix(0xFFFFFFFF, k == 0 ? a : b, Math.min(1, i / 9f)), 1 - i / 34f)); }
        Draw.round(g, x, y, w, h, 0xFF000000 | l.bottom); g.fillGradient(x + 1, y + 2, x + w - 1, y + h - 2, 0xFF000000 | l.top, 0xFF000000 | l.bottom);
        g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1); l.scene(g, x, y, w, h, l.fx == 6 ? .3f : .5f, 40); g.disableScissor(); Clicks.glow(g, x, y, w, h);
        if (side > 0) { g.fill(x + 1, y + 2, x + side, y + h - 2, l.side & 0xFFFFFF | 0xB4000000); g.fillGradient(x + side, y + 6, x + side + 1, y + h / 2, Draw.alpha(a, 0), Draw.alpha(a, .5f)); g.fillGradient(x + side, y + h / 2, x + side + 1, y + h - 6, Draw.alpha(b, .5f), Draw.alpha(b, 0)); }
    }
    private static void spot(GuiGraphics g, int x, int y, int w, int h, int s, int c) { int px, py; if (s < w) { px = x + s; py = y; } else if (s < w + h) { px = x + w; py = y + s - w; } else if (s < 2 * w + h) { px = x + w - (s - w - h); py = y + h; } else { px = x; py = y + Math.max(0, h - (s - 2 * w - h)); } boolean flat = py == y || py == y + h; g.fill(px, py, px + (flat ? 3 : 1), py + (flat ? 1 : 3), c); }
}
