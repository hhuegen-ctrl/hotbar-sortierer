package rucksack.launcher.mixin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.world.World;

/** Der Labortisch braucht vier VERSCHIEDENE Fleischsorten: die vier Randfelder muessen unterschiedliche Items sein. */
@Mixin(ShapedRecipe.class)
public abstract class LabRecipeMixin {
    @Shadow
    @Final
    ItemStack result;

    @Inject(method = "matches(Lnet/minecraft/recipe/input/CraftingRecipeInput;Lnet/minecraft/world/World;)Z", at = @At("RETURN"), cancellable = true)
    private void rucksackplus$distinctMeat(CraftingRecipeInput input, World world, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || input.getWidth() != 3 || input.getHeight() != 3) {
            return;
        }
        if (!"rucksackplus:lab_table".equals(Registries.ITEM.getId(this.result.getItem()).toString())) {
            return;
        }
        List<ItemStack> s = input.getStacks();
        Set<Object> seen = new HashSet<>();
        for (int i : new int[] { 1, 3, 5, 7 }) {
            if (!seen.add(s.get(i).getItem())) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
