package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import java.util.*;
/** Der aufgestellte Plan: schieben, drehen, Ebene wählen und Material ansehen. */
class PlanScreen extends Panel {
    private List<Map.Entry<Item, int[]>> mat = List.of(); private int off; PlanScreen(Screen p) { super(p, "Bauplan", 392, 250); }
    private int rows() { return Math.max(1, (ph - 78) / 19); }
    private void push(boolean side, int k) { Direction d = minecraft.player.getDirection(); if (side) d = d.getClockWise(); Plan.move(d.getStepX() * k, 0, d.getStepZ() * k); }
    @Override protected void init() {
        ph = Math.min(250, height - 4); place(); if (Plan.cur == null) return; mat = new ArrayList<>(Plan.materials(minecraft).entrySet()); int x = px + 12, y = py + 48; b(x + 46, y, 42, "Vor", () -> push(false, 1)); b(x, y + 20, 42, "Links", () -> push(true, -1)); b(x + 92, y + 20, 42, "Rechts", () -> push(true, 1)); b(x + 46, y + 20, 42, "Zurück", () -> push(false, -1)); b(x, y, 42, "Hoch", () -> Plan.move(0, 1, 0)); b(x + 92, y, 42, "Runter", () -> Plan.move(0, -1, 0));
        b(x, y + 46, 65, "Drehen", () -> Plan.change(Plan.turn(Plan.cur))); b(x + 69, y + 46, 65, "Spiegeln", () -> Plan.change(Plan.flip(Plan.cur))); b(x, y + 82, 24, "–", () -> Plan.layer = Math.max(-1, Plan.layer - 1)); b(x + 27, y + 82, 80, Plan.layer < 0 ? "Alle Ebenen" : "Ebene " + (Plan.layer + 1) + "/" + Plan.cur.h(), () -> Plan.layer = -1); b(x + 110, y + 82, 24, "+", () -> Plan.layer = Math.min(Plan.cur.h() - 1, Plan.layer + 1));
        if (Plan.canPaste()) addRenderableWidget(new Ui.Button(x, y + 106, 134, 18, "Sofort hinstellen", () -> { Plan.paste(); onClose(); }).accent()); var how = Catalog.named(Plan.cur.name()); boolean has = how != null && !how.steps.isEmpty(); addRenderableWidget(new Ui.Button(x, y + 128, has ? 65 : 134, 18, has ? "Kopieren" : "Einkaufsliste kopieren", this::copy)); if (has) addRenderableWidget(new Ui.Button(x + 69, y + 128, 65, 18, "So geht's", () -> minecraft.setScreen(new HowScreen(this, how))).accent()); addRenderableWidget(new Ui.Button(px + 12, py + ph - 26, 100, 18, "Plan ausblenden", () -> { Plan.hide(); onClose(); }).danger()); addRenderableWidget(new Ui.Button(px + 116, py + ph - 26, 100, 18, "Alle Pläne", () -> minecraft.setScreen(new CatalogScreen(this, 0, null)))); addRenderableWidget(new Ui.Button(px + pw - 92, py + ph - 26, 80, 18, "Fertig", this::onClose).accent());
    }
    private void b(int x, int y, int w, String s, Runnable r) { addRenderableWidget(new Ui.Button(x, y, w, 17, s, () -> { r.run(); rebuildWidgets(); })); }
    private void copy() { StringBuilder s = new StringBuilder("Material für " + Plan.cur.name() + ":\n"); for (var e : mat) s.append(e.getValue()[0]).append("x ").append(Lexicon.name(e.getKey())).append('\n'); minecraft.keyboardHandler.setClipboard(s.toString()); PvpMod.msg("Kopiert"); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off = Mth.clamp(off - (int) Math.signum(v), 0, Math.max(0, mat.size() - rows())); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); if (Plan.cur == null) return; int all = Math.max(1, Plan.total()), x = px + 160; g.drawString(font, font.plainSubstrByWidth(Plan.cur.name(), 142), px + 12, py + 30, Draw.ACCENT, false); g.drawString(font, "Nur diese Ebene zeigen", px + 12, py + 119, Draw.MUTED, false); String s = Plan.done() * 100 / all + " % fertig"; g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, Plan.todo() + Plan.wrong() + Plan.dig() == 0 ? Draw.GOOD : Draw.TEXT, false); g.drawString(font, "Material", x, py + 30, Draw.MUTED, false); String h = "fehlt   hast du"; g.drawString(font, h, px + pw - 14 - font.width(h), py + 30, Draw.MUTED, false);
        for (int i = 0; i < rows() && i + off < mat.size(); i++) { var e = mat.get(i + off); int y = py + 42 + i * 19, need = Math.max(0, e.getValue()[0] - e.getValue()[1]), have = e.getValue()[2]; Draw.round(g, x, y, pw - 172, 17, 0x18FFFFFF); g.renderItem(MenuScreen.stack(e.getKey()), x + 2, y); g.drawString(font, font.plainSubstrByWidth(Lexicon.name(e.getKey()), pw - 290), x + 22, y + 5, Draw.TEXT, false); String n = "" + need, v = "" + have; g.drawString(font, n, px + pw - 62 - font.width(n), y + 5, need == 0 ? Draw.GOOD : Draw.TEXT, false); g.drawString(font, v, px + pw - 20 - font.width(v), y + 5, have >= need ? Draw.GOOD : Draw.BAD, false); }
    }
}
