package rucksack;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Laborraum: beim Platzieren entsteht ein Raum, 5x5 gross und 3 Bloecke hoch, mit Labortisch in der Mitte. */
public class LabRoomItem extends Item {
    public LabRoomItem(Settings settings) {
        super(settings);
    }

    /** Mitte der Grundflaeche (unterste Ebene) und Tuerseite aus Klickposition und Blickrichtung. */
    public static BlockPos center(BlockPos clicked, Direction side, Direction facing) {
        return clicked.offset(side).offset(facing, 2);
    }

    public static boolean hasSpace(World world, BlockPos center) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockState s = world.getBlockState(center.add(dx, dy, dz));
                    if (!s.isAir() && !s.isReplaceable()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Baut den Raum. door ist die Seite (von der Mitte aus), an der die Tuer liegt. */
    public static void build(World world, BlockPos center, Direction door) {
        BlockState wall = Blocks.QUARTZ_BRICKS.getDefaultState();
        BlockState pillar = Blocks.QUARTZ_PILLAR.getDefaultState();
        BlockState glass = Blocks.GLASS.getDefaultState();
        BlockState roof = Blocks.SMOOTH_QUARTZ.getDefaultState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                for (int dy = 0; dy <= 1; dy++) {
                    BlockPos p = center.add(dx, dy, dz);
                    if (!edge) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState());
                        continue;
                    }
                    boolean isDoor = dx == door.getOffsetX() * 2 && dz == door.getOffsetZ() * 2
                            || (door.getAxis() == Direction.Axis.X ? (dx == door.getOffsetX() * 2 && dz == 0) : (dz == door.getOffsetZ() * 2 && dx == 0));
                    boolean middle = !corner && (dx == 0 || dz == 0);
                    if (isDoor && middle) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState());
                    } else if (corner) {
                        world.setBlockState(p, pillar);
                    } else if (dy == 1 && middle) {
                        world.setBlockState(p, glass);
                    } else {
                        world.setBlockState(p, wall);
                    }
                }
                world.setBlockState(center.add(dx, 2, dz), roof);
            }
        }
        world.setBlockState(center.up(2), Blocks.SEA_LANTERN.getDefaultState());
        world.setBlockState(center, ModBlocks.LAB_TABLE.getDefaultState());
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        World world = ctx.getWorld();
        PlayerEntity player = ctx.getPlayer();
        Direction facing = player != null ? player.getHorizontalFacing() : ctx.getHorizontalPlayerFacing();
        BlockPos center = center(ctx.getBlockPos(), ctx.getSide(), facing);
        if (!hasSpace(world, center)) {
            if (player != null && !world.isClient()) {
                player.sendMessage(Text.translatable("rucksackplus.lab.nospace"), true);
            }
            return ActionResult.FAIL;
        }
        if (!world.isClient()) {
            build(world, center, facing.getOpposite());
            world.playSound(null, center, SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.BLOCKS, 1.0f, 1.0f);
            if (player == null || !player.isCreative()) {
                ctx.getStack().decrement(1);
            }
        }
        return ActionResult.SUCCESS;
    }
}
