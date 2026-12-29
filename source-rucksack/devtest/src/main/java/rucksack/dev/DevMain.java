package rucksack.dev;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import rucksack.CoreMain;
import rucksack.launcher.StackSupport;

/** Nur fuer den Test: startet Kern und Stack-Teil direkt, ohne Updater. */
public class DevMain implements ModInitializer {
    @Override
    public void onInitialize() {
        StackSupport.init();
        rucksack.launcher.Backpack.init();
        CoreMain.init();
        ServerLifecycleEvents.SERVER_STARTED.register(SelfTest::run);
    }
}
