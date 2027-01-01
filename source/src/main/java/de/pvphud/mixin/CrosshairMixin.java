package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import de.pvphud.CrossHook;
import net.minecraft.client.gui.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
/** Ersetzt nur das Bild vom Fadenkreuz. Die Angriffs-Anzeige darunter bleibt. */
@Mixin(Gui.class)
abstract class CrosshairMixin {
    @WrapOperation(method = "renderCrosshair", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 0))
    private void pvphud$cross(GuiGraphics g, RenderPipeline p, Identifier i, int x, int y, int w, int h, Operation<Void> o) { if (!CrossHook.draw(g)) o.call(g, p, i, x, y, w, h); }
}
