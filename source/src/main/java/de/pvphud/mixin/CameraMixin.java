package de.pvphud.mixin;
import de.pvphud.*;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(Vec3 v);
    @Shadow protected abstract void setRotation(float y, float x);
    @Inject(method = "setup", at = @At("TAIL"))
    private void pvphud$drone(Level l, Entity e, boolean a, boolean b, float f, CallbackInfo ci) {
        Cams.frame(); if (Cams.looking()) { setRotation(Cams.yaw(), Cams.pitch()); setPosition(Cams.position()); detached = true; return; }
        if (!Marker.drone) return;
        Marker.frame(); if (!Marker.drone) return; setRotation(Marker.yaw(), Marker.pitch()); setPosition(Marker.position()); detached = true;
    }
}
