package rucksack.launcher.mixin;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import rucksack.launcher.StackSupport;

/** Hebt die Grenze 99 beim Speichern und Laden von Stapeln an, sonst gingen Stapel ueber 99 verloren. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @ModifyArg(method = "lambda$static$1(Lcom/mojang/serialization/codecs/RecordCodecBuilder$Instance;)Lcom/mojang/datafixers/kinds/App;",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/util/ExtraCodecs;intRange(II)Lcom/mojang/serialization/Codec;"),
            index = 1)
    private static int rucksackplus$widenCount(int max) {
        if (max == 99) {
            StackSupport.codecPatched = true;
            return StackSupport.LIMIT;
        }
        return max;
    }
}
