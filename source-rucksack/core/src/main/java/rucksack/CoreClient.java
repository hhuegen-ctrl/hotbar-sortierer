package rucksack;

import org.lwjgl.glfw.GLFW;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import rucksack.launcher.api.Hooks;

/** Client-Teil des Kerns: Inventar-Anzeige und Umschalt-Taste fuers Multitool. */
public final class CoreClient {
    private static KeyBinding toggleKey;

    private CoreClient() {
    }

    public static void init() {
        if (CoreMain.oldLauncher()) {
            return;
        }
        Hooks.client = new ClientUi();
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("rucksackplus", "main"));
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.rucksackplus.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, category));
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(ModBlocks.LAB_TABLE_ENTITY, ctx -> new LabHologramRenderer());
        ClientPlayNetworking.registerGlobalReceiver(OpenLabPayload.ID,
                (payload, context) -> context.client().setScreen(new LabScreen(payload.owner(), payload.name())));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggleKey.wasPressed()) {
                if (mc.player != null && mc.currentScreen == null) {
                    ClientPlayNetworking.send(new ToggleModePayload());
                }
            }
        });
    }
}
