package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import de.pvphud.PvpHud;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
/** Trank-Partikel nur am eigenen Spieler und nur auf dem eigenen Bildschirm weglassen. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @WrapOperation(method = "tickEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void pvphud$own(Level l, ParticleOptions o, double x, double y, double z, double a, double b, double c, Operation<Void> original) { if (!PvpHud.hideParticle(this)) original.call(l, o, x, y, z, a, b, c); }
}
