package rucksack;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Laborraum: beim Platzieren entsteht ein Raum, 10x10 gross und 5 Bloecke hoch, mit grossem Labortisch in der Mitte. */
public class LabRoomItem extends Item {
    public static final int SIZE = 10;
    public static final int HEIGHT = 5;

    public LabRoomItem(Properties settings) {
        super(settings);
    }

    /**
     * Ecke des Raums mit den kleinsten Koordinaten. base ist die Stelle vor dem Spieler, door die Seite des Raums, an der
     * die Tuer liegt (zum Spieler hin). Die Mitte der Tuerwand liegt auf base.
     */
    public static BlockPos origin(BlockPos base, Direction door) {
        return switch (door) {
            case NORTH -> base.offset(-4, 0, 0);
            case SOUTH -> base.offset(-4, 0, -(SIZE - 1));
            case WEST -> base.offset(0, 0, -4);
            default -> base.offset(-(SIZE - 1), 0, -4);
        };
    }

    /** Weiche, natuerliche Bloecke duerfen vom Raum ueberbaut werden (Gras, Erde, Sand, Stein, Laub, Staemme). */
    private static boolean canReplace(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND)
                || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)
                || s.is(Blocks.GRAVEL) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.CLAY);
    }

    public static boolean hasSpace(Level world, BlockPos origin) {
        for (int dx = 0; dx < SIZE; dx++) {
            for (int dy = 0; dy < HEIGHT; dy++) {
                for (int dz = 0; dz < SIZE; dz++) {
                    if (!canReplace(world.getBlockState(origin.offset(dx, dy, dz)))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Baut den Raum. door ist die Seite, an der die Tuer liegt. */
    public static void build(Level world, BlockPos origin, Direction door) {
        BlockState wall = Blocks.QUARTZ_BRICKS.defaultBlockState();
        BlockState pillar = Blocks.QUARTZ_PILLAR.defaultBlockState();
        BlockState glass = Blocks.GLASS.defaultBlockState();
        BlockState roof = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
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
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (!edge) {
                        world.setBlockAndUpdate(p, air);
                    } else if (corner) {
                        world.setBlockAndUpdate(p, pillar);
                    } else if (onDoorWall && (along == 4 || along == 5) && dy <= 2) {
                        world.setBlockAndUpdate(p, air); // Tuer: 2 breit, 3 hoch
                    } else if ((dy == 1 || dy == 2) && (along == 2 || along == 3 || along == 6 || along == 7)) {
                        world.setBlockAndUpdate(p, glass);
                    } else {
                        world.setBlockAndUpdate(p, wall);
                    }
                }
                world.setBlockAndUpdate(origin.offset(dx, HEIGHT - 1, dz), roof);
            }
        }
        // Beleuchtung im Dach
        for (int[] l : new int[][] { { 2, 2 }, { 2, 7 }, { 7, 2 }, { 7, 7 }, { 4, 4 }, { 5, 5 }, { 4, 5 }, { 5, 4 } }) {
            world.setBlockAndUpdate(origin.offset(l[0], HEIGHT - 1, l[1]), Blocks.SEA_LANTERN.defaultBlockState());
        }
        // grosser Tisch in der Mitte: 2x2 Labortische
        for (int dx = 4; dx <= 5; dx++) {
            for (int dz = 4; dz <= 5; dz++) {
                world.setBlockAndUpdate(origin.offset(dx, 0, dz), ModBlocks.LAB_TABLE.defaultBlockState());
            }
        }
        // Labor-Truhe fuer die Upgrade-Kosten
        world.setBlockAndUpdate(origin.offset(1, 0, 1), ModBlocks.LAB_CHEST.defaultBlockState());
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level world = ctx.getLevel();
        Player player = ctx.getPlayer();
        Direction facing = player != null ? player.getDirection() : ctx.getHorizontalDirection();
        Direction door = facing.getOpposite();
        BlockPos base = ctx.getClickedPos().relative(ctx.getClickedFace());
        BlockPos origin = origin(base, door);
        if (!hasSpace(world, origin)) {
            if (player != null && !world.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("rucksackplus.lab.nospace"));
            }
            return InteractionResult.FAIL;
        }
        if (!world.isClientSide()) {
            build(world, origin, door);
            world.playSound(null, base, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
            if (player == null || !player.isCreative()) {
                ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
