package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
/** Anzeigen mit der Maus verschieben und mit dem Mausrad vergrößern. */
class LayoutScreen extends Screen {
    final Screen parent; Layout sel, drag; double dx, dy;
    LayoutScreen(Screen p) { super(Component.literal("Anzeigen anpassen")); parent = p; sel = Config.get().hudPos; }
    private boolean fx() { return Config.get().effects; }
    @Override protected void init() {
        int x = width / 2, y = height / 2 + 14;
        addRenderableWidget(new Ui.Button(x - 108, y, 30, 18, "–", () -> sel.zoom(-1))); addRenderableWidget(new Ui.Button(x - 74, y, 30, 18, "+", () -> sel.zoom(1)));
        addRenderableWidget(new Ui.Button(x - 36, y, 76, 18, "Zurücksetzen", () -> { Config c = Config.get(); int h = sel == c.hudPos ? 0 : sel == c.fxPos ? 1 : sel == c.mapPos ? 3 : 2; c.mapPos = Config.mapDefault(); c.friendPos = Config.friendDefault(); c.hudPos = new Layout(0, 0); c.fxPos = new Layout(1, 0); sel = h == 0 ? c.hudPos : h == 1 ? c.fxPos : h == 3 ? c.mapPos : c.friendPos; }));
        addRenderableWidget(new Ui.Button(x + 48, y, 60, 18, "Fertig", this::onClose).accent());
    }
    private Layout at(double x, double y) { Config c = Config.get(); return c.map && c.mapPos.inside(x, y) ? c.mapPos : c.friends && c.friendPos.inside(x, y) ? c.friendPos : fx() && c.fxPos.inside(x, y) ? c.fxPos : c.hudPos.inside(x, y) ? c.hudPos : null; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) {
        if (super.mouseClicked(e, d)) return true;
        Layout l = at(e.x(), e.y()); if (l == null || e.button() != 0) return false;
        sel = drag = l; dx = e.x() - l.left(); dy = e.y() - l.top(); return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) { if (drag == null) return super.mouseDragged(e, a, b); drag.moveTo(e.x() - dx, e.y() - dy); return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { drag = null; return super.mouseReleased(e); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { Layout l = at(x, y); if (l != null) sel = l; sel.zoom((int) Math.signum(v)); return true; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
        g.fill(0, 0, width, height, 0x30000000); Config c = Config.get(); frame(g, c.hudPos); if (fx()) frame(g, c.fxPos); if (c.friends) frame(g, c.friendPos); if (c.map) frame(g, c.mapPos);
        int x = width / 2, y = height / 2 - 34; Look.frame(g, x - 120, y, 240, 74, 0);
        g.drawCenteredString(font, title, x, y + 8, Draw.TEXT);
        g.drawCenteredString(font, "Ziehen: verschieben  •  Mausrad: Größe", x, y + 21, 0xFFC5CBD3);
        g.drawCenteredString(font, (sel == c.hudPos ? "PvP-Anzeige: " : sel == c.fxPos ? "Effekte: " : sel == c.mapPos ? "Minimap: " : "Freunde: ") + Math.round(sel.scale * 100) + " %", x, y + 34, Draw.ACCENT);
    }
    private void frame(GuiGraphics g, Layout l) { g.renderOutline((int) l.left() - 2, (int) l.top() - 2, Math.round(l.w * l.s) + 4, Math.round(l.h * l.s) + 4, l == sel ? Draw.ACCENT : 0x90FFFFFF); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { Config.save(); minecraft.setScreen(parent); }
}
