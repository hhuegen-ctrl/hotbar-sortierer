package rucksack;

import java.util.List;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ItemScatterer;
import net.minecraft.world.rule.GameRules;

/** Gemeinsamer Teil (Server und Spiel): Rucksack-Daten, Netzwerk, Tod. */
public final class CoreMain {
    private CoreMain() {
    }

    public static void init() {
        Backpack.register();
        PayloadTypeRegistry.playC2S().register(OpenBackpackPayload.ID, OpenBackpackPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OpenBackpackPayload.ID,
                (payload, context) -> Backpack.open(context.player()));

        // Beim Tod faellt der Rucksack-Inhalt wie das Inventar, ausser bei keepInventory
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayerEntity sp)) {
                return;
            }
            ServerWorld world = sp.getEntityWorld();
            if (world.getGameRules().getValue(GameRules.KEEP_INVENTORY)) {
                return;
            }
            List<ItemStack> items = Backpack.contents(sp);
            for (ItemStack s : items) {
                if (!s.isEmpty()) {
                    ItemScatterer.spawn(world, sp.getX(), sp.getY(), sp.getZ(), s.copy());
                }
            }
            Backpack.setContents(sp, new java.util.ArrayList<>());
        });
    }
}
