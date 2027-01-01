package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.*;
import java.util.*;
/** Kleines Feuerwerk auf dem eigenen Bildschirm nach einem Kill. Lässt die Mitte frei, damit man weiter sieht. */
final class KillFx {
    private record Burst(float x, float y, long t, int seed) {} private static final List<Burst> list = new ArrayList<>(); private static String who = ""; private static long at; static int count;
    static void go(String name) {
        Tones.play(Tones.On.KILL); if (!Config.get().killFx) return; count++; who = name; at = Util.getMillis(); list.clear(); float[][] p = {{.22f, .3f}, {.78f, .28f}, {.14f, .55f}, {.86f, .52f}, {.34f, .16f}, {.66f, .17f}}; for (int i = 0; i < p.length; i++) list.add(new Burst(p[i][0], p[i][1], at + i * 140L, count * 50 + i));
    }
    static boolean active() { return !list.isEmpty(); }
    static void render(GuiGraphics g) {
        if (list.isEmpty()) return; long now = Util.getMillis(); list.removeIf(b -> now - b.t > 1300); float w = g.guiWidth(), h = g.guiHeight(); g.nextStratum();
        for (Burst b : list) { if (now < b.t) continue; float s = (now - b.t) / 1000f, p = s / 1.3f, e = 1 - (1 - p) * (1 - p) * (1 - p), a = 1 - p * p; int col = b.seed % 3 == 0 ? 0xFFFFD54F : b.seed % 3 == 1 ? Draw.ACCENT : Draw.ACCENT2;
            for (int i = 0; i < 34; i++) { float an = i * Mth.TWO_PI / 34 + b.seed, v = (i % 2 == 0 ? 46 : 30) * (.8f + .4f * Clicks.rnd(b.seed * 97 + i)); for (int k = 0; k < 3; k++) { float q = Math.max(0, e - k * .05f); Clicks.quad(g, b.x * w + Mth.cos(an) * v * q, b.y * h + Mth.sin(an) * v * q + 26 * s * s, 2.2f - k * .5f, Draw.alpha(i % 5 == 0 ? 0xFFFFFF : col, a * (1 - k * .3f))); } } }
        float t = (now - at) / 1000f; if (t < 1.6f && !who.isEmpty()) { var f = net.minecraft.client.Minecraft.getInstance().font; String s = "KILL: " + who; float z = 1.5f * (t < .15f ? .6f + .4f * t / .15f : 1), a = Math.min(1, (1.6f - t) / .4f); if (a > .05f) { g.pose().pushMatrix(); g.pose().translate(w / 2, h * .68f); g.pose().scale(z, z); g.drawString(f, s, -f.width(s) / 2, 0, Draw.alpha(0xFFD54F, a), true); g.pose().popMatrix(); } }
    }
}
