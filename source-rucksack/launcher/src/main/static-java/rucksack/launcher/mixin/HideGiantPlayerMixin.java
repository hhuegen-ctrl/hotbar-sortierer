package rucksack.launcher.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Im Kaefer-Zustand wird der echte Spieler gar nicht gezeichnet (auch nicht Ruestung, Hand-Gegenstand, Schatten, Name). */
@Mixin(EntityRenderer.class)
public abstract class HideGiantPlayerMixin {
    private static final Identifier RUCKSACKPLUS_GIANT = Identifier.fromNamespaceAndPath("rucksackplus", "giant_flag");

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void rucksackplus$hide(Entity entity, Frustum frustum, double x, double y, double z, float partialTick, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player p) {
            AttributeInstance scale = p.getAttribute(Attributes.SCALE);
            if (scale != null && scale.hasModifier(RUCKSACKPLUS_GIANT)) {
                cir.setReturnValue(false);
            }
        }
    }
}
