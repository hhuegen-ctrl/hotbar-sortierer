package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
abstract class Panel extends Screen {
    final Screen parent; int pw, ph, px, py; private long born;
    Panel(Screen parent, String t, int w, int h) { super(Component.literal(t)); this.parent = parent; pw = w; ph = h; }
    void place() { px = (width - pw) / 2; py = Math.max(2, (height - ph) / 2); }
    /** Springt beim Öffnen kurz auf. */
    private void push(GuiGraphics g) {
        if (born == 0) born = Util.getMillis(); float p = Config.get().anim ? Math.min(1, (Util.getMillis() - born) / 220f) - 1 : 0, s = 1; if (p < 0) s = 1 - .14f * (float) Math.pow(-p, 3) + .03f * (float) Math.sin(-p * Math.PI);
        g.pose().pushMatrix(); g.pose().translate(width / 2f, height / 2f); g.pose().scale(s, s); g.pose().translate(-width / 2f, -height / 2f);
    }
    @Override public final void renderBackground(GuiGraphics g, int mx, int my, float t) {
        Draw.tick(); g.fillGradient(0, 0, width, height, 0x78000000, Draw.alpha(Draw.mix(0xFF000000, Draw.ACCENT2, .22f), .62f)); Look.now().scene(g, 0, 0, width, height, .8f, 60);
        push(g); paint(g, mx, my, t); g.pose().popMatrix();
    }
    @Override public void render(GuiGraphics g, int mx, int my, float t) { push(g); super.render(g, mx, my, t); g.pose().popMatrix(); }
    void paint(GuiGraphics g, int mx, int my, float t) {
        Look.frame(g, px, py, pw, ph, 0); Draw.text(g, font, title.getString(), px + 12, py + 10); Draw.side(g, px + 12, py + 23, pw - 24, 1, Draw.alpha(Draw.ACCENT, .7f), Draw.alpha(Draw.ACCENT2, .1f));
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
