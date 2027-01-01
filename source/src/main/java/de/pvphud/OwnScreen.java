package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;
/** Eigenes Design mischen. Das Fenster selbst zeigt sofort, wie es aussieht. */
class OwnScreen extends Panel {
    static final String[] FX = {"Staub", "Leuchtgitter", "Funken", "Portal", "Schnee", "Glitzer", "Zeichenregen", "Konfetti", "Weltraum", "Blasen", "Blüten", "Halloween", "Lichterkette", "Retro", "Goldregen"}, ROW = {"Farbe 1", "Farbe 2", "Hintergrund"}; private int drag = -1;
    OwnScreen(Screen p) { super(p, "Eigenes Design", 300, 218); Look.set(Look.OWN); Config.get().color = -1; Look.rebuild(Config.get()); }
    @Override protected void init() {
        place(); Config c = Config.get(); int y = py + 142;
        addRenderableWidget(new Ui.Button(px + 12, y, 135, 18, "Bewegung: " + FX[c.ownFx], () -> { c.ownFx = (c.ownFx + 1) % FX.length; changed(); rebuildWidgets(); })); addRenderableWidget(new Ui.Button(px + 153, y, 135, 18, "Musik: " + Music.NAMES[c.ownTrack + 2], () -> { c.ownTrack = (c.ownTrack + 1) % Music.TRACKS.length; changed(); rebuildWidgets(); }));
        addRenderableWidget(new Ui.Button(px + 12, y + 22, 135, 18, "Zufall", () -> { var r = new java.util.Random(); for (int i = 0; i < 3; i++) { c.own[i * 2] = r.nextInt(360); c.own[i * 2 + 1] = 45 + r.nextInt(50); } c.ownFx = r.nextInt(FX.length); changed(); rebuildWidgets(); }));
        addRenderableWidget(new Ui.Button(px + 153, y + 22, 135, 18, "Fertig", this::onClose).accent());
    }
    private void changed() { Look.rebuild(Config.get()); Config.save(); }
    private int y(int i) { return py + 44 + i * 33; } private int w(int i) { return i % 2 == 0 ? 176 : 92; } private int x(int i) { return i % 2 == 0 ? px + 12 : px + 196; }
    private boolean set(double mx) { Config c = Config.get(); int max = drag % 2 == 0 ? 359 : 100; c.own[drag] = Mth.clamp((int) Math.round((mx - x(drag)) / (w(drag) - 1) * max), 0, max); Look.rebuild(c); return true; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { for (int i = 0; i < 6; i++) if (e.x() >= x(i) && e.x() < x(i) + w(i) && e.y() >= y(i / 2) && e.y() < y(i / 2) + 14) { drag = i; return set(e.x()); } return super.mouseClicked(e, d); }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) { return drag >= 0 ? set(e.x()) : super.mouseDragged(e, a, b); }
    @Override public boolean mouseReleased(MouseButtonEvent e) { if (drag >= 0) { drag = -1; changed(); } return super.mouseReleased(e); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); int[] o = Config.get().own; for (int i = 0; i < 6; i++) { int x = x(i), y = y(i / 2), w = w(i); g.drawString(font, i % 2 == 0 ? ROW[i / 2] : "Kraft", x, y - 11, Draw.SOFT, false); g.fill(x - 1, y - 1, x + w + 1, y + 15, 0xFF101318);
            if (i % 2 == 0) for (int k = 0; k < 6; k++) Draw.side(g, x + w * k / 6, y, w * (k + 1) / 6 - w * k / 6, 14, 0xFF000000 | Mth.hsvToRgb(k / 6f, 1, 1), 0xFF000000 | Mth.hsvToRgb((k + 1) / 6f % 1, 1, 1)); else Draw.side(g, x, y, w, 14, 0xFFFFFFFF, 0xFF000000 | Mth.hsvToRgb(o[i - 1] / 360f, 1, 1));
            int k = x + Math.round((w - 1) * o[i] / (i % 2 == 0 ? 359f : 100f)); g.fill(k - 2, y - 2, k + 3, y + 16, 0xFF101318); g.fill(k - 1, y - 1, k + 2, y + 15, 0xFFFFFFFF); }
        Draw.center(g, font, "Ziehen zum Mischen, du siehst es sofort", px + pw / 2, py + ph - 14, Draw.MUTED);
    }
}
