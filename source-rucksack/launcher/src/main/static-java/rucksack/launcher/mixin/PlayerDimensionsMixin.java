package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.PlayerLikeEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Grosse Hitbox (5x5, 3 hoch): wird durch einen Eintrag mit Betrag 0 auf dem Groessen-Attribut erkannt. Der Eintrag wird
 * vom Server zum Client uebertragen, deshalb stimmt die Hitbox auf beiden Seiten.
 */
@Mixin(PlayerLikeEntity.class)
public abstract class PlayerDimensionsMixin {
    private static final Identifier RUCKSACKPLUS_GIANT = Identifier.of("rucksackplus", "giant_flag");
    private static final EntityDimensions RUCKSACKPLUS_GIANT_DIMS = EntityDimensions.changing(5.0f, 3.0f).withEyeHeight(2.5f);

    @Inject(method = "getBaseDimensions", at = @At("HEAD"), cancellable = true, require = 1)
    private void rucksackplus$giant(EntityPose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (pose == EntityPose.SLEEPING || pose == EntityPose.DYING) {
            return;
        }
        if (!((Object) this instanceof PlayerEntity)) {
            return;
        }
        EntityAttributeInstance scale = ((LivingEntity) (Object) this).getAttributeInstance(EntityAttributes.SCALE);
        if (scale != null && scale.hasModifier(RUCKSACKPLUS_GIANT)) {
            cir.setReturnValue(RUCKSACKPLUS_GIANT_DIMS);
        }
    }
}
