package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
/** Anleitung zu einer Trap: Schritt für Schritt, mit Nachladen. */
class HowScreen extends Panel {
    private final Catalog.Entry e; private int off, total; HowScreen(Screen p, Catalog.Entry e) { super(p, "So geht's", 380, 250); this.e = e; }
    @Override protected void init() { pw = Math.min(380, width - 8); ph = Math.min(250, height - 4); place(); addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 130, 18, Plan.labels ? "Schilder in der Welt: an" : "Schilder in der Welt: aus", () -> { Plan.labels = !Plan.labels; rebuildWidgets(); })); addRenderableWidget(new Ui.Button(px + pw - 102, py + ph - 24, 90, 18, "Alles klar", this::onClose).accent()); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off = Mth.clamp(off - (int) Math.signum(v) * 14, 0, Math.max(0, total - ph + 76)); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); g.drawString(font, font.plainSubstrByWidth(e.name, pw - 24), px + 12, py + 28, Draw.ACCENT, false); int y0 = py + 42, y = y0 - off; g.enableScissor(px, y0, px + pw, py + ph - 30);
        for (int i = 0; i < e.steps.size(); i++) { String s = e.steps.get(i); boolean load = s.startsWith("Nachladen") || s.startsWith("Füllen") || s.startsWith("Wieder aufbauen"), back = s.contains("Backup"); var l = font.split(Component.literal(s), pw - 58); Draw.round(g, px + 12, y, pw - 24, l.size() * 10 + 7, load ? 0x307BE38B : back ? 0x30FFD75E : 0x18FFFFFF); Draw.center(g, font, "" + (i + 1), px + 23, y + 4, load ? Draw.GOOD : Draw.ACCENT); int q = y + 4; for (var z : l) { g.drawString(font, z, px + 36, q, Draw.TEXT, false); q += 10; } y += l.size() * 10 + 11; }
        g.disableScissor(); total = y + off - y0; int v = ph - 76; if (total > v) { int b = Math.max(12, v * v / total); g.fill(px + pw - 8, y0 + (v - b) * off / Math.max(1, total - v), px + pw - 6, y0 + (v - b) * off / Math.max(1, total - v) + b, Draw.alpha(Draw.ACCENT, .8f)); }
    }
}
