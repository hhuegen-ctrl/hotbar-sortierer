package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.*;
import java.util.*;
/** Klick-Animation: eine Welle und Funken in den Farben des Designs, dazu ein weiches Licht an der Maus. */
final class Clicks {
    private record Click(float x, float y, long t, int seed) {} private static final List<Click> list = new ArrayList<>(); private static int n; static float mx = -999, my = -999;
    static void init() {
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, s, w, h) -> { if (!ours(s)) return; net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.beforeMouseClick(s).register((q, e) -> add((float) e.x(), (float) e.y())); net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(s).register((q, g, x, y, t) -> draw(g, x, y)); });
    }
    /** Nur in den Menüs der Mod und auf ihrem Startbildschirm, nie im Inventar oder in Kisten. */
    static boolean ours(net.minecraft.client.gui.screens.Screen s) { return s.getClass().getPackageName().equals("de.pvphud") || s instanceof net.minecraft.client.gui.screens.TitleScreen && TitleLook.on(); }
    private static void add(float x, float y) { if (!Config.get().anim || !Config.get().clicks) return; list.add(new Click(x, y, Util.getMillis(), n++)); while (list.size() > 8) list.remove(0); }
    static int active() { return list.size(); }
    static void draw(GuiGraphics g, int x, int y) {
        mx = x; my = y; if (!Config.get().anim) { list.clear(); return; } long now = Util.getMillis(); list.removeIf(c -> now - c.t > 650); if (list.isEmpty()) return; g.nextStratum();
        for (Click c : list) { float p = (now - c.t) / 650f, e = 1 - (1 - p) * (1 - p) * (1 - p), a = 1 - p; ring(g, c, 3 + e * 21, a * .25f, 64, Draw.ACCENT, 5); ring(g, c, 3 + e * 21, Math.min(1, a * 1.4f), 72, Draw.ACCENT, 2.2f); ring(g, c, 1 + e * 12, a, 44, Draw.ACCENT2, 1.6f); if (p < .22f) { float s = 3.5f * (1 - p / .22f); quad(g, c.x, c.y, s, Draw.alpha(0xFFFFFF, .9f)); }
            for (int i = 0; i < 12; i++) { float an = i * Mth.TWO_PI / 12 + rnd(c.seed * 31 + i) * .5f, v = 20 + 30 * rnd(c.seed * 17 + i * 7), q = (now - c.t) / 1000f; quad(g, c.x + Mth.cos(an) * v * e, c.y + Mth.sin(an) * v * e + 70 * q * q, .6f + 1.8f * a, Draw.alpha(i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? Draw.ACCENT : Draw.ACCENT2, a)); } }
    }
    private static void ring(GuiGraphics g, Click c, float r, float a, int k, int col, float s) { for (int i = 0; i < k; i++) { float an = i * Mth.TWO_PI / k; quad(g, c.x + Mth.cos(an) * r, c.y + Mth.sin(an) * r, s, Draw.alpha(col, a)); } }
    static void quad(GuiGraphics g, float x, float y, float s, int c) { var p = g.pose(); p.pushMatrix(); p.translate(x, y); p.scale(s, s); p.translate(-.5f, -.5f); g.fill(0, 0, 1, 1, c); p.popMatrix(); }
    static float rnd(int i) { int h = i * 374761393; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65536f; }
    /** Licht, das der Maus im Fenster folgt. */
    static void glow(GuiGraphics g, int x, int y, int w, int h) { if (!Config.get().anim || mx < x || my < y || mx >= x + w || my >= y + h) return; g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1); for (int i = 1; i <= 9; i++) { int r = i * 8; for (int k = 0; k < 3; k++) { int a = k == 0 ? r : k == 1 ? r * 3 / 4 : r / 2, b = k == 0 ? r / 2 : k == 1 ? r * 3 / 4 : r; g.fill((int) mx - a, (int) my - b, (int) mx + a, (int) my + b, Draw.alpha(Draw.mix(Draw.ACCENT, Draw.ACCENT2, i / 9f), .0085f)); } } g.disableScissor(); }
}
