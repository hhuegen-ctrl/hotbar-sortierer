package rucksack;

import java.util.UUID;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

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

    private static boolean isTable(World w, BlockPos p) {
        BlockState s = w.getBlockState(p);
        return s.isOf(ModBlocks.LAB_TABLE);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void updateRenderState(LabTableEntity be, State s, float tick, Vec3d cam, ModelCommandRenderer.CrumblingOverlayCommand overlay) {
        BlockEntityRenderer.super.updateRenderState(be, s, tick, cam, overlay);
        s.holo = null;
        World w = be.getWorld();
        UUID owner = be.getOwner();
        if (w == null || owner == null || failed) {
            return;
        }
        BlockPos p = be.getPos();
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
        PlayerEntity pl = w.getPlayerByUuid(owner);
        if (pl == null) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        EntityRenderState st = mc.getEntityRenderDispatcher().getAndUpdateRenderState(pl, tick);
        st.light = 15728880;
        st.shadowPieces.clear();
        st.outlineColor = 0;
        st.displayName = null;
        st.nameLabelPos = null;
        st.onFire = false;
        HoloLook.hideHeldItems(st);
        float t = w.getTime() + tick;
        if (st instanceof LivingEntityRenderState ls) {
            ls.bodyYaw = 180.0f + (t * 3.0f) % 360.0f;
            ls.relativeHeadYaw = 0.0f;
            ls.pitch = 0.0f;
            ls.sleepingDirection = null;
        }
        s.bob = (float) Math.sin(t * 0.08) * 0.06f;
        s.holo = st;
    }

    @Override
    public void render(State s, MatrixStack m, OrderedRenderCommandQueue q, CameraRenderState cam) {
        if (s.holo == null || failed) {
            return;
        }
        try {
            MinecraftClient.getInstance().getEntityRenderDispatcher().render(s.holo, cam, s.ox, 1.5 + s.bob, s.oz, m, q);
        } catch (Throwable t) {
            failed = true; // lieber kein Hologramm als ein Absturz
        }
    }

    @Override
    public boolean rendersOutsideBoundingBox() {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 48;
    }
}
