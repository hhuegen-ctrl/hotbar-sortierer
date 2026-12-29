package rucksack;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Zeichnet den Kaefer-Koerper. In der Ich-Perspektive (Kamera steckt im Koerper) wird er nicht gezeichnet. */
public class FluggeraetRenderer extends EntityRenderer<FluggeraetEntity, FluggeraetRenderState> {
    private static final Identifier TEXTURE = Identifier.of("rucksackplus", "textures/entity/beetle.png");
    private final BeetleModel model;

    public FluggeraetRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        this.model = new BeetleModel(BeetleModel.create().createModel());
    }

    @Override
    public FluggeraetRenderState createRenderState() {
        return new FluggeraetRenderState();
    }

    @Override
    public void updateRenderState(FluggeraetEntity e, FluggeraetRenderState s, float tick) {
        super.updateRenderState(e, s, tick);
        s.yaw = e.getYaw(tick);
        s.wings = e.hasWings();
    }

    @Override
    public boolean shouldRender(FluggeraetEntity e, Frustum frustum, double x, double y, double z) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Entity cam = mc.getCameraEntity();
        if (cam != null && mc.options.getPerspective().isFirstPerson() && !e.isInBase() && cam.squaredDistanceTo(e) < 9.0) {
            return false;
        }
        return super.shouldRender(e, frustum, x, y, z);
    }

    @Override
    public void render(FluggeraetRenderState s, MatrixStack m, OrderedRenderCommandQueue q, CameraRenderState cam) {
        m.push();
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - s.yaw));
        m.scale(-1.0f, -1.0f, 1.0f);
        m.translate(0.0f, -1.501f, 0.0f);
        this.model.setAngles(s);
        q.submitModel(this.model, s, m, this.model.getLayer(TEXTURE), s.light, OverlayTexture.DEFAULT_UV, s.outlineColor, null);
        m.pop();
        super.render(s, m, q, cam);
    }
}
