package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import de.pvphud.CrossHook;
import net.minecraft.client.multiplayer.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(ClientPacketListener.class)
abstract class TotemMixin {
    @WrapOperation(method = "handleEntityEvent", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
    private void pvphud$totem(ClientLevel w, double x, double y, double z, SoundEvent s, SoundSource q, float v, float p, boolean b, Operation<Void> o, @Local Entity e) { if (s != SoundEvents.TOTEM_USE || !CrossHook.totem(e)) o.call(w, x, y, z, s, q, v, p, b); }
}
