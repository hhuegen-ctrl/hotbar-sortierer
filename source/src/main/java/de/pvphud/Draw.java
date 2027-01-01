package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.*;
final class Draw {
    static final int LINE = 0x30FFFFFF; static int TEXT = 0xFFF2F4F7, MUTED = 0xFF9AA3AF, SOFT = 0xFFC5CBD3, GOOD = 0xFF7BE38B, BAD = 0xFFFF6B6B, PANEL = 0xA0101318;
    /** Heller Modus: gilt nur, während ein Fenster der Mod gezeichnet wird. */
    static boolean light; static void light(boolean b) { light = b && Config.get().light; TEXT = light ? 0xFF1B2230 : 0xFFF2F4F7; MUTED = light ? 0xFF5A6475 : 0xFF9AA3AF; SOFT = light ? 0xFF3A4455 : 0xFFC5CBD3; tick(); }
    static final int[] THEMES = {0x4FC3F7, 0x7BE38B, 0xFFB74D, 0xFF6B6B, 0xF48FB1, 0xB388FF}; private static final int[] SECOND = {5, 0, 3, 2, 5, 4};
    static int ACCENT = 0xFF4FC3F7, ACCENT2 = 0xFFB388FF;
    /** Farben aus Design und eigener Farbe. Beim Regenbogen wandern sie mit der Zeit. */
    static void tick() {
        Config c = Config.get(); Look l = Look.now(); PANEL = 0xA0000000 | l.bottom() & 0xFFFFFF;
        if (c.color >= 0) { ACCENT = 0xFF000000 | THEMES[c.color]; ACCENT2 = 0xFF000000 | THEMES[SECOND[c.color]]; }
        else if (l.fx() == 7) { float t = Util.getMillis() % 12000 / 12000f; ACCENT = 0xFF000000 | Mth.hsvToRgb(t, .55f, 1); ACCENT2 = 0xFF000000 | Mth.hsvToRgb((t + .3f) % 1, .6f, 1); }
        else { ACCENT = 0xFF000000 | l.a(); ACCENT2 = 0xFF000000 | l.b(); }
        if (light) { ACCENT = mix(ACCENT, 0xFF000000, .42f); ACCENT2 = mix(ACCENT2, 0xFF000000, .38f); }
        // Für Farbenblinde: Blau statt Grün, Orange statt Rot
        GOOD = c.blind ? 0xFF58B4FF : light ? 0xFF1E8E45 : 0xFF7BE38B; BAD = c.blind ? 0xFFFFA63D : light ? 0xFFC8323A : 0xFFFF6B6B;
    }
    static int mix(int a, int b, float t) { int r = 0; for (int s = 0; s < 32; s += 8) { int x = a >>> s & 255, y = b >>> s & 255; r |= Math.round(x + (y - x) * t) << s; } return r; }
    private static int shade(int c, float f) { return mix(0xFF000000, c, f); }
    static int dark() { return shade(ACCENT, light ? .95f : .55f); } static int hover() { return shade(ACCENT, light ? 1 : .72f); }
    static int dark2() { return shade(ACCENT2, light ? .95f : .55f); } static int hover2() { return shade(ACCENT2, light ? 1 : .72f); }
    static void round(GuiGraphics g, int x, int y, int w, int h, int c) {
        if (Config.get().square) { g.fill(x, y, x + w, y + h, c); return; }
        g.fill(x + 2, y, x + w - 2, y + 1, c); g.fill(x + 1, y + 1, x + w - 1, y + 2, c);
        g.fill(x, y + 2, x + w, y + h - 2, c);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, c); g.fill(x + 2, y + h - 1, x + w - 2, y + h, c);
    }
    /** Verlauf von links nach rechts (Minecraft kann nur von oben nach unten, also gedreht). */
    static void side(GuiGraphics g, int x, int y, int w, int h, int a, int b) { if (w <= 0 || h <= 0) return; var p = g.pose(); p.pushMatrix(); p.translate(x, y + h); p.rotate(-Mth.HALF_PI); g.fillGradient(0, 0, h, w, a, b); p.popMatrix(); }
    static void grad(GuiGraphics g, int x, int y, int w, int h, int a, int b) { if (Config.get().square) { side(g, x, y, w, h, a, b); return; } side(g, x + 2, y, w - 4, 1, a, b); side(g, x + 1, y + 1, w - 2, 1, a, b); side(g, x, y + 2, w, h - 4, a, b); side(g, x + 1, y + h - 2, w - 2, 1, a, b); side(g, x + 2, y + h - 1, w - 4, 1, a, b); }
    /** Schrift mit wanderndem Farbverlauf. */
    static void text(GuiGraphics g, net.minecraft.client.gui.Font f, String s, int x, int y) { float t = Config.get().anim ? Util.getMillis() % 100000 / 700f : 0; for (int i = 0; i < s.length(); i++) { String c = s.substring(i, i + 1); g.drawString(f, c, x, y, mix(mix(ACCENT, ACCENT2, .5f + .5f * Mth.sin(i * .55f - t)), 0xFFFFFFFF, .25f), false); x += f.width(c); } }
    /** Mittig; im hellen Modus ohne Schatten, sonst verschwimmt die Schrift. */
    static void center(GuiGraphics g, net.minecraft.client.gui.Font f, String s, int x, int y, int c) { g.drawString(f, s, x - f.width(s) / 2, y, c, !light); }
    static void center(GuiGraphics g, net.minecraft.client.gui.Font f, net.minecraft.network.chat.Component s, int x, int y, int c) { g.drawString(f, s, x - f.width(s) / 2, y, c, !light); }
    static int on() { return light ? 0xFFFFFFFF : TEXT; }
    static int alpha(int rgb, float a) { return (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | (rgb & 0xFFFFFF); }
}
