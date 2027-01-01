package de.pvphud.mixin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AbstractContainerScreen.class)
public class ChestLookMixin { @Shadow protected int leftPos; @Shadow protected int topPos; @Shadow protected int imageWidth; @Shadow protected int imageHeight;
    @Inject(method = "renderBackground", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V"), require = 0) private void pvphud$look(GuiGraphics g, int i, int j, float f, CallbackInfo ci) { de.pvphud.Style.inventory(g, leftPos, topPos, imageWidth, imageHeight); } }
