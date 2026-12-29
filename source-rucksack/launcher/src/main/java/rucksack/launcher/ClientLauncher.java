package rucksack.launcher;

import net.fabricmc.api.ClientModInitializer;

/** Startet den Client-Teil (Taste zum Oeffnen) aus dem geladenen Kern. */
public class ClientLauncher implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Updater u = Launcher.updater;
        if (u != null) {
            u.callClient();
        }
    }
}
