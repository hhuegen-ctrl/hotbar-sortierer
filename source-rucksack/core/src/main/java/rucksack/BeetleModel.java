package rucksack;

import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.model.EntityModel;

/** Kaefer: 5 Bloecke lang, 3 breit (ohne Fluegel), 3 hoch, dazu grosse Fluegel wie eine Elytra am Ruecken. */
public class BeetleModel extends EntityModel<FluggeraetRenderState> {
    private final ModelPart wingL;
    private final ModelPart wingR;

    public BeetleModel(ModelPart root) {
        super(root, RenderLayers::entityCutoutNoCull);
        ModelPart r = root.getChild("root");
        this.wingL = r.getChild("wing_l");
        this.wingR = r.getChild("wing_r");
    }

    public static TexturedModelData create() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot().addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.0f, 24.0f, 0.0f));
        root.addChild("body", ModelPartBuilder.create().uv(0, 0).cuboid(-22, -40, -14, 44, 26, 52), ModelTransform.NONE);
        root.addChild("shell", ModelPartBuilder.create().uv(0, 78).cuboid(-24, -46, -12, 48, 8, 52), ModelTransform.NONE);
        root.addChild("head", ModelPartBuilder.create().uv(0, 138).cuboid(-12, -34, -34, 24, 18, 20), ModelTransform.NONE);
        root.addChild("mand_l", ModelPartBuilder.create().uv(88, 138).cuboid(4, -24, -42, 4, 4, 8), ModelTransform.NONE);
        root.addChild("mand_r", ModelPartBuilder.create().uv(112, 138).cuboid(-8, -24, -42, 4, 4, 8), ModelTransform.NONE);
        root.addChild("ant_l", ModelPartBuilder.create().uv(136, 138).cuboid(8, -46, -32, 2, 12, 2), ModelTransform.NONE);
        root.addChild("ant_r", ModelPartBuilder.create().uv(144, 138).cuboid(-10, -46, -32, 2, 12, 2), ModelTransform.NONE);
        float[] zs = { -4.0f, 12.0f, 28.0f };
        for (int i = 0; i < 3; i++) {
            root.addChild("leg_l" + i, ModelPartBuilder.create().uv(152, 138).cuboid(-2, 0, -2, 4, 12, 4), ModelTransform.of(26.0f, -12.0f, zs[i], 0.0f, 0.0f, -0.3f));
            root.addChild("leg_r" + i, ModelPartBuilder.create().uv(152, 138).cuboid(-2, 0, -2, 4, 12, 4), ModelTransform.of(-26.0f, -12.0f, zs[i], 0.0f, 0.0f, 0.3f));
        }
        root.addChild("wing_l", ModelPartBuilder.create().uv(0, 176).cuboid(0, -1, 0, 46, 2, 40), ModelTransform.origin(24.0f, -46.0f, 0.0f));
        root.addChild("wing_r", ModelPartBuilder.create().uv(0, 218).cuboid(-46, -1, 0, 46, 2, 40), ModelTransform.origin(-24.0f, -46.0f, 0.0f));
        return TexturedModelData.of(data, 256, 288);
    }

    @Override
    public void setAngles(FluggeraetRenderState s) {
        super.setAngles(s);
        // eingeklappt: Fluegel haengen an den Seiten herunter; ausgeklappt: weit ausgebreitet mit leichtem Schlagen
        float flap = (float) Math.sin(s.age * 0.15f) * 0.05f;
        this.wingL.roll = s.wings ? -0.12f + flap : 1.5f;
        this.wingR.roll = s.wings ? 0.12f - flap : -1.5f;
    }
}
