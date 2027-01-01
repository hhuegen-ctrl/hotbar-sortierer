package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(FramerateLimitTracker.class)
public class LimitMixin { @ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"), require = 0) private int pvphud$idle(int n) { return de.pvphud.Perf.limit(n); } }
