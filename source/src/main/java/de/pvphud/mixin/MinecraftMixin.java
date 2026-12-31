package de.pvphud.mixin;
import de.pvphud.Marker;
import net.minecraft.client.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow @Final public Options options;
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void pvphud$keys(CallbackInfo ci) { if (Marker.active) Marker.keys(options); }
    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
    private void pvphud$esc(boolean b, CallbackInfo ci) { if (Marker.active) { Marker.stop(); ci.cancel(); } }
}
