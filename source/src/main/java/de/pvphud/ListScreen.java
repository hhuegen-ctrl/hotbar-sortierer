package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Mth;
import java.util.List;
class ListScreen extends Panel {
    static final int ROWS = 6; int off;
    ListScreen(Screen p) { super(p, "Waypoints", 300, 234); }
    @Override protected void init() {
        place(); List<Waypoint> l = Waypoints.all(); off = Mth.clamp(off, 0, Math.max(0, l.size() - ROWS));
        for (int i = 0; i < ROWS && i + off < l.size(); i++) {
            Waypoint w = l.get(i + off); int y = py + 62 + i * 23;
            addRenderableWidget(new Ui.Button(px + pw - 126, y + 2, 52, 16, w.visible ? "Sichtbar" : "Aus", () -> { w.visible = !w.visible; Waypoints.save(); rebuildWidgets(); }));
            addRenderableWidget(new Ui.Button(px + pw - 70, y + 2, 58, 16, "Bearbeiten", () -> minecraft.setScreen(new EditScreen(this, w, false))));
        }
        for (int i = 0; i < 3; i++) { int k = i, x = px + 12 + i * 94;
            addRenderableWidget(new Ui.Button(x, py + 40, 16, 16, "–", () -> Waypoint.step(k, -1))); addRenderableWidget(new Ui.Button(x + 72, py + 40, 16, 16, "+", () -> Waypoint.step(k, 1))); }
        addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 26, 100, 18, "Zurück", this::onClose));
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off -= (int) Math.signum(v); rebuildWidgets(); return true; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
        super.renderBackground(g, mx, my, t);
        for (int i = 0; i < 3; i++) { int x = px + 12 + i * 94 + 44, r = Config.get().ranges[i]; g.drawCenteredString(font, Waypoint.CATS[i], x, py + 29, 0xFF000000 | Waypoint.CAT_COLORS[i]); g.drawCenteredString(font, r <= 0 ? "immer" : "bis " + r + " m", x, py + 44, Draw.TEXT); }
        List<Waypoint> l = Waypoints.all();
        if (l.isEmpty()) { g.drawCenteredString(font, "Noch keine Waypoints. Drücke im Spiel " + PvpMod.name(PvpMod.MARK) + ".", width / 2, py + 120, Draw.MUTED); return; }
        String here = Waypoints.dim();
        for (int i = 0; i < ROWS && i + off < l.size(); i++) {
            Waypoint w = l.get(i + off); int y = py + 62 + i * 23; Draw.round(g, px + 8, y, pw - 16, 20, 0x0CFFFFFF);
            g.fill(px + 13, y + 4, px + 15, y + 16, 0xFF000000 | w.color);
            g.drawString(font, font.plainSubstrByWidth(w.name, 135), px + 20, y + 2, w.visible ? Draw.TEXT : 0xFF6B7280, false);
            String d = Waypoint.CATS[w.cat()] + " • " + (w.dim.equals(here) ? w.x1 + " / " + w.y1 + " / " + w.z1 : switch (w.dim) { case "minecraft:overworld" -> "Oberwelt"; case "minecraft:the_nether" -> "Nether"; case "minecraft:the_end" -> "End"; default -> w.dim; });
            g.drawString(font, font.plainSubstrByWidth(d, 135), px + 20, y + 11, Draw.MUTED, false);
        }
        if (l.size() > ROWS) { String s = (off + 1) + "–" + Math.min(l.size(), off + ROWS) + " von " + l.size(); g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, Draw.MUTED, false); }
    }
}
