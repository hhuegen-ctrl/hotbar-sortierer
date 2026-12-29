package rucksack.launcher.mixin;

import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Kaefer mit ausgeklappten Fluegeln gleiten wie mit einer Elytra (ohne dass eine getragen wird), Raketen in der Hand geben Schub.
 * Erkannt wird das an einem Eintrag mit Betrag 0 auf dem Groessen-Attribut (wird zum Client uebertragen).
 */
@Mixin(LivingEntity.class)
public abstract class GlideMixin {
    private static final Identifier RUCKSACKPLUS_WINGS = Identifier.fromNamespaceAndPath("rucksackplus", "wings_flag");

    @Shadow
    protected abstract boolean canGlide();

    /**
     * Vanille zieht beim Gleiten alle 20 Ticks Haltbarkeit von einem getragenen Gleiter ab und stuerzt ab, wenn es keinen gibt.
     * Kaefer-Fluegel sind kein Gegenstand: hier gibt es keinen Abzug, nur die uebliche Pruefung.
     */
    @Inject(method = "updateFallFlying", at = @At("HEAD"), cancellable = true, require = 1)
    private void rucksackplus$wingsTick(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof Player)) {
            return;
        }
        AttributeInstance scale = self.getAttribute(Attributes.SCALE);
        if (scale == null || !scale.hasModifier(RUCKSACKPLUS_WINGS)) {
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (LivingEntity.canGlideUsing(self.getItemBySlot(slot), slot)) {
                return; // echter Gleiter getragen: normales Verhalten
            }
        }
        if (!self.level().isClientSide() && !this.canGlide()) {
            self.stopFallFlying();
        }
        ci.cancel();
    }

    @Inject(method = "canGlide", at = @At("HEAD"), cancellable = true, require = 1)
    private void rucksackplus$wings(CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof Player)) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        AttributeInstance scale = self.getAttribute(Attributes.SCALE);
        if (scale != null && scale.hasModifier(RUCKSACKPLUS_WINGS)) {
            cir.setReturnValue(!self.onGround() && !self.isPassenger() && !self.hasEffect(MobEffects.LEVITATION));
        }
    }
}
