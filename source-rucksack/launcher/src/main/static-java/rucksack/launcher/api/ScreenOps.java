package rucksack.launcher.api;

import net.minecraft.client.gui.components.Button;

/** Wird vom Inventar-Bildschirm umgesetzt, damit der Kern an geschuetzte Werte kommt. */
public interface ScreenOps {
    int ruckX();

    int ruckY();

    void ruckSetSize(int width, int height);

    void ruckAddButton(Button button);

    void ruckReinit();
}
