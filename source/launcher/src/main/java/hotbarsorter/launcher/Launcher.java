package hotbarsorter.launcher;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Fester Teil der Mod: startet den austauschbaren Kern und sorgt fuer Updates. */
public class Launcher implements ClientModInitializer {
    private static final String BASE =
            "https://raw.githubusercontent.com/hhuegen-ctrl/hotbar-sortierer/main/releases/1.21.11/";

    @Override
    public void onInitializeClient() {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("hotbar-sortierer-core");
        String embeddedVersion;
        try (InputStream in = Launcher.class.getResourceAsStream("/core/version.txt")) {
            embeddedVersion = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (Exception e) {
            System.out.println("[Hotbar-Sortierer] Eingebaute Version nicht lesbar: " + e);
            return;
        }
        new Updater(dir, BASE, Launcher.class.getClassLoader(), "hotbarsorter.CoreMain",
                () -> Launcher.class.getResourceAsStream("/core/hotbar-core.jar"), embeddedVersion).loadAndRun();
    }
}
