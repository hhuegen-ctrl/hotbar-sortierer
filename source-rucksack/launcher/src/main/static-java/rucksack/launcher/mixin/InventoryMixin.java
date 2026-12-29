package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.inventory.Inventory;
import rucksack.launcher.StackSupport;

/** Pro Slot passen jetzt bis zu 128 Items, nicht nur 99. */
@Mixin(Inventory.class)
public interface InventoryMixin {
    @ModifyConstant(method = "getMaxCountPerStack", constant = @Constant(intValue = 99))
    private int rucksackplus$widenSlot(int original) {
        return StackSupport.LIMIT;
    }
}
