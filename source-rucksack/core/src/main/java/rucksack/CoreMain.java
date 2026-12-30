package rucksack;

import rucksack.launcher.api.Hooks;

/** Austauschbarer Kern: der ganze Rucksack. Der feste Teil ruft nur ueber kleine Haken hierher. */
public final class CoreMain {
    private CoreMain() {
    }

    /** Ein alter fester Teil (Version 1.2.0) bringt den Rucksack selbst mit; dann nichts doppelt anmelden. */
    static boolean oldLauncher() {
        try {
            Class.forName("rucksack.launcher.Backpack", false, CoreMain.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static void init() {
        if (oldLauncher()) {
            System.out.println("[Rucksack Plus] Alter fester Teil erkannt, Kern macht nichts.");
            return;
        }
        Backpack.init();
        ModBlocks.init();
        ModEntities.init();
        ModItems.init();
        SickleHarvest.init();
        ModeSwitch.init();
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(OpenLabPayload.ID, OpenLabPayload.CODEC);
        Commands2.init();
        Spawners.init();
        VillageStart.init();
        StarterKit.init();
        Upgrade.init();
        Aircraft.init();
        CreativeTab.init();
        Hooks.api = Backpack::addSlots;
        System.out.println("[Rucksack Plus] Kern gestartet.");
    }
}
