package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
class DroneScreen extends Panel {
    final String ip;
    DroneScreen(Screen p, String ip) { super(p, "Drohne hier erlauben?", 260, 122); this.ip = ip; }
    @Override protected void init() {
        place();
        addRenderableWidget(new Ui.Button(px + 12, py + ph - 28, 113, 18, "Ja, hier erlaubt", () -> { Config.get().droneServers.add(ip); Config.save(); onClose(); }));
        addRenderableWidget(new Ui.Button(px + pw - 125, py + ph - 28, 113, 18, "Abbrechen", this::onClose).accent());
    }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t);
        String[] s = {"Server: " + font.plainSubstrByWidth(ip, 190), Smp.DONUT.here() ? "DonutSMP verbietet Freecam ausdrücklich." : "Viele Server zählen eine freie Kamera als", Smp.DONUT.here() ? "Mit der Drohne kannst du gebannt werden." : "Cheat, dafür kann man gebannt werden.", Smp.DONUT.here() ? "Nur mit Erlaubnis vom Team einschalten!" : "Nur einschalten, wenn die Regeln es erlauben."};
        for (int i = 0; i < 4; i++) g.drawString(font, s[i], px + 12, py + 32 + i * 12, i == 0 ? Draw.ACCENT : 0xFFC5CBD3, false);
    }
}
