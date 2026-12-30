package rucksack.launcher.mixin;

import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Slot-Grenze wieder wie im Standard (99, durch die Stapelgroesse 64 ohnehin kleiner). */
@Mixin(Container.class)
public interface InventoryMixin {
    @ModifyConstant(method = "getMaxStackSize()I", constant = @Constant(intValue = 99))
    private int rucksackplus$widenSlot(int original) {
        return original;
    }
}
