package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import de.pvphud.TitleLook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(TitleScreen.class)
abstract class TitleMixin {
    @WrapOperation(method = "render", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/TitleScreen;renderPanorama(Lnet/minecraft/client/gui/GuiGraphics;F)V"))
    private void pvphud$back(TitleScreen s, GuiGraphics g, float f, Operation<Void> o) { if (TitleLook.on()) TitleLook.background(g, s.width, s.height); else o.call(s, g, f); }
}
