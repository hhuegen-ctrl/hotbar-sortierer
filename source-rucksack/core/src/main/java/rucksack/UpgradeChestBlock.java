package rucksack;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Labor-Truhe: zeigt die Liste der Kosten; dort gibt man die Gegenstaende ab, die dann verschluckt werden. */
public class UpgradeChestBlock extends Block {
    public UpgradeChestBlock(Properties settings) {
        super(settings);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!world.isClientSide() && player instanceof ServerPlayer sp) {
            Upgrade.sendList(sp);
        }
        return InteractionResult.SUCCESS;
    }
}
