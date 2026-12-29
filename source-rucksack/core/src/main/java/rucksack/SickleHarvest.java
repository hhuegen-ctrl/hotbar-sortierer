package rucksack;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.NetherWartBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Die Sichel erntet im Umkreis, sobald man etwas Erntbares mit ihr abbaut. */
public final class SickleHarvest {
    private SickleHarvest() {
    }

    public static void init() {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> {
            if (!(world instanceof ServerWorld sw) || !(player instanceof ServerPlayerEntity sp)) {
                return true;
            }
            ItemStack tool = sp.getMainHandStack();
            if (!(tool.getItem() instanceof SickleItem sickle) || !harvestable(sw, pos, state)) {
                return true;
            }
            harvestArea(sw, sp, pos, tool, sickle.radius);
            return false; // das Abbauen uebernimmt die Sichel selbst
        });
    }

    /** Was die Sichel abernten darf. */
    public static boolean harvestable(World world, BlockPos pos, BlockState s) {
        if (s.isIn(BlockTags.FLOWERS) || s.isOf(Blocks.SHORT_GRASS) || s.isOf(Blocks.TALL_GRASS)
                || s.isOf(Blocks.FERN) || s.isOf(Blocks.LARGE_FERN) || s.isOf(Blocks.DEAD_BUSH)
                || s.isOf(Blocks.MELON) || s.isOf(Blocks.PUMPKIN)) {
            return true;
        }
        if (s.getBlock() instanceof CropBlock crop) {
            return crop.isMature(s);
        }
        if (s.isOf(Blocks.NETHER_WART)) {
            return s.get(NetherWartBlock.AGE) >= 3;
        }
        // Zuckerrohr: der unterste Block bleibt stehen und waechst nach
        return s.isOf(Blocks.SUGAR_CANE) && world.getBlockState(pos.down()).isOf(Blocks.SUGAR_CANE);
    }

    private static boolean grassLike(BlockState s) {
        return s.isOf(Blocks.SHORT_GRASS) || s.isOf(Blocks.TALL_GRASS) || s.isOf(Blocks.FERN) || s.isOf(Blocks.LARGE_FERN);
    }

    /** Erntet um die Mitte herum; gibt die Zahl der geernteten Bloecke zurueck. */
    public static int harvestArea(ServerWorld world, PlayerEntity player, BlockPos center, ItemStack tool, int radius) {
        int count = 0;
        for (int dy = -1; dy <= 3; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos p = center.add(dx, dy, dz);
                    BlockState s = world.getBlockState(p);
                    boolean cane = s.isOf(Blocks.SUGAR_CANE);
                    if (dy != 0 && dy != -1 && dy != 1 && !cane) {
                        continue; // hoch hinauf nur bei Zuckerrohr
                    }
                    if (!harvestable(world, p, s) || tool.isEmpty()) {
                        continue;
                    }
                    if (grassLike(s)) {
                        // Gras gibt sich selbst als Item (wie mit der Schere)
                        ItemScatterer.spawn(world, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, new ItemStack(s.getBlock().asItem()));
                    } else {
                        Block.dropStacks(s, world, p, world.getBlockEntity(p), player, tool);
                    }
                    world.breakBlock(p, false, player);
                    count++;
                    if (count % 3 == 0) {
                        tool.damage(1, player, EquipmentSlot.MAINHAND);
                    }
                }
            }
        }
        if (count % 3 != 0 && count > 0) {
            tool.damage(1, player, EquipmentSlot.MAINHAND);
        }
        return count;
    }
}
