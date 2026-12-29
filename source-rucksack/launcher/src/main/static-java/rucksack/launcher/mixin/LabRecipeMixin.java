package rucksack.launcher.mixin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Der Labortisch braucht vier VERSCHIEDENE Fleischsorten: die vier Randfelder muessen unterschiedliche Items sein. */
@Mixin(ShapedRecipe.class)
public abstract class LabRecipeMixin {
    @Shadow
    @Final
    net.minecraft.world.item.ItemStackTemplate result;

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"), cancellable = true)
    private void rucksackplus$distinctMeat(CraftingInput input, Level world, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || input.width() != 3 || input.height() != 3) {
            return;
        }
        if (!"rucksackplus:lab_table".equals(BuiltInRegistries.ITEM.getKey(this.result.item().value()).toString())) {
            return;
        }
        List<ItemStack> s = input.items();
        Set<Object> seen = new HashSet<>();
        for (int i : new int[] { 1, 3, 5, 7 }) {
            if (!seen.add(s.get(i).getItem())) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
