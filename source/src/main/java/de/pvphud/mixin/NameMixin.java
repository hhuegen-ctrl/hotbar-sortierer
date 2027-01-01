package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(EntityRenderer.class)
public class NameMixin { @ModifyReturnValue(method = "getNameTag", at = @At("RETURN"), require = 0) private Component pvphud$name(Component c, Entity e) { return de.pvphud.Deco.name(e, c); } }
