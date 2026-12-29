package rucksack;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Laborraum: beim Platzieren entsteht ein Raum, 10x10 gross und 5 Bloecke hoch, mit grossem Labortisch in der Mitte. */
public class LabRoomItem extends Item {
    public static final int SIZE = 10;
    public static final int HEIGHT = 5;

    public LabRoomItem(Settings settings) {
        super(settings);
    }

    /**
     * Ecke des Raums mit den kleinsten Koordinaten. base ist die Stelle vor dem Spieler, door die Seite des Raums, an der
     * die Tuer liegt (zum Spieler hin). Die Mitte der Tuerwand liegt auf base.
     */
    public static BlockPos origin(BlockPos base, Direction door) {
        return switch (door) {
            case NORTH -> base.add(-4, 0, 0);
            case SOUTH -> base.add(-4, 0, -(SIZE - 1));
            case WEST -> base.add(0, 0, -4);
            default -> base.add(-(SIZE - 1), 0, -4);
        };
    }

    /** Weiche, natuerliche Bloecke duerfen vom Raum ueberbaut werden (Gras, Erde, Sand, Stein, Laub, Staemme). */
    private static boolean canReplace(BlockState s) {
        return s.isAir() || s.isReplaceable() || s.isIn(BlockTags.DIRT) || s.isIn(BlockTags.SAND)
                || s.isIn(BlockTags.BASE_STONE_OVERWORLD) || s.isIn(BlockTags.LEAVES) || s.isIn(BlockTags.LOGS)
                || s.isOf(Blocks.GRAVEL) || s.isOf(Blocks.SNOW_BLOCK) || s.isOf(Blocks.CLAY);
    }

    public static boolean hasSpace(World world, BlockPos origin) {
        for (int dx = 0; dx < SIZE; dx++) {
            for (int dy = 0; dy < HEIGHT; dy++) {
                for (int dz = 0; dz < SIZE; dz++) {
                    if (!canReplace(world.getBlockState(origin.add(dx, dy, dz)))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Baut den Raum. door ist die Seite, an der die Tuer liegt. */
    public static void build(World world, BlockPos origin, Direction door) {
        BlockState wall = Blocks.QUARTZ_BRICKS.getDefaultState();
        BlockState pillar = Blocks.QUARTZ_PILLAR.getDefaultState();
        BlockState glass = Blocks.GLASS.getDefaultState();
        BlockState roof = Blocks.SMOOTH_QUARTZ.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();
        int last = SIZE - 1;
        for (int dx = 0; dx < SIZE; dx++) {
            for (int dz = 0; dz < SIZE; dz++) {
                boolean edge = dx == 0 || dz == 0 || dx == last || dz == last;
                boolean corner = (dx == 0 || dx == last) && (dz == 0 || dz == last);
                // Position entlang der Wand und ob dieses Feld auf der Tuerwand liegt
                boolean onDoorWall = switch (door) {
                    case NORTH -> dz == 0;
                    case SOUTH -> dz == last;
                    case WEST -> dx == 0;
                    default -> dx == last;
                };
                int along = (dx == 0 || dx == last) ? dz : dx; // Position entlang der jeweiligen Wand
                for (int dy = 0; dy < HEIGHT - 1; dy++) {
                    BlockPos p = origin.add(dx, dy, dz);
                    if (!edge) {
                        world.setBlockState(p, air);
                    } else if (corner) {
                        world.setBlockState(p, pillar);
                    } else if (onDoorWall && (along == 4 || along == 5) && dy <= 2) {
                        world.setBlockState(p, air); // Tuer: 2 breit, 3 hoch
                    } else if ((dy == 1 || dy == 2) && (along == 2 || along == 3 || along == 6 || along == 7)) {
                        world.setBlockState(p, glass);
                    } else {
                        world.setBlockState(p, wall);
                    }
                }
                world.setBlockState(origin.add(dx, HEIGHT - 1, dz), roof);
            }
        }
        // Beleuchtung im Dach
        for (int[] l : new int[][] { { 2, 2 }, { 2, 7 }, { 7, 2 }, { 7, 7 }, { 4, 4 }, { 5, 5 }, { 4, 5 }, { 5, 4 } }) {
            world.setBlockState(origin.add(l[0], HEIGHT - 1, l[1]), Blocks.SEA_LANTERN.getDefaultState());
        }
        // grosser Tisch in der Mitte: 2x2 Labortische
        for (int dx = 4; dx <= 5; dx++) {
            for (int dz = 4; dz <= 5; dz++) {
                world.setBlockState(origin.add(dx, 0, dz), ModBlocks.LAB_TABLE.getDefaultState());
            }
        }
        // Labor-Truhe fuer die Upgrade-Kosten
        world.setBlockState(origin.add(1, 0, 1), ModBlocks.LAB_CHEST.getDefaultState());
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        World world = ctx.getWorld();
        PlayerEntity player = ctx.getPlayer();
        Direction facing = player != null ? player.getHorizontalFacing() : ctx.getHorizontalPlayerFacing();
        Direction door = facing.getOpposite();
        BlockPos base = ctx.getBlockPos().offset(ctx.getSide());
        BlockPos origin = origin(base, door);
        if (!hasSpace(world, origin)) {
            if (player != null && !world.isClient()) {
                player.sendMessage(Text.translatable("rucksackplus.lab.nospace"), true);
            }
            return ActionResult.FAIL;
        }
        if (!world.isClient()) {
            build(world, origin, door);
            world.playSound(null, base, SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.BLOCKS, 1.0f, 1.0f);
            if (player == null || !player.isCreative()) {
                ctx.getStack().decrement(1);
            }
        }
        return ActionResult.SUCCESS;
    }
}
