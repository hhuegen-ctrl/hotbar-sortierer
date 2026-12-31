package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Util;
/** Eine große Meldung im oberen Bilddrittel, die weich verschwindet. */
final class Alerts {
    private static String text = ""; private static int color; private static long from, until;
    static String last() { return text; }
    static void show(String t, int rgb, int ms) { text = t; color = rgb; from = Util.getMillis(); until = from + ms; }
    static void sound(SoundEvent s, float vol, float pitch) { var p = Minecraft.getInstance().player; if (p != null) p.playSound(s, vol, pitch); }
    static void render(GuiGraphics g) {
        long now = Util.getMillis(); if (now >= until || text.isEmpty()) return; var f = Minecraft.getInstance().font;
        float a = Math.min(1, (until - now) / 400f), in = Math.min(1, (now - from) / 150f), s = Math.min(1.9f, (g.guiWidth() - 20f) / (f.width(text) + 16)) * (.85f + .15f * in); int w = f.width(text) + 16;
        g.nextStratum(); g.pose().pushMatrix(); g.pose().translate(g.guiWidth() / 2f, g.guiHeight() * .24f); g.pose().scale(s, s);
        Draw.round(g, -w / 2, -5, w, 18, Draw.alpha(0x101318, .75f * a)); g.fill(-w / 2 + 3, -2, -w / 2 + 5, 10, Draw.alpha(color, a)); if (a > .05f) g.drawCenteredString(f, text, 1, 0, Draw.alpha(color, a)); g.pose().popMatrix();
    }
}
