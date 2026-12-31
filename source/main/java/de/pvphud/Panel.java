package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
abstract class Panel extends Screen {
    final Screen parent; int pw, ph, px, py;
    Panel(Screen parent, String t, int w, int h) { super(Component.literal(t)); this.parent = parent; pw = w; ph = h; }
    void place() { px = (width - pw) / 2; py = Math.max(2, (height - ph) / 2); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
        g.fill(0, 0, width, height, 0x50000000);
        Draw.round(g, px, py, pw, ph, 0xF0151920);
        g.drawString(font, title, px + 12, py + 10, Draw.TEXT, false); g.fill(px + 12, py + 23, px + pw - 12, py + 24, Draw.LINE);
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
