package rucksack.launcher;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** Stapelgroesse 128 statt 64. Nur aktiv, wenn Minecraft das Speichern solcher Stapel auch erlaubt. */
public final class StackSupport {
    public static final int LIMIT = 128;
    /** Wird vom Mixin gesetzt, wenn die 99er-Grenze beim Speichern angehoben wurde. */
    public static volatile boolean codecPatched;

    private StackSupport() {
    }

    /** Probiert wirklich aus, ob Minecraft einen 128er-Stapel speichern kann. */
    private static boolean codecAllows128() {
        try {
            return ItemStack.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,
                    new ItemStack(net.minecraft.world.item.Items.DIRT, LIMIT)).result().isPresent();
        } catch (Throwable t) {
            return false;
        }
    }

    public static void init() {
        DefaultItemComponentEvents.MODIFY.register(context -> {
            if (!codecAllows128()) {
                System.out.println("[Rucksack Plus] Speicher-Grenze nicht angehoben: Stapel bleiben bei 64.");
                return;
            }
            context.modify(item -> item.getDefaultMaxStackSize() == 64,
                    (builder, item) -> builder.set(DataComponents.MAX_STACK_SIZE, LIMIT));
        });
    }
}
