package rucksack.launcher.api;

import net.minecraft.client.gui.widget.ButtonWidget;

/** Wird vom Inventar-Bildschirm umgesetzt, damit der Kern an geschuetzte Werte kommt. */
public interface ScreenOps {
    int ruckX();

    int ruckY();

    void ruckSetSize(int width, int height);

    void ruckAddButton(ButtonWidget button);

    void ruckReinit();
}
