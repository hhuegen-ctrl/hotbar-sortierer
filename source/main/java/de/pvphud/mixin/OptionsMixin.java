package de.pvphud.mixin;
import de.pvphud.Boost;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Options.class)
public abstract class OptionsMixin {
    @Inject(method = "save", at = @At("HEAD")) private void pvphud$own(CallbackInfo ci) { Boost.beforeSave(); }
    @Inject(method = "save", at = @At("RETURN")) private void pvphud$boost(CallbackInfo ci) { Boost.afterSave(); }
}
