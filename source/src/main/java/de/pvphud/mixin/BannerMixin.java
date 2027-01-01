package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.render.state.pip.GuiBannerResultRenderState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
/** Große Banner-Vorschau im Editor: das Banner wächst mit dem Kasten. Der Webstuhl bleibt, wie er ist. */
@Mixin(GuiBannerResultRenderState.class)
abstract class BannerMixin {
    @Shadow public abstract int y0(); @Shadow public abstract int y1();
    @ModifyReturnValue(method = "scale", at = @At("RETURN"), require = 0) private float pvphud$big(float s) { int h = y1() - y0(); return h > 60 ? s * h / 40f : s; }
}
