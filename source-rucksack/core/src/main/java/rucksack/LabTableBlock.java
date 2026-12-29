package rucksack;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Labortisch: Rechtsklick oeffnet das Labor-Menue mit dem drehenden Hologramm des Spielers. */
public class LabTableBlock extends Block implements EntityBlock {
    public LabTableBlock(Properties settings) {
        super(settings);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LabTableEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!world.isClientSide() && player instanceof ServerPlayer sp) {
            if (world.getBlockEntity(pos) instanceof LabTableEntity) {
                // alle zusammenhaengenden Labortische (der grosse 2x2-Tisch) bekommen denselben Spieler
                java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>();
                java.util.Set<BlockPos> seen = new java.util.HashSet<>();
                todo.add(pos);
                seen.add(pos);
                while (!todo.isEmpty() && seen.size() <= 16) {
                    BlockPos c = todo.poll();
                    if (world.getBlockEntity(c) instanceof LabTableEntity t) {
                        t.setOwner(sp.getUUID(), sp.getName().getString());
                    }
                    for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                        BlockPos n = c.relative(d);
                        if (world.getBlockState(n).is(this) && seen.add(n)) {
                            todo.add(n);
                        }
                    }
                }
                ServerPlayNetworking.send(sp, new OpenLabPayload(sp.getUUID(), sp.getName().getString()));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
