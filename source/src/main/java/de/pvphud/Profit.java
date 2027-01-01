package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
/** Was bringt eine Farm pro Stunde, und wann hat sie ihre Kosten wieder drin? */
class Profit extends Panel {
    private static String count = "", price = "", cost = ""; private static boolean stack;
    Profit(Screen p) { super(p, "Gewinn-Rechner", 300, 224); }
    @Override protected void init() {
        ph = java.lang.Math.min(224, height - 4); place(); box(30, "z. B. 1200", count, v -> count = v); box(54, "z. B. 15 oder 1,5k", price, v -> price = v); box(78, "leer = egal", cost, v -> cost = v);
        addRenderableWidget(new Ui.Button(px + 12, py + 102, pw - 24, 16, stack ? "Preis gilt für 64 Stück" : "Preis gilt für 1 Stück", () -> { stack = !stack; rebuildWidgets(); })); addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Zurück", this::onClose).accent());
    }
    private void box(int y, String hint, String v, java.util.function.Consumer<String> set) { EditBox b = new EditBox(font, px + 150, py + y, pw - 162, 18, Component.literal(hint)); b.setMaxLength(16); b.setValue(v); b.setHint(Component.literal(hint).withColor(0x6B7280)); b.setResponder(set); addRenderableWidget(b); }
    /** Gewinn pro Stunde; -1, wenn noch etwas fehlt. */
    static double hour(String n, String p, boolean st) { long a = PayScreen.money(n), b = PayScreen.money(p); return a < 0 || b < 0 ? -1 : (double) a * b / (st ? 64 : 1); }
    static String nice(double d) { String[] s = {"", " k", " Mio", " Mrd", " Bio"}; int i = 0; while (d >= 1000 && i < 4) { d /= 1000; i++; } return String.format(java.util.Locale.GERMANY, d >= 100 || i == 0 && d == Math.rint(d) ? "%.0f" : d >= 10 ? "%.1f" : "%.2f", d) + s[i] + " $"; }
    static String time(double h) { return h < 1 ? Math.max(1, Math.round(h * 60)) + " Minuten" : h < 48 ? String.format(java.util.Locale.GERMANY, "%.1f Stunden", h) : String.format(java.util.Locale.GERMANY, "%.1f Tage", h / 24); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); String[] l = {"Stück pro Stunde", "Preis", "Kosten der Farm"}; for (int i = 0; i < 3; i++) g.drawString(font, l[i], px + 14, py + 35 + i * 24, Draw.TEXT, false); double h = hour(count, price, stack); int y = py + 126; Draw.round(g, px + 12, y, pw - 24, 68, 0x60000000); if (h < 0) { g.drawCenteredString(font, "Trag Stück und Preis ein", px + pw / 2, y + 30, Draw.MUTED); return; }
        String[] a = {"Pro Stunde", "Pro Tag (24 Std)", "Pro Woche"}; double[] v = {h, h * 24, h * 168}; for (int i = 0; i < 3; i++) { g.drawString(font, a[i], px + 20, y + 7 + i * 14, 0xFFC5CBD3, false); String s = nice(v[i]); g.drawString(font, s, px + pw - 20 - font.width(s), y + 7 + i * 14, 0xFF7BE38B, false); } long c = PayScreen.money(cost); g.drawString(font, c > 0 && h > 0 ? "Kosten wieder drin nach " + time(c / h) : "Kosten eintragen: wann lohnt es sich?", px + 20, y + 53, c > 0 ? 0xFFFFD54F : Draw.MUTED, false);
    }
}
