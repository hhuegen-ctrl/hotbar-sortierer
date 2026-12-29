package rucksack;

import org.lwjgl.glfw.GLFW;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

/** Client-Teil: Taste B oeffnet den Rucksack. */
public final class CoreClient {
    private static KeyBinding openKey;

    private CoreClient() {
    }

    public static void init() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("rucksackplus", "main"));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.rucksackplus.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) {
                if (mc.player != null && mc.currentScreen == null) {
                    ClientPlayNetworking.send(new OpenBackpackPayload());
                }
            }
        });
    }
}
