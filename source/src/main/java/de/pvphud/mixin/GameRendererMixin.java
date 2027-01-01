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
    @Inject(method = "render", at = @At("HEAD"), require = 0) private void pvphud$pad(net.minecraft.client.DeltaTracker d, boolean b, CallbackInfo ci) { de.pvphud.Style.frame(minecraft); }
    @Inject(method = "pick(F)V", at = @At("TAIL"))
    private void pvphud$pick(float f, CallbackInfo ci) {
        if (!Marker.active || minecraft.player == null) return;
        Vec3 p = minecraft.player.position(); minecraft.hitResult = BlockHitResult.miss(p, Direction.UP, BlockPos.containing(p)); minecraft.crosshairPickEntity = null;
    }
    @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "getFov", at = @At("RETURN"), require = 0) private float pvphud$zoom(float f) { return de.pvphud.Cams.zoom(f); }
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void pvphud$hand(float f, boolean b, Matrix4f m, CallbackInfo ci) { if (Marker.drone || de.pvphud.Cams.looking()) ci.cancel(); }
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"))
    private void pvphud$pass(net.minecraft.client.DeltaTracker d, boolean b, CallbackInfo ci) { de.pvphud.Cams.pass((GameRenderer) (Object) this, d); }
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V", shift = At.Shift.AFTER))
    private void pvphud$shot(net.minecraft.client.DeltaTracker d, boolean b, CallbackInfo ci) { de.pvphud.Cams.shot(); de.pvphud.Rec.frame(false); }
    @Inject(method = "render", at = @At("TAIL"))
    private void pvphud$window(net.minecraft.client.DeltaTracker d, boolean b, CallbackInfo ci) { de.pvphud.CamWindow.frame(); de.pvphud.Rec.frame(true); }
}
