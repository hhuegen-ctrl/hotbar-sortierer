package rucksack.launcher.api;

/** Wird von jedem Slot umgesetzt, damit der Kern die Hoehe der Hotbar im Inventar-Fenster verschieben kann. */
public interface SlotOps {
    void ruckSetX(int x);

    void ruckSetY(int y);
}
