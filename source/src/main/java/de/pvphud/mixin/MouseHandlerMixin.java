package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import de.pvphud.Marker;
import net.minecraft.client.*;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow @Final private Minecraft minecraft;
    @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void pvphud$turn(LocalPlayer p, double x, double y, Operation<Void> original) { if (Marker.drone) Marker.turn(x, y); else original.call(p, x, y); }
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void pvphud$scroll(long w, double x, double y, CallbackInfo ci) { if (Marker.drone && minecraft.screen == null) { Marker.scroll(y); ci.cancel(); } }
}
