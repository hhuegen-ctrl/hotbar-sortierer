package de.pvphud.mixin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(EntityRenderDispatcher.class)
public class FarMixin { @ModifyReturnValue(method = "shouldRender", at = @At("RETURN"), require = 0) private boolean pvphud$far(boolean r, Entity e, Frustum f, double x, double y, double z) { return r && !de.pvphud.Perf.far(e, x, y, z); } }
