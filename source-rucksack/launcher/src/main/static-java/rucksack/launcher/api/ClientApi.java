package rucksack.launcher.api;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Haken im Inventar-Bildschirm; die Arbeit macht der austauschbare Kern. */
public interface ClientApi {
    void initHead(AbstractContainerScreen<?> screen);

    void initTail(AbstractContainerScreen<?> screen);

    void beforeRender(AbstractContainerScreen<?> screen);

    void drawBackground(AbstractContainerScreen<?> screen, GuiGraphicsExtractor ctx);

    /** Um wie viele Pixel der normale Inhalt des Inventars nach rechts rutscht (Platz fuer linke Rucksack-Spalten). */
    int shiftX(AbstractContainerScreen<?> screen);
}
