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
    private static KeyBinding transformKey;
    private static KeyBinding wingsKey;
    private static KeyBinding baseKey;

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
        transformKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rucksackplus.transform", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
        wingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rucksackplus.wings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
        baseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rucksackplus.base", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, category));
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(ModEntities.FLUGGERAET, FluggeraetRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(OpenUpgradePayload.ID,
                (payload, context) -> context.client().setScreen(new UpgradeScreen(payload.counts(), payload.unlocked())));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (transformKey.wasPressed()) {
                if (mc.player != null && mc.currentScreen == null) {
                    ClientPlayNetworking.send(new FormActionPayload(0));
                }
            }
            while (wingsKey.wasPressed()) {
                if (mc.player != null && mc.currentScreen == null) {
                    ClientPlayNetworking.send(new FormActionPayload(1));
                }
            }
            while (baseKey.wasPressed()) {
                if (mc.player != null && mc.currentScreen == null) {
                    ClientPlayNetworking.send(new FormActionPayload(2));
                }
            }
            while (toggleKey.wasPressed()) {
                if (mc.player != null && mc.currentScreen == null) {
                    ClientPlayNetworking.send(new ToggleModePayload());
                }
            }
        });
    }
}
