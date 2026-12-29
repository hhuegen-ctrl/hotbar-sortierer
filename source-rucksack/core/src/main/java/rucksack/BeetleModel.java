package rucksack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Kaefer: 5 Bloecke lang, 3 breit (ohne Fluegel), 3 hoch, dazu grosse Fluegel wie eine Elytra am Ruecken. */
public class BeetleModel extends EntityModel<FluggeraetRenderState> {
    private final ModelPart wingL;
    private final ModelPart wingR;

    public BeetleModel(ModelPart root) {
        super(root, RenderTypes::entityCutout);
        ModelPart r = root.getChild("root");
        this.wingL = r.getChild("wing_l");
        this.wingR = r.getChild("wing_r");
    }

    public static LayerDefinition create() {
        MeshDefinition data = new MeshDefinition();
        PartDefinition root = data.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0f, 24.0f, 0.0f));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-22, -40, -14, 44, 26, 52), PartPose.ZERO);
        root.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 78).addBox(-24, -46, -12, 48, 8, 52), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 138).addBox(-12, -34, -34, 24, 18, 20), PartPose.ZERO);
        root.addOrReplaceChild("mand_l", CubeListBuilder.create().texOffs(88, 138).addBox(4, -24, -42, 4, 4, 8), PartPose.ZERO);
        root.addOrReplaceChild("mand_r", CubeListBuilder.create().texOffs(112, 138).addBox(-8, -24, -42, 4, 4, 8), PartPose.ZERO);
        root.addOrReplaceChild("ant_l", CubeListBuilder.create().texOffs(136, 138).addBox(8, -46, -32, 2, 12, 2), PartPose.ZERO);
        root.addOrReplaceChild("ant_r", CubeListBuilder.create().texOffs(144, 138).addBox(-10, -46, -32, 2, 12, 2), PartPose.ZERO);
        float[] zs = { -4.0f, 12.0f, 28.0f };
        for (int i = 0; i < 3; i++) {
            root.addOrReplaceChild("leg_l" + i, CubeListBuilder.create().texOffs(152, 138).addBox(-2, 0, -2, 4, 12, 4), PartPose.offsetAndRotation(26.0f, -12.0f, zs[i], 0.0f, 0.0f, -0.3f));
            root.addOrReplaceChild("leg_r" + i, CubeListBuilder.create().texOffs(152, 138).addBox(-2, 0, -2, 4, 12, 4), PartPose.offsetAndRotation(-26.0f, -12.0f, zs[i], 0.0f, 0.0f, 0.3f));
        }
        root.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(0, 176).addBox(0, -1, 0, 46, 2, 40), PartPose.offset(24.0f, -46.0f, 0.0f));
        root.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(0, 218).addBox(-46, -1, 0, 46, 2, 40), PartPose.offset(-24.0f, -46.0f, 0.0f));
        return LayerDefinition.create(data, 256, 288);
    }

    @Override
    public void setupAnim(FluggeraetRenderState s) {
        super.setupAnim(s);
        // eingeklappt: Fluegel haengen an den Seiten herunter; ausgeklappt: weit ausgebreitet mit leichtem Schlagen
        float flap = (float) Math.sin(s.ageInTicks * 0.15f) * 0.05f;
        this.wingL.zRot = s.wings ? -0.12f + flap : 1.5f;
        this.wingR.zRot = s.wings ? 0.12f - flap : -1.5f;
    }
}
