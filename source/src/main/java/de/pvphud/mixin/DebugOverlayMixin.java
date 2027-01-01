package de.pvphud.mixin;
import de.pvphud.PvpHud;
import java.util.List;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(DebugScreenOverlay.class)
public abstract class DebugOverlayMixin {
    @ModifyVariable(method = "renderLines", at = @At("HEAD"), argsOnly = true)
    private List<String> pvphud$lines(List<String> l, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) boolean left) { l = de.pvphud.Rec.debug(l); return left ? PvpHud.debugLines(l) : l; }
}
