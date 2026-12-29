package rucksack.launcher.api;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;

/** Haken im Inventar-Bildschirm; die Arbeit macht der austauschbare Kern. */
public interface ClientApi {
    void initHead(HandledScreen<?> screen);

    void initTail(HandledScreen<?> screen);

    void beforeRender(HandledScreen<?> screen);

    void drawBackground(HandledScreen<?> screen, DrawContext ctx);

    /** Um wie viele Pixel der normale Inhalt des Inventars nach rechts rutscht (Platz fuer linke Rucksack-Spalten). */
    int shiftX(HandledScreen<?> screen);
}
