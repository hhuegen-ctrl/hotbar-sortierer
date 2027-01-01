package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Util;
/** Zählt Treffer hintereinander, ohne selbst getroffen zu werden. Und der Rang in der Mod, aus Siegen und Combos. */
final class Combo {
    static int count; private static long at; private static int hurt; private static final int TIME = 4000;
    static void hit(boolean player) { long now = Util.getMillis(); if (now - at > TIME) count = 0; count++; at = now; Config c = Config.get(); if (player && count > c.comboBest) { c.comboBest = count; Config.save(); Rank.check(); } }
    static void tick(Minecraft mc) { if (mc.player == null) { count = 0; return; } int h = mc.player.hurtTime; if (h > hurt) count = 0; hurt = h; if (Util.getMillis() - at > TIME) count = 0; }
    static void render(GuiGraphics g) {
        if (!Config.get().combo || count < 2) return; var mc = Minecraft.getInstance(); if (mc.options.hideGui || mc.screen != null) return; long d = Util.getMillis() - at; float a = Math.min(1, (TIME - d) / 600f), pop = d < 160 ? 1.5f - .5f * d / 160f : 1, s = Math.min(2.2f, 1.3f + count * .05f) * pop; if (a < .05f) return; String t = count + "x"; int col = count >= 10 ? 0xFF6B6B : count >= 5 ? 0xFFD54F : Draw.ACCENT; var p = g.pose();
        p.pushMatrix(); p.translate(g.guiWidth() / 2f + 26, g.guiHeight() / 2f - 14); p.scale(s, s); g.drawString(mc.font, t, 0, -4, Draw.alpha(col, a), true); p.popMatrix(); p.pushMatrix(); p.translate(g.guiWidth() / 2f + 26, g.guiHeight() / 2f - 2); p.scale(.7f, .7f); g.drawString(mc.font, "COMBO", 0, 0, Draw.alpha(0xF2F4F7, a), true); p.popMatrix();
    }
}
