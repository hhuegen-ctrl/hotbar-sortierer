package rucksack;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Labortisch: Rechtsklick oeffnet das Labor-Menue mit dem drehenden Hologramm des Spielers. */
public class LabTableBlock extends Block implements BlockEntityProvider {
    public LabTableBlock(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new LabTableEntity(pos, state);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && player instanceof ServerPlayerEntity sp) {
            if (world.getBlockEntity(pos) instanceof LabTableEntity be) {
                be.setOwner(sp.getUuid(), sp.getName().getString());
                ServerPlayNetworking.send(sp, new OpenLabPayload(sp.getUuid(), sp.getName().getString()));
            }
        }
        return ActionResult.SUCCESS;
    }
}
