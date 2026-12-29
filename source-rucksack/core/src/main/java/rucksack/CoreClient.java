package rucksack;

import rucksack.launcher.api.Hooks;

/** Client-Teil des Kerns. */
public final class CoreClient {
    private CoreClient() {
    }

    public static void init() {
        if (CoreMain.oldLauncher()) {
            return;
        }
        Hooks.client = new ClientUi();
    }
}
