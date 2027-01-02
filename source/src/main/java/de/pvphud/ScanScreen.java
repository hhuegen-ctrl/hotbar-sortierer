package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
/** Ergebnis vom Scan: gute Plätze und die beste Trap für jeden. */
class ScanScreen extends Panel {
    private int off; ScanScreen() { super(null, "Bereich gescannt", 400, 262); } private int rows() { return Math.max(1, (ph - 72) / 29); }
    private static final String[] DIR = {"südlich", "südwestlich", "westlich", "nordwestlich", "nördlich", "nordöstlich", "östlich", "südöstlich"};
    private String where(Catalog.Spot s) { double dx = s.a().at().getX() + s.a().w() / 2. - minecraft.player.getX(), dz = s.a().at().getZ() + s.a().d() / 2. - minecraft.player.getZ(); return s.dist() < 4 ? "direkt bei dir" : s.dist() + " m " + DIR[Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8)]; }
    @Override protected void init() {
        ph = Math.min(262, height - 4); place(); var l = Catalog.spots; off = Mth.clamp(off, 0, Math.max(0, l.size() - rows())); for (int i = 0; i < rows() && i + off < l.size(); i++) { var s = l.get(i + off); int y = py + 44 + i * 29; addRenderableWidget(new Ui.Button(px + pw - 146, y + 5, 62, 17, "Zeigen", () -> { Catalog.area = s.a(); Catalog.put(s.best().e(), s.a()); minecraft.setScreen(null); PvpMod.msg("Taste " + PvpMod.name(PvpMod.PLAN) + ": drehen, schieben, Material"); }).accent()); addRenderableWidget(new Ui.Button(px + pw - 80, y + 5, 62, 17, "Andere", () -> { Catalog.area = s.a(); minecraft.setScreen(new CatalogScreen(this, 0, null)); })); }
        addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 110, 18, "Nochmal scannen", () -> Catalog.startScan(minecraft))); addRenderableWidget(new Ui.Button(px + pw - 92, py + ph - 24, 80, 18, "Fertig", this::onClose).accent());
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off = Mth.clamp(off - (int) Math.signum(v), 0, Math.max(0, Catalog.spots.size() - rows())); rebuildWidgets(); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); var l = Catalog.spots; g.drawString(font, l.isEmpty() ? "Hier ist kein ebener Platz. Geh ein Stück weiter." : l.size() + " gute Plätze im Umkreis von 50 Blöcken. Sie leuchten eine Minute.", px + 12, py + 29, Draw.SOFT, false); for (int i = 0; i < rows() && i + off < l.size(); i++) { var s = l.get(i + off); int y = py + 44 + i * 29; Draw.round(g, px + 12, y, pw - 24, 27, i + off == 0 ? Draw.alpha(Draw.GOOD, .2f) : 0x18FFFFFF); g.drawString(font, font.plainSubstrByWidth((i + off + 1) + ". " + s.best().e().name, pw - 180), px + 18, y + 4, Draw.TEXT, false); g.drawString(font, font.plainSubstrByWidth(s.a().w() + "x" + s.a().d() + ", " + where(s) + ", " + s.best().why(), pw - 180), px + 18, y + 15, Draw.MUTED, false); } }
}
