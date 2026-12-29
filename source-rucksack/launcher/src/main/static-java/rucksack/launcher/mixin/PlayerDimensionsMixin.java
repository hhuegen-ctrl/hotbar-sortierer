package rucksack.launcher.mixin;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Grosse Hitbox (5x5, 3 hoch): wird durch einen Eintrag mit Betrag 0 auf dem Groessen-Attribut erkannt. Der Eintrag wird
 * vom Server zum Client uebertragen, deshalb stimmt die Hitbox auf beiden Seiten.
 */
@Mixin(Avatar.class)
public abstract class PlayerDimensionsMixin {
    private static final Identifier RUCKSACKPLUS_GIANT = Identifier.fromNamespaceAndPath("rucksackplus", "giant_flag");
    private static final EntityDimensions RUCKSACKPLUS_GIANT_DIMS = EntityDimensions.scalable(5.0f, 3.0f).withEyeHeight(2.5f);

    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true, require = 1)
    private void rucksackplus$giant(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (pose == Pose.SLEEPING || pose == Pose.DYING) {
            return;
        }
        if (!((Object) this instanceof Player)) {
            return;
        }
        AttributeInstance scale = ((LivingEntity) (Object) this).getAttribute(Attributes.SCALE);
        if (scale != null && scale.hasModifier(RUCKSACKPLUS_GIANT)) {
            cir.setReturnValue(RUCKSACKPLUS_GIANT_DIMS);
        }
    }
}
