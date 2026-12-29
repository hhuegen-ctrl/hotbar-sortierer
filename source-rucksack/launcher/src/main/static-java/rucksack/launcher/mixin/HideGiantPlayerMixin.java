package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

/** Im Kaefer-Zustand wird der echte Spieler gar nicht gezeichnet (auch nicht Ruestung, Hand-Gegenstand, Schatten, Name). */
@Mixin(EntityRenderer.class)
public abstract class HideGiantPlayerMixin {
    private static final Identifier RUCKSACKPLUS_GIANT = Identifier.of("rucksackplus", "giant_flag");

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void rucksackplus$hide(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof PlayerEntity p) {
            EntityAttributeInstance scale = p.getAttributeInstance(EntityAttributes.SCALE);
            if (scale != null && scale.hasModifier(RUCKSACKPLUS_GIANT)) {
                cir.setReturnValue(false);
            }
        }
    }
}
