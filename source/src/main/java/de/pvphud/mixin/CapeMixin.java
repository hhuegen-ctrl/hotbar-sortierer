package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.pvphud.Cape;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(AbstractClientPlayer.class)
abstract class CapeMixin {
    @ModifyReturnValue(method = "getSkin", require = 0, at = @At("RETURN"))
    private PlayerSkin pvphud$cape(PlayerSkin s) { return Cape.skin((Player) (Object) this, s); }
}
