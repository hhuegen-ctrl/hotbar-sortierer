package rucksack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/** Zeichnet den Kaefer-Koerper. In der Ich-Perspektive (Kamera steckt im Koerper) wird er nicht gezeichnet. */
public class FluggeraetRenderer extends EntityRenderer<FluggeraetEntity, FluggeraetRenderState> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("rucksackplus", "textures/entity/beetle.png");
    private final BeetleModel model;

    public FluggeraetRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new BeetleModel(BeetleModel.create().bakeRoot());
    }

    @Override
    public FluggeraetRenderState createRenderState() {
        return new FluggeraetRenderState();
    }

    @Override
    public void extractRenderState(FluggeraetEntity e, FluggeraetRenderState s, float tick) {
        super.extractRenderState(e, s, tick);
        s.yaw = e.getViewYRot(tick);
        s.wings = e.hasWings();
        // Der eigene Koerper wird genau dort gezeichnet, wo die Kamera des Spielers ist (nicht an der verzoegerten Server-Position),
        // sonst ruckelt und hinkt er beim schnellen Fliegen hinterher.
        LocalPlayer me = mine(e);
        if (me != null) {
            s.x = Mth.lerp((double) tick, me.xOld, me.getX());
            s.y = Mth.lerp((double) tick, me.yOld, me.getY());
            s.z = Mth.lerp((double) tick, me.zOld, me.getZ());
            s.yaw = Mth.rotLerp(tick, me.yRotO, me.getYRot());
        }
    }

    private static LocalPlayer mine(FluggeraetEntity e) {
        LocalPlayer me = Minecraft.getInstance().player;
        return me != null && !e.isInBase() && e.getOwnerId() == me.getId() ? me : null;
    }

    @Override
    public boolean shouldRender(FluggeraetEntity e, Frustum frustum, double x, double y, double z, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mine(e) != null) {
            return !mc.options.getCameraType().isFirstPerson();
        }
        Entity cam = mc.getCameraEntity();
        if (cam != null && mc.options.getCameraType().isFirstPerson() && !e.isInBase() && cam.distanceToSqr(e) < 9.0) {
            return false;
        }
        return super.shouldRender(e, frustum, x, y, z, partialTick);
    }

    @Override
    public void submit(FluggeraetRenderState s, PoseStack m, SubmitNodeCollector q, CameraRenderState cam) {
        m.pushPose();
        m.rotateDegrees(Axis.YP, 180.0f - s.yaw);
        m.scale(-1.0f, -1.0f, 1.0f);
        m.translate(0.0f, -1.501f, 0.0f);
        this.model.setupAnim(s);
        q.submitModel(this.model, s, m, this.model.renderType(TEXTURE), s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
        m.popPose();
        super.submit(s, m, q, cam);
    }
}
