package rucksack.launcher;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Fester Teil der Mod: Stapelgroesse, startet den austauschbaren Kern und sorgt fuer Updates. */
public class Launcher implements ModInitializer {
    private static final String BASE =
            "https://raw.githubusercontent.com/hhuegen-ctrl/hotbar-sortierer/main/releases/rucksack-1.21.11/";

    static volatile Updater updater;

    @Override
    public void onInitialize() {
        StackSupport.init();
        Backpack.init();
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("rucksack-plus-core");
        String embeddedVersion;
        try (InputStream in = Launcher.class.getResourceAsStream("/core/version.txt")) {
            embeddedVersion = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (Exception e) {
            System.out.println("[Rucksack Plus] Eingebaute Version nicht lesbar: " + e);
            return;
        }
        Updater u = new Updater(dir, BASE, Launcher.class.getClassLoader(), "rucksack.CoreMain",
                () -> Launcher.class.getResourceAsStream("/core/rucksack-core.jar"), embeddedVersion);
        updater = u;
        u.loadAndRun();
    }
}
