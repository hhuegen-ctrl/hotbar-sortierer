package rucksack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

/** Nur auf dem Client benutzen (greift auf Client-Klassen zu). */
final class ClientCheck {
    private ClientCheck() {
    }

    static boolean inCreativeScreen() {
        return Minecraft.getInstance().gui.screen() instanceof CreativeModeInventoryScreen;
    }
}
