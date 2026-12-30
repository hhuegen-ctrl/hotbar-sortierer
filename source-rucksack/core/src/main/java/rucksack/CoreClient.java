package rucksack;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import rucksack.launcher.api.Hooks;

/** Client-Teil des Kerns: Inventar-Anzeige und Umschalt-Taste fuers Multitool. */
public final class CoreClient {
    private static KeyMapping toggleKey;
    private static KeyMapping transformKey;
    private static KeyMapping wingsKey;
    private static KeyMapping baseKey;
    private static KeyMapping skillsKey;

    private CoreClient() {
    }

    public static void init() {
        if (CoreMain.oldLauncher()) {
            return;
        }
        Hooks.client = new ClientUi();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("rucksackplus", "main"));
        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.rucksackplus.toggle", InputConstants.KEY_V, category));
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register((net.minecraft.core.WritableRegistry<net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>>) net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ModBlocks.LAB_TABLE_ENTITY, ctx -> new LabHologramRenderer());
        ClientPlayNetworking.registerGlobalReceiver(OpenLabPayload.ID,
                (payload, context) -> context.client().gui.setScreen(new LabScreen(payload.owner(), payload.name())));
        transformKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.rucksackplus.transform", InputConstants.KEY_R, category));
        wingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.rucksackplus.wings", InputConstants.KEY_G, category));
        baseKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.rucksackplus.base", InputConstants.KEY_B, category));
        skillsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.rucksackplus.skills", InputConstants.KEY_K, category));
        net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.FLUGGERAET, FluggeraetRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(OpenUpgradePayload.ID,
                (payload, context) -> context.client().gui.setScreen(new UpgradeScreen(payload.counts(), payload.unlocked())));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (transformKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) {
                    ClientPlayNetworking.send(new FormActionPayload(0));
                }
            }
            while (wingsKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) {
                    ClientPlayNetworking.send(new FormActionPayload(1));
                }
            }
            while (baseKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) {
                    ClientPlayNetworking.send(new FormActionPayload(2));
                }
            }
            while (skillsKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) {
                    ClientPlayNetworking.send(new OpenSkillsPayload());
                }
            }
            while (toggleKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) {
                    ClientPlayNetworking.send(new ToggleModePayload());
                }
            }
        });
    }
}
