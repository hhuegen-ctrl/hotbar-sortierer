package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.*;
class DuelScreen extends Panel {
    private static final int ROWS = 6; String who = Fight.last, info = ""; private int off;
    DuelScreen(Screen p) { super(p, "Duell-Tagebuch", 320, 246); }
    @Override protected void init() {
        ph = Math.min(246, height - 4); place(); EditBox b = new EditBox(font, px + 12, py + 30, 140, 18, Component.literal("Gegner")); b.setMaxLength(17); b.setValue(who); b.setHint(Component.literal("Name vom Gegner").withColor(0x6B7280)); b.setResponder(s -> who = s); addRenderableWidget(b); setInitialFocus(b);
        addRenderableWidget(new Ui.Button(px + 158, py + 30, 72, 18, "Gewonnen", () -> put(true)).accent()); addRenderableWidget(new Ui.Button(px + 236, py + 30, 72, 18, "Verloren", () -> put(false)).danger());
        addRenderableWidget(new Ui.Button(px + 12, py + ph - 25, 128, 18, "Letztes löschen", () -> { Duels.undo(); info = "Letzter Eintrag gelöscht"; })); addRenderableWidget(new Ui.Button(px + pw - 112, py + ph - 25, 100, 18, "Zurück", this::onClose).accent());
    }
    void put(boolean win) { String e = Duels.add(who.strip(), win); info = e != null ? e : who.strip() + (win ? ": Sieg eingetragen!" : ": Niederlage eingetragen"); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off -= (int) Math.signum(v); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); var s = Duels.total(); g.drawString(font, info.isEmpty() ? Config.get().duelAuto ? "Wird automatisch eingetragen, geht auch von Hand." : "Der Name kommt von deinem letzten Gegner." : info, px + 12, py + 52, info.isEmpty() ? Draw.MUTED : 0xFFC5CBD3, false);
        String[] a = {s.win() + " : " + s.loss(), s.all() == 0 ? "–" : s.percent() + " %", String.valueOf(Duels.streak())}, b = {"Siege : Verloren", "Gewonnen", "Siege in Folge"}; for (int i = 0; i < 3; i++) { int x = px + 12 + i * 100; Draw.round(g, x, py + 65, 96, 30, 0x24FFFFFF); g.drawCenteredString(font, a[i], x + 48, py + 69, Draw.ACCENT); g.drawCenteredString(font, b[i], x + 48, py + 82, Draw.MUTED); }
        var best = Duels.extreme(true); var bad = Duels.extreme(false); g.drawString(font, font.plainSubstrByWidth(best == null ? "Ab 3 Duellen gegen jemanden siehst du, gegen wen du stark bist." : "Stark gegen: " + best.who() + " (" + best.percent() + " %)" + (bad.who().equals(best.who()) ? "" : "   Üben gegen: " + bad.who() + " (" + bad.percent() + " %)"), pw - 24), px + 12, py + 100, 0xFFC5CBD3, false);
        List<Duels.Score> l = Duels.scores(); int n = Math.min(ROWS, (ph - 142) / 16); off = Mth.clamp(off, 0, Math.max(0, l.size() - n)); if (l.isEmpty()) g.drawCenteredString(font, "Noch keine Duelle eingetragen", px + pw / 2, py + 150, Draw.MUTED);
        for (int i = 0; i < n && i + off < l.size(); i++) { var d = l.get(i + off); int y = py + 114 + i * 16; Draw.round(g, px + 12, y, pw - 24, 14, 0x18FFFFFF); g.drawString(font, d.who(), px + 18, y + 3, Draw.TEXT, false); String r = d.win() + " : " + d.loss(); g.drawString(font, r, px + 176 - font.width(r), y + 3, 0xFFC5CBD3, false); int w = 90; g.fill(px + 186, y + 5, px + 186 + w, y + 9, 0xFF7A2E33); Draw.side(g, px + 186, y + 5, w * d.percent() / 100, 4, Draw.ACCENT, Draw.ACCENT2); g.drawString(font, d.percent() + " %", px + 281, y + 3, Draw.MUTED, false); }
    }
}
