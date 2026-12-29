package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Kaefer mit ausgeklappten Fluegeln gleiten wie mit einer Elytra (ohne dass eine getragen wird), Raketen in der Hand geben Schub.
 * Erkannt wird das an einem Eintrag mit Betrag 0 auf dem Groessen-Attribut (wird zum Client uebertragen).
 */
@Mixin(LivingEntity.class)
public abstract class GlideMixin {
    private static final Identifier RUCKSACKPLUS_WINGS = Identifier.of("rucksackplus", "wings_flag");

    @Inject(method = "canGlide", at = @At("HEAD"), cancellable = true, require = 1)
    private void rucksackplus$wings(CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof PlayerEntity)) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        EntityAttributeInstance scale = self.getAttributeInstance(EntityAttributes.SCALE);
        if (scale != null && scale.hasModifier(RUCKSACKPLUS_WINGS)) {
            cir.setReturnValue(!self.isOnGround() && !self.hasVehicle() && !self.hasStatusEffect(StatusEffects.LEVITATION));
        }
    }
}
