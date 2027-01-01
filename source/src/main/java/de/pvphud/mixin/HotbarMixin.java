package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import de.pvphud.HotbarLook;
import net.minecraft.client.gui.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(Gui.class)
abstract class HotbarMixin {
    @WrapOperation(method = "renderItemHotbar", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void pvphud$bar(GuiGraphics g, RenderPipeline p, Identifier i, int x, int y, int w, int h, Operation<Void> o) { if (!HotbarLook.draw(g, i.getPath(), x, y, w, h)) o.call(g, p, i, x, y, w, h); }
}
