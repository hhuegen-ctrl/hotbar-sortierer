package rucksack.launcher.mixin;

import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import rucksack.launcher.StackSupport;

/** Pro Slot passen jetzt bis zu 128 Items, nicht nur 99. */
@Mixin(Container.class)
public interface InventoryMixin {
    @ModifyConstant(method = "getMaxStackSize()I", constant = @Constant(intValue = 99))
    private int rucksackplus$widenSlot(int original) {
        return StackSupport.LIMIT;
    }
}
