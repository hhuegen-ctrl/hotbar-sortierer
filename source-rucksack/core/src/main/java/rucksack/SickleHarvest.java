package rucksack;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Die Sichel erntet im Umkreis, sobald man etwas Erntbares mit ihr abbaut. */
public final class SickleHarvest {
    private SickleHarvest() {
    }

    public static void init() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> {
            if (!(world instanceof ServerLevel sw) || !(player instanceof ServerPlayer sp)) {
                return true;
            }
            ItemStack tool = sp.getMainHandItem();
            if (!(tool.getItem() instanceof SickleItem sickle) || !harvestable(sw, pos, state)) {
                return true;
            }
            harvestArea(sw, sp, pos, tool, sickle.radius);
            return false; // das Abbauen uebernimmt die Sichel selbst
        });
    }

    /** Was die Sichel abernten darf. */
    public static boolean harvestable(Level world, BlockPos pos, BlockState s) {
        if (s.is(BlockTags.FLOWERS) || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS)
                || s.is(Blocks.FERN) || s.is(Blocks.LARGE_FERN) || s.is(Blocks.DEAD_BUSH)
                || s.is(Blocks.MELON) || s.is(Blocks.PUMPKIN)) {
            return true;
        }
        if (s.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(s);
        }
        if (s.is(Blocks.NETHER_WART)) {
            return s.getValue(NetherWartBlock.AGE) >= 3;
        }
        // Zuckerrohr: der unterste Block bleibt stehen und waechst nach
        return s.is(Blocks.SUGAR_CANE) && world.getBlockState(pos.below()).is(Blocks.SUGAR_CANE);
    }

    private static boolean grassLike(BlockState s) {
        return s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN) || s.is(Blocks.LARGE_FERN);
    }

    /** Erntet um die Mitte herum; gibt die Zahl der geernteten Bloecke zurueck. */
    public static int harvestArea(ServerLevel world, Player player, BlockPos center, ItemStack tool, int radius) {
        int count = 0;
        for (int dy = -1; dy <= 3; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    BlockState s = world.getBlockState(p);
                    boolean cane = s.is(Blocks.SUGAR_CANE);
                    if (dy != 0 && dy != -1 && dy != 1 && !cane) {
                        continue; // hoch hinauf nur bei Zuckerrohr
                    }
                    if (!harvestable(world, p, s) || tool.isEmpty()) {
                        continue;
                    }
                    if (grassLike(s)) {
                        // Gras gibt sich selbst als Item (wie mit der Schere)
                        Containers.dropItemStack(world, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, new ItemStack(s.getBlock().asItem()));
                    } else {
                        Block.dropResources(s, world, p, world.getBlockEntity(p), player, tool);
                    }
                    world.destroyBlock(p, false, player);
                    count++;
                    if (count % 3 == 0) {
                        tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                    }
                }
            }
        }
        if (count % 3 != 0 && count > 0) {
            tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        }
        return count;
    }
}
