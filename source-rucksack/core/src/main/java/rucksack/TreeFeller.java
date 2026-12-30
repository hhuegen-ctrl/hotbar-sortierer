package rucksack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Baumfaeller: Wer den untersten Stamm-Block eines Baums abbaut, bekommt den ganzen Baum (alle Staemme und Aeste). */
public final class TreeFeller {
    static final int MAX_LOGS = 400;
    private static boolean inited;

    private TreeFeller() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world instanceof ServerLevel sl && player instanceof ServerPlayer sp && !sp.isCreative()) {
                fell(sl, sp, pos, state);
            }
        });
    }

    /** Boden, auf dem Baeume wachsen: Erde, Gras, Podzol (Riesen-Dschungel/Fichte), Myzel, Schlamm, Moos, Wurzelerde, Grobe Erde. */
    static boolean isGround(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(Blocks.PODZOL) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT)
                || s.is(Blocks.MYCELIUM) || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.MUD) || s.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }

    /** Faellt den Baum, wenn pos der unterste Stamm-Block war. Gibt die Zahl der zusaetzlich gefaellten Stamm-Bloecke zurueck. */
    public static int fell(ServerLevel w, ServerPlayer p, BlockPos pos, BlockState broken) {
        if (!broken.is(BlockTags.LOGS) || !isGround(w.getBlockState(pos.below()))) {
            return 0;
        }
        List<BlockPos> logs = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(pos);
        seen.add(pos);
        int leaves = 0;
        Set<BlockPos> leafSeen = new HashSet<>();
        while (!todo.isEmpty() && logs.size() <= MAX_LOGS) {
            BlockPos c = todo.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        BlockPos n = c.offset(dx, dy, dz);
                        if (!seen.add(n)) {
                            continue;
                        }
                        BlockState s = w.getBlockState(n);
                        if (s.is(BlockTags.LOGS) && n.getY() >= pos.getY()) {
                            logs.add(n);
                            todo.add(n);
                        } else if (s.is(BlockTags.LEAVES) && !s.getValue(LeavesBlock.PERSISTENT) && leafSeen.add(n)) {
                            leaves++;
                        }
                    }
                }
            }
        }
        // Ein Baum hat Blaetter; Holzhaeuser und Stapel bleiben unangetastet
        if (logs.isEmpty() || logs.size() > MAX_LOGS || leaves < 4) {
            return 0;
        }
        int n = 0;
        for (BlockPos l : logs) {
            ItemStack tool = p.getMainHandItem();
            w.destroyBlock(l, true, p);
            n++;
            if (tool.isDamageableItem()) {
                tool.hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
                if (p.getMainHandItem().isEmpty()) {
                    break;
                }
            }
        }
        return n;
    }
}
