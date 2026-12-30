package rucksack.launcher;

import net.minecraft.world.item.ItemStack;

/** Frueher Stapelgroesse 128; jetzt nur noch die Lade-Grenze fuer alte Stapel. */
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

    /** Die Stapelgroesse bleibt bei 64 (Standard). Die Lade-Grenze (Mixin) bleibt angehoben, damit alte 128er-Stapel noch geladen werden; das Kern-Modul teilt sie dann auf. */
    public static void init() {
        System.out.println("[Rucksack Plus] Stapelgroesse: 64 (Standard).");
    }
}
