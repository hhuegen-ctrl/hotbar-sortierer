package de.pvphud.mixin;
import de.pvphud.*;
import net.minecraft.client.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow @Final public Options options;
    /** Man hört weiter sich selbst, nicht die Kamera. */
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "runTick", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;updateSource(Lnet/minecraft/client/Camera;)V"))
    private void pvphud$ears(net.minecraft.client.sounds.SoundManager m, Camera c, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> o) { if (!Cams.looking()) o.call(m, c); }
    @Inject(method = "setScreen", at = @At("HEAD"), require = 0) private void pvphud$size(net.minecraft.client.gui.screens.Screen s, CallbackInfo ci) { Style.opening(s); }
    @ModifyArg(method = "resizeDisplay", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;setGuiScale(I)V"), require = 0) private int pvphud$keep(int n) { return Style.kept(n); }
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void pvphud$keys(CallbackInfo ci) { if (Marker.active) Marker.keys(options); }
    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
    private void pvphud$esc(boolean b, CallbackInfo ci) { if (CamWindow.focused()) { ci.cancel(); return; } if (Marker.active) { Marker.stop(); ci.cancel(); } }
}
