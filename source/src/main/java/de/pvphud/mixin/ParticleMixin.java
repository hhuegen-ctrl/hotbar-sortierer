package de.pvphud.mixin;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ClientLevel.class)
public class ParticleMixin {
    @Inject(method = "doAddParticle", at = @At("HEAD"), cancellable = true, require = 0) private void pvphud$less(ParticleOptions p, boolean a, boolean b, double x, double y, double z, double u, double v, double w, CallbackInfo ci) { if (de.pvphud.Perf.skip(p)) ci.cancel(); }
    @Inject(method = "trackExplosionEffects", at = @At("HEAD"), cancellable = true, require = 0) private void pvphud$smoke(net.minecraft.world.phys.Vec3 p, float f, int i, net.minecraft.util.random.WeightedList<net.minecraft.core.particles.ExplosionParticleInfo> l, CallbackInfo ci) { if (de.pvphud.Perf.boom() > 0) ci.cancel(); }
}
