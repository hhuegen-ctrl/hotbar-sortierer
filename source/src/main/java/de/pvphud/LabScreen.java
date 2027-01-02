package de.pvphud;
/** Menü beim Testen einer Trap. */
class LabScreen extends Panel {
    LabScreen() { super(null, "Trap testen", 260, 176); }
    @Override protected void init() { place(); int x = px + 12, w = pw - 24; addRenderableWidget(new Ui.Button(x, py + 46, w, 20, "Testfigur hinstellen und auslösen", Lab::go).accent()); addRenderableWidget(new Ui.Button(x, py + 69, w, 20, "Selbst hineinlaufen (mit Totems)", Lab::self)); addRenderableWidget(new Ui.Button(x, py + 92, w, 20, "Neu aufbauen", () -> Lab.show(Lab.entry))); addRenderableWidget(new Ui.Button(x, py + 115, w / 2 - 2, 20, "Vorige Trap", () -> Lab.step(-1))); addRenderableWidget(new Ui.Button(x + w / 2 + 2, py + 115, w / 2 - 2, 20, "Nächste Trap", () -> Lab.step(1))); addRenderableWidget(new Ui.Button(x, py + ph - 32, w / 2 - 2, 20, "Andere aussuchen", () -> minecraft.setScreen(new CatalogScreen(this, 0, null)))); addRenderableWidget(new Ui.Button(x + w / 2 + 2, py + ph - 32, w / 2 - 2, 20, "Zur Lobby", Lab::leave).danger()); }
    @Override void paint(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); if (Lab.entry != null) g.drawString(font, font.plainSubstrByWidth(Lab.entry.name, pw - 24), px + 12, py + 31, Draw.SOFT, false); }
}
