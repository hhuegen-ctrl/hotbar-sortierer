package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.mojang.blaze3d.vertex.PoseStack;
import de.pvphud.Hands;
import net.minecraft.client.renderer.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
/** Nur die Größe des Bildes in der eigenen Hand. */
@Mixin(ItemInHandRenderer.class)
abstract class HandMixin {
    @WrapOperation(method = "renderArmWithItem", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
    private void pvphud$size(ItemInHandRenderer r, LivingEntity e, ItemStack s, ItemDisplayContext c, PoseStack p, SubmitNodeCollector n, int l, Operation<Void> o) { float f = Hands.scale(s); if (f == 1) { o.call(r, e, s, c, p, n, l); return; } p.pushPose(); p.scale(f, f, f); o.call(r, e, s, c, p, n, l); p.popPose(); }
}
