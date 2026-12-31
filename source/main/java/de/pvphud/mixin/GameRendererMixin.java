package de.pvphud.mixin;
import de.pvphud.Marker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.*;
import net.minecraft.world.phys.*;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final private Minecraft minecraft;
    @Inject(method = "pick(F)V", at = @At("TAIL"))
    private void pvphud$pick(float f, CallbackInfo ci) {
        if (!Marker.active || minecraft.player == null) return;
        Vec3 p = minecraft.player.position(); minecraft.hitResult = BlockHitResult.miss(p, Direction.UP, BlockPos.containing(p)); minecraft.crosshairPickEntity = null;
    }
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void pvphud$hand(float f, boolean b, Matrix4f m, CallbackInfo ci) { if (Marker.drone) ci.cancel(); }
}
