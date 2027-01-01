package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import de.pvphud.PvpHud;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(Gui.class)
public abstract class GuiMixin {
    /** Im Kamera-Bild keine eigenen Herzen und keine Hotbar. */
    @org.spongepowered.asm.mixin.injection.Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void pvphud$cams(GuiGraphics g, DeltaTracker t, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) { if (de.pvphud.Cams.looking()) ci.cancel(); }
    @org.spongepowered.asm.mixin.injection.Inject(method = "renderChat", at = @At("HEAD"), cancellable = true, require = 0) private void pvphud$chat(GuiGraphics g, DeltaTracker t, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) { if (de.pvphud.Rec.hideChat()) ci.cancel(); }
    @WrapOperation(method = "renderHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderPlayerHealth(Lnet/minecraft/client/gui/GuiGraphics;)V"))
    private void pvphud$bars(Gui gui, GuiGraphics g, Operation<Void> original) {
        if (!PvpHud.active()) { original.call(gui, g); return; }
        // Luftblasen bleiben an ihrem Platz, damit man beim Tauchen nichts verpasst.
        gui.renderAirBubbles(g, Minecraft.getInstance().player, 0, g.guiHeight() - 49, g.guiWidth() / 2 + 91);
    }
}
