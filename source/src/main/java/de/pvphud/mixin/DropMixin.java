package de.pvphud.mixin;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LocalPlayer.class)
public class DropMixin { @Inject(method = "drop(Z)Z", at = @At("HEAD"), require = 0) private void pvphud$weg(boolean all, CallbackInfoReturnable<Boolean> ci) { de.pvphud.Warn.dropped((LocalPlayer) (Object) this); } }
