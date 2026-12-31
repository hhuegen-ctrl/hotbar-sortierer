package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
final class Draw {
    static final int PANEL = 0xA0101318, TEXT = 0xFFF2F4F7, MUTED = 0xFF9AA3AF, LINE = 0x30FFFFFF;
    static final int[] THEMES = {0x4FC3F7, 0x7BE38B, 0xFFB74D, 0xFF6B6B, 0xF48FB1, 0xB388FF};
    static int ACCENT = 0xFF000000 | THEMES[0];
    static void theme(int i) { ACCENT = 0xFF000000 | THEMES[Math.max(0, Math.min(THEMES.length - 1, i))]; }
    private static int shade(float f) { int r = 0xFF; for (int s = 16; s >= 0; s -= 8) r = r << 8 | Math.round((ACCENT >> s & 255) * f); return r; }
    static int dark() { return shade(.55f); } static int hover() { return shade(.72f); }
    static void round(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x + 2, y, x + w - 2, y + 1, c); g.fill(x + 1, y + 1, x + w - 1, y + 2, c);
        g.fill(x, y + 2, x + w, y + h - 2, c);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, c); g.fill(x + 2, y + h - 1, x + w - 2, y + h, c);
    }
    static int alpha(int rgb, float a) { return (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | (rgb & 0xFFFFFF); }
}
