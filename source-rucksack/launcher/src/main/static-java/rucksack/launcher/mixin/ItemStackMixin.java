package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.item.ItemStack;
import rucksack.launcher.StackSupport;

/** Hebt die Grenze 99 beim Speichern und Laden von Stapeln an, sonst gingen Stapel ueber 99 verloren. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @ModifyArg(method = "method_57371",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/util/dynamic/Codecs;rangedInt(II)Lcom/mojang/serialization/Codec;"),
            index = 1)
    private static int rucksackplus$widenCount(int max) {
        if (max == 99) {
            StackSupport.codecPatched = true;
            return StackSupport.LIMIT;
        }
        return max;
    }
}
