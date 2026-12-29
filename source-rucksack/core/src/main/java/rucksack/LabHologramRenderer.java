package rucksack;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Zeichnet das drehende Hologramm des gespeicherten Spielers dauerhaft ueber dem Labortisch (ueber der Mitte eines 2x2-Tischs). */
public class LabHologramRenderer implements BlockEntityRenderer<LabTableEntity, LabHologramRenderer.State> {
    public static class State extends BlockEntityRenderState {
        public EntityRenderState holo;
        public float ox = 0.5f;
        public float oz = 0.5f;
        public float bob;
    }

    private boolean failed;

    @Override
    public State createRenderState() {
        return new State();
    }

    private static boolean isTable(Level w, BlockPos p) {
        BlockState s = w.getBlockState(p);
        return s.is(ModBlocks.LAB_TABLE);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void extractRenderState(LabTableEntity be, State s, float tick, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(be, s, tick, cam, overlay);
        s.holo = null;
        Level w = be.getLevel();
        UUID owner = be.getOwner();
        if (w == null || owner == null || failed) {
            return;
        }
        BlockPos p = be.getBlockPos();
        // nur der Tisch an der Nordwest-Ecke zeichnet, damit bei 2x2 nur ein Hologramm entsteht
        if (isTable(w, p.west()) || isTable(w, p.north())) {
            return;
        }
        int ex = 1;
        while (ex < 3 && isTable(w, p.east(ex))) {
            ex++;
        }
        int ez = 1;
        while (ez < 3 && isTable(w, p.south(ez))) {
            ez++;
        }
        s.ox = ex / 2.0f;
        s.oz = ez / 2.0f;
        Player pl = w.getPlayerByUUID(owner);
        if (pl == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        EntityRenderState st = mc.getEntityRenderDispatcher().extractEntity(pl, tick);
        st.lightCoords = 15728880;
        st.shadowPieces.clear();
        st.outlineColor = 0;
        st.nameTag = null;
        st.nameTagAttachment = null;
        st.displayFireAnimation = false;
        HoloLook.hideHeldItems(st);
        float t = w.getGameTime() + tick;
        if (st instanceof LivingEntityRenderState ls) {
            ls.bodyRot = 180.0f + (t * 3.0f) % 360.0f;
            ls.yRot = 0.0f;
            ls.xRot = 0.0f;
            ls.bedOrientation = null;
        }
        s.bob = (float) Math.sin(t * 0.08) * 0.06f;
        s.holo = st;
    }

    @Override
    public void submit(State s, PoseStack m, SubmitNodeCollector q, CameraRenderState cam) {
        if (s.holo == null || failed) {
            return;
        }
        try {
            Minecraft.getInstance().getEntityRenderDispatcher().submit(s.holo, cam, s.ox, 1.5 + s.bob, s.oz, m, q);
        } catch (Throwable t) {
            failed = true; // lieber kein Hologramm als ein Absturz
        }
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
