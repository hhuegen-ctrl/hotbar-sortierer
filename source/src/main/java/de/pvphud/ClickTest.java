package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import java.util.Locale;
/** Klick-Test: Wie viele Klicks pro Sekunde schafft man selbst? */
class ClickTest extends Panel {
    static int sec = 5; int clicks; private long start; float last = -1; private boolean record;
    ClickTest(Screen p) { super(p, "Klick-Test", 300, 210); }
    private int ax() { return px + 12; } private int ay() { return py + 50; } private int aw() { return pw - 24; } private int ah() { return ph - 84; }
    @Override protected void init() { ph = Math.min(210, height - 4); place(); int[] s = {5, 10, 30}; for (int i = 0; i < 3; i++) { int k = s[i]; var b = new Ui.Button(px + 12 + i * 52, py + 28, 48, 16, k + " Sek", () -> { sec = k; start = 0; clicks = 0; last = -1; rebuildWidgets(); }); addRenderableWidget(k == sec ? b.accent() : b); } addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 26, 100, 18, "Zurück", this::onClose)); }
    boolean running() { return start != 0 && Util.getMillis() - start < sec * 1000L; }
    private void finish() { if (start == 0 || running()) return; last = clicks / (float) sec; start = 0; Config c = Config.get(); record = last > c.cpsBest; if (record) { c.cpsBest = last; Config.save(); } }
    void press() { finish(); if (start == 0) { if (last >= 0 && Util.getMillis() - ended < 800) return; start = Util.getMillis(); clicks = 0; last = -1; } clicks++; ended = start + sec * 1000L; } private long ended;
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { if (e.x() >= ax() && e.x() < ax() + aw() && e.y() >= ay() && e.y() < ay() + ah()) { press(); return true; } return super.mouseClicked(e, d); }
    static String nice(float f) { return String.format(Locale.GERMANY, "%.1f", f); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); finish(); String b = "Rekord: " + nice(Config.get().cpsBest); g.drawString(font, b, px + pw - 12 - font.width(b), py + 32, 0xFFFFD54F, false); Draw.grad(g, ax(), ay(), aw(), ah(), Draw.alpha(Draw.ACCENT, .35f), Draw.alpha(Draw.ACCENT2, .35f)); int cx = px + pw / 2, cy = ay() + ah() / 2; String s = running() ? String.valueOf(clicks) : last >= 0 ? nice(last) : "Klick hier!"; g.pose().pushMatrix(); g.pose().translate(cx, cy - 14); g.pose().scale(3, 3); g.drawCenteredString(font, s, 0, -4, 0xFFFFFFFF); g.pose().popMatrix();
        if (running()) { float left = Math.max(0, sec - (Util.getMillis() - start) / 1000f); g.drawCenteredString(font, "noch " + nice(left) + " Sekunden", cx, cy + 12, Draw.TEXT); Draw.round(g, ax() + 10, ay() + ah() - 12, aw() - 20, 5, 0x60000000); int w = Math.round((aw() - 20) * left / sec); if (w > 4) Draw.grad(g, ax() + 10, ay() + ah() - 12, w, 5, Draw.ACCENT, Draw.ACCENT2); } else if (last >= 0) { g.drawCenteredString(font, "Klicks pro Sekunde", cx, cy + 12, Draw.TEXT); g.drawCenteredString(font, record ? "Neuer Rekord!" : "Nochmal klicken zum Starten", cx, cy + 25, record ? 0xFFFFD54F : Draw.MUTED); } else g.drawCenteredString(font, "So schnell du kannst, " + sec + " Sekunden lang", cx, cy + 12, Draw.MUTED);
    }
}
