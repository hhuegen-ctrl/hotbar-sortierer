package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
/** Ergebnis nach einer Runde in der Arena. */
class ArenaEnd extends Panel {
    private final Arena.View v;
    ArenaEnd(Arena.View v) { super(null, v.win() ? "Geschafft!" : "Nicht geschafft", 300, 220); this.v = v; }
    @Override protected void init() { place(); if (Replay.ready && v.mode().fight()) { addRenderableWidget(new Ui.Button(px + 12, py + ph - 72, 134, 18, "Wiederholung", () -> Arena.replay(1))); addRenderableWidget(new Ui.Button(px + 154, py + ph - 72, 134, 18, "In Zeitlupe", () -> Arena.replay(.35))); } addRenderableWidget(new Ui.Button(px + 12, py + ph - 48, pw - 24, 20, "Nochmal", () -> Arena.play(Arena.last)).accent()); addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 134, 18, "Etwas anderes", () -> minecraft.setScreen(new Lobby(null, false)))); addRenderableWidget(new Ui.Button(px + 154, py + ph - 24, 134, 18, "In der Lobby bleiben", this::onClose)); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); int c = v.win() ? 0xFF7BE38B : 0xFFFF6B6B; g.pose().pushMatrix(); g.pose().translate(px + pw / 2f, py + 34); float z = Math.min(1.5f, (pw - 24f) / font.width(v.hint())); g.pose().scale(z, z); g.drawCenteredString(font, v.hint(), 0, 0, c); g.pose().popMatrix(); long s = Math.max(0, v.end() - v.start()) / 1000; String[][] r = v.mode().fight() ? new String[][]{{"Besiegt von dir", v.kills() + ""}, {"Deine Treffer", v.hits() + ""}, {"Eingesteckt", v.taken() + ""}, {"Zeit", s / 60 + ":" + String.format("%02d", s % 60)}} : new String[][]{{"Punkte", v.score() + ""}, {"Treffer", v.hits() + ""}, {"Zeit", s / 60 + ":" + String.format("%02d", s % 60)}, {"Bestwert", Training.best(v.mode())}};
        for (int i = 0; i < 4; i++) { int x = px + 12 + i % 2 * 142, y = py + 58 + i / 2 * 40; Draw.round(g, x, y, 134, 34, 0x24FFFFFF); g.drawCenteredString(font, r[i][1], x + 67, y + 6, Draw.ACCENT); g.drawCenteredString(font, r[i][0], x + 67, y + 20, Draw.MUTED); }
    }
}
