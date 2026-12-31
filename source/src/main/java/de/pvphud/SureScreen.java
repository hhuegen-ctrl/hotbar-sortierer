package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
/** Sicherheitsfrage vor Dingen, die man nicht zurücknehmen kann. */
class SureScreen extends Panel {
    final String[] lines; final String yes; final Runnable run; private final long at = System.currentTimeMillis();
    SureScreen(Screen p, String title, String yes, Runnable run, String... lines) { super(p, title, 260, 74 + lines.length * 13); this.lines = lines; this.yes = yes; this.run = run; }
    @Override protected void init() {
        place(); addRenderableWidget(new Ui.Button(px + 12, py + ph - 28, 113, 18, yes, () -> { if (System.currentTimeMillis() - at < 400) return; run.run(); if (minecraft.screen == this) onClose(); }).danger());
        addRenderableWidget(new Ui.Button(px + pw - 125, py + ph - 28, 113, 18, "Abbrechen", this::onClose));
    }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); for (int i = 0; i < lines.length; i++) g.drawString(font, font.plainSubstrByWidth(lines[i], pw - 24), px + 12, py + 32 + i * 13, i == 0 ? Draw.TEXT : 0xFFC5CBD3, false); }
}
