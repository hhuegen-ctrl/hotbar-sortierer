package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
abstract class Panel extends Screen {
    final Screen parent; int pw, ph, px, py; boolean solid; private long born;
    Panel(Screen parent, String t, int w, int h) { super(Component.literal(t)); this.parent = parent; pw = w; ph = h; }
    void place() { px = (width - pw) / 2; py = Math.max(2, (height - ph) / 2); }
    /** Springt beim Öffnen kurz auf. */
    private void push(GuiGraphics g) {
        if (born == 0) born = Util.getMillis(); float p = Config.get().anim ? Math.min(1, (Util.getMillis() - born) / 220f) - 1 : 0, s = 1; if (p < 0) s = 1 - .14f * (float) Math.pow(-p, 3) + .03f * (float) Math.sin(-p * Math.PI);
        g.pose().pushMatrix(); g.pose().translate(width / 2f, height / 2f); g.pose().scale(s, s); g.pose().translate(-width / 2f, -height / 2f);
    }
    @Override public final void renderBackground(GuiGraphics g, int mx, int my, float t) {
        Draw.light(true); Clicks.mx = mx; Clicks.my = my; if (solid) g.fill(0, 0, width, height, 0xFF0B0D12); g.fillGradient(0, 0, width, height, 0x78000000, Draw.alpha(Draw.mix(0xFF000000, Draw.ACCENT2, .22f), .62f)); Style.back(g, width, height); float ox = Config.get().anim ? (width / 2f - mx) * .03f : 0, oy = Config.get().anim ? (height / 2f - my) * .03f : 0; g.pose().pushMatrix(); g.pose().translate(ox, oy); Look.now().scene(g, -20, -20, width + 40, height + 40, .8f, 60); g.pose().popMatrix(); Style.fall(g, width, height); Waves.draw(g, width, height); Style.stars(g);
        push(g); paint(g, mx, my, t); g.pose().popMatrix(); Draw.light(false);
    }
    @Override public void render(GuiGraphics g, int mx, int my, float t) { Draw.light(true); push(g); super.render(g, mx, my, t); g.pose().popMatrix(); Draw.light(false); }
    void paint(GuiGraphics g, int mx, int my, float t) {
        Look.frame(g, px, py, pw, ph, 0); Draw.text(g, font, title.getString(), px + 12, py + 10); Draw.side(g, px + 12, py + 23, pw - 24, 1, Draw.alpha(Draw.ACCENT, .7f), Draw.alpha(Draw.ACCENT2, .1f));
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
