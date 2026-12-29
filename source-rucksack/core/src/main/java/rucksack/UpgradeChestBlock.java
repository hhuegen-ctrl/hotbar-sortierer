package rucksack;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Labor-Truhe: zeigt die Liste der Kosten; dort gibt man die Gegenstaende ab, die dann verschluckt werden. */
public class UpgradeChestBlock extends Block {
    public UpgradeChestBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && player instanceof ServerPlayerEntity sp) {
            Upgrade.sendList(sp);
        }
        return ActionResult.SUCCESS;
    }
}
