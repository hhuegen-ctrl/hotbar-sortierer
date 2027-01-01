package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
/** Fragt auf fremden Servern nach der Erlaubnis. Gespeichert wird nur die Antwort des Spielers. */
class CamAllow extends Panel {
    private final String ip; private final boolean donut;
    CamAllow(Screen p, String ip) { super(p, "Kameras hier einschalten?", 290, 136); this.ip = ip; donut = Smp.DONUT.here(); }
    @Override protected void init() { place(); addRenderableWidget(new Ui.Button(px + 12, py + ph - 28, 140, 18, donut ? "Das Team hat Ja gesagt" : "Ja, hier erlaubt", () -> { Config.get().camServers.add(ip); Config.save(); onClose(); })); addRenderableWidget(new Ui.Button(px + pw - 118, py + ph - 28, 106, 18, "Aus lassen", this::onClose).accent()); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); String[] s = donut ? new String[]{"DonutSMP", "In den Regeln steht „No Freecam“. Ob feste Kameras", "dazu zählen, entscheidet nur das Team. Schalte sie", "erst ein, wenn es dir das erlaubt hat.", "Ohne Erlaubnis kannst du gebannt werden."} : new String[]{"Server: " + font.plainSubstrByWidth(ip, 200), "Manche Server zählen Kameras als Cheat,", "dafür kann man gebannt werden.", "Schalte sie nur ein, wenn die Regeln es erlauben."}; for (int i = 0; i < s.length; i++) g.drawString(font, s[i], px + 12, py + 32 + i * 13, i == 0 ? Draw.ACCENT : 0xFFC5CBD3, false); }
}
