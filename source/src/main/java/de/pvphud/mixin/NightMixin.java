package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import de.pvphud.Cams;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
/** Nachtsicht nur für das Kamera-Bild, nie für die eigene Sicht. */
@Mixin(LightTexture.class)
abstract class NightMixin {
    @WrapOperation(method = "updateLightTexture", require = 0, at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/client/player/LocalPlayer;hasEffect(Lnet/minecraft/core/Holder;)Z"))
    private boolean pvphud$has(LocalPlayer p, Holder<MobEffect> e, Operation<Boolean> o) { return Cams.night() || o.call(p, e); }
    @WrapOperation(method = "updateLightTexture", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;getNightVisionScale(Lnet/minecraft/world/entity/LivingEntity;F)F"))
    private float pvphud$scale(LivingEntity p, float f, Operation<Float> o) { return Cams.night() ? 1 : o.call(p, f); }
}
