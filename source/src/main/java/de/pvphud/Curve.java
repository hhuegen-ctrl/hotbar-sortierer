package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
/** Wirst du über die Wochen besser? Dazu das Wochenziel. */
class Curve extends Panel {
    private static final int N = 8, GOALS[] = {0, 5, 10, 20, 30, 50, 100};
    Curve(Screen p) { super(p, "Deine Kurve", 340, 240); }
    static void goal() { Config c = Config.get(); int i = 0; while (i < GOALS.length - 1 && GOALS[i] < c.weekGoal) i++; c.weekGoal = GOALS[(i + 1) % GOALS.length]; Config.save(); }
    static String goalText() { int g = Config.get().weekGoal; return g == 0 ? "AUS" : g + " Siege"; }
    @Override protected void init() { ph = Math.min(240, height - 4); place(); addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 150, 18, "Wochenziel: " + goalText(), () -> { goal(); rebuildWidgets(); })); addRenderableWidget(new Ui.Button(px + pw - 112, py + ph - 24, 100, 18, "Zurück", this::onClose).accent()); }
    static String verdict() { int[] a = Duels.week(0), b = Duels.week(1); int n = a[0] + a[1], m = b[0] + b[1]; if (n == 0) return "Diese Woche noch keine Duelle."; int p = Math.round(100f * a[0] / n); if (m == 0) return "Diese Woche gewinnst du " + p + " % deiner Duelle."; int q = Math.round(100f * b[0] / m), d = p - q; return d > 0 ? "Du bist " + d + " Prozentpunkte besser als letzte Woche!" : d < 0 ? "Letzte Woche lief es " + -d + " Prozentpunkte besser. Dranbleiben!" : "Genau so stark wie letzte Woche."; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); g.drawString(font, verdict(), px + 12, py + 30, 0xFFC5CBD3, false); int x0 = px + 40, y0 = py + 48, w = pw - 56, h = ph - 132, step = w / N; for (int k = 0; k <= 4; k++) { int y = y0 + h - h * k / 4; g.fill(x0, y, x0 + w, y + 1, 0x22FFFFFF); String s = k * 25 + " %"; g.drawString(font, s, x0 - 5 - font.width(s), y - 4, Draw.MUTED, false); }
        int lx = 0, ly = 0; boolean has = false; var f = DateTimeFormatter.ofPattern("dd.MM."); var mo = LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        for (int i = 0; i < N; i++) { int b = N - 1 - i; int[] d = Duels.week(b); int n = d[0] + d[1], x = x0 + step * i + step / 2; String s = b == 0 ? "jetzt" : f.format(mo.minusWeeks(b)); g.drawCenteredString(font, s, x, y0 + h + 5, b == 0 ? Draw.ACCENT : Draw.MUTED); if (n == 0) continue; int y = y0 + h - Math.round(h * (float) d[0] / n); g.fillGradient(x - 9, y, x + 9, y0 + h, Draw.alpha(Draw.ACCENT, .45f), Draw.alpha(Draw.ACCENT2, .08f)); if (has) line(g, lx, ly, x, y); has = true; lx = x; ly = y; Draw.round(g, x - 3, y - 3, 6, 6, 0xFFFFFFFF); g.drawCenteredString(font, n + "x", x, y0 + h + 15, 0xFFC5CBD3); }
        int goal = Config.get().weekGoal, won = Duels.week(0)[0], y = py + ph - 46; if (goal > 0) { Draw.round(g, px + 12, y, pw - 24, 14, 0xFF2A303A); int k = Math.min(pw - 24, (pw - 24) * won / goal); if (k > 4) Draw.grad(g, px + 12, y, k, 14, Draw.dark(), Draw.dark2()); g.drawCenteredString(font, won >= goal ? "Wochenziel geschafft: " + won + " Siege!" : won + " von " + goal + " Siegen diese Woche", px + pw / 2, y + 3, 0xFFFFFFFF); } else g.drawCenteredString(font, "Stell dir unten ein Wochenziel ein", px + pw / 2, y + 3, Draw.MUTED);
    }
    private static void line(GuiGraphics g, int ax, int ay, int bx, int by) { int n = Math.max(Math.abs(bx - ax), Math.abs(by - ay)); for (int i = 0; i <= n; i++) { int x = ax + (bx - ax) * i / Math.max(1, n), y = ay + (by - ay) * i / Math.max(1, n); g.fill(x, y, x + 2, y + 2, Draw.ACCENT); } }
}
