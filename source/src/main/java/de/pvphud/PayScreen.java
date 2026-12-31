package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.*;
/** Geld schicken: Spieler, Betrag und danach eine Sicherheitsfrage mit der ausgeschriebenen Zahl. */
class PayScreen extends Panel {
    final Smp smp; final List<String> tips; String who = "", sum = "", info = "An wen und wie viel?";
    PayScreen(Screen p, Smp s, List<String> tips) { super(p, "Geld schicken", 260, tips.isEmpty() ? 122 : tips.size() > 3 ? 166 : 144); smp = s; this.tips = tips; }
    private static final Pattern SUM = Pattern.compile("(\\d{1,13})(?:[.,](\\d{1,2}))?([kmb])?");
    /** Wandelt „10k“ oder „1,5m“ in eine ganze Zahl um, sonst -1. „1.000“ ist absichtlich ungültig, weil der Server daraus 1 machen könnte. */
    static long money(String s) {
        Matcher m = SUM.matcher(s.toLowerCase(Locale.ROOT).replace("$", "").replace(" ", "")); if (!m.matches() || m.group(2) != null && m.group(3) == null) return -1;
        long f = m.group(3) == null ? 1 : switch (m.group(3)) { case "k" -> 1_000L; case "m" -> 1_000_000L; default -> 1_000_000_000L; };
        BigDecimal d = new BigDecimal(m.group(1) + (m.group(2) == null ? "" : "." + m.group(2))).multiply(BigDecimal.valueOf(f)); return d.signum() <= 0 || d.compareTo(BigDecimal.valueOf(1_000_000_000_000L)) > 0 ? -1 : d.longValue();
    }
    static String nice(long l) { return String.format(Locale.GERMANY, "%,d $", l); }
    @Override protected void init() {
        place(); box(px + 12, 138, 17, "Spielername", who, v -> who = v); box(px + 156, 92, 16, "z. B. 10k", sum, v -> sum = v);
        for (int i = 0; i < Math.min(6, tips.size()); i++) { String t = tips.get(i); addRenderableWidget(new Ui.Button(px + 12 + i % 3 * 80, py + 72 + i / 3 * 21, 76, 18, t, () -> { who = t; rebuildWidgets(); })); }
        addRenderableWidget(new Ui.Button(px + 12, py + ph - 28, 113, 18, "Weiter", this::next).accent()); addRenderableWidget(new Ui.Button(px + pw - 125, py + ph - 28, 113, 18, "Zurück", this::onClose));
    }
    private void box(int x, int w, int max, String hint, String v, java.util.function.Consumer<String> set) { EditBox b = new EditBox(font, x, py + 46, w, 18, Component.literal(hint)); b.setMaxLength(max); b.setValue(v); b.setHint(Component.literal(hint).withColor(0x6B7280)); b.setResponder(set); addRenderableWidget(b); }
    void rebuild() { rebuildWidgets(); }
    void next() {
        String n = who.strip(); long l = money(sum); if (!n.matches("[.A-Za-z0-9_]{1,17}")) { info = "Schreib einen Spielernamen hinein."; return; } if (l < 0) { info = "Betrag so schreiben: 5000, 10k oder 1,5m"; return; }
        minecraft.setScreen(new SureScreen(parent, "Wirklich schicken?", "Ja, schicken", () -> smp.run("pay " + n + " " + l), nice(l), "gehen an " + n + ".", "Das kannst du nicht zurückholen."));
    }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); g.drawString(font, info, px + 12, py + 31, 0xFFC5CBD3, false); }
}
