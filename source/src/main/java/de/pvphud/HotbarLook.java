package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
/** Hotbar in den Farben des Designs. Ersetzt nur die Bilder, nicht die Plätze. */
public final class HotbarLook {
    public static boolean draw(GuiGraphics g, String what, int x, int y, int w, int h) {
        if (!Config.get().hotbar) return false; if (what.endsWith("hotbar")) { box(g, x, y, w, h); for (int i = 1; i < 9; i++) g.fill(x + 1 + i * 20, y + 4, x + 2 + i * 20, y + h - 4, 0x28FFFFFF); return true; }
        if (what.endsWith("hotbar_selection")) { Draw.grad(g, x + 1, y + 1, 22, 22, Draw.alpha(Draw.ACCENT, .55f), Draw.alpha(Draw.ACCENT2, .55f)); int a = Draw.ACCENT, b = Draw.ACCENT2; Draw.side(g, x + 2, y, 20, 2, a, b); Draw.side(g, x + 2, y + 22, 20, 1, a, b); g.fill(x, y + 2, x + 2, y + 21, a); g.fill(x + 22, y + 2, x + 24, y + 21, b); return true; }
        if (what.contains("hotbar_offhand")) { box(g, what.endsWith("left") ? x : x + 7, y + 1, 22, 22); return true; } return false;
    }
    private static void box(GuiGraphics g, int x, int y, int w, int h) { Draw.grad(g, x, y, w, h, Draw.alpha(Draw.ACCENT, .85f), Draw.alpha(Draw.ACCENT2, .85f)); g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xF0000000 | Look.now().bottom() & 0xFFFFFF); g.fillGradient(x + 1, y + 1, x + w - 1, y + h / 2, 0x18FFFFFF, 0); }
}
