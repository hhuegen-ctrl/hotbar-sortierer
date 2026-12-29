package rucksack;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;

/** Nur auf dem Client benutzen (greift auf Client-Klassen zu). */
final class ClientCheck {
    private ClientCheck() {
    }

    static boolean inCreativeScreen() {
        return MinecraftClient.getInstance().currentScreen instanceof CreativeInventoryScreen;
    }
}
