package rucksack;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** /rtp: zufaelliger sicherer Ort in der Oberwelt, im Nether oder im End. */
public final class Rtp {
    /** Reichweite um die Mitte (in der Oberwelt und im End; im Nether ein Achtel davon). */
    public static final int RADIUS = 25000;
    private static final long COOLDOWN_MS = 5000;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private Rtp() {
    }

    /** Nur fuer Tests: Wartezeit aufheben. */
    public static void clearCooldown(ServerPlayer p) {
        LAST.remove(p.getUUID());
    }

    public static boolean teleport(ServerPlayer p, ServerLevel w) {
        long now = System.currentTimeMillis();
        Long last = LAST.get(p.getUUID());
        if (last != null && now - last < COOLDOWN_MS) {
            p.sendSystemMessage(Component.literal("Bitte kurz warten (" + ((COOLDOWN_MS - (now - last)) / 1000 + 1) + " s).").withStyle(ChatFormatting.RED));
            return false;
        }
        BlockPos pos = find(w, w.getRandom());
        if (pos == null) {
            p.sendSystemMessage(Component.literal("Es wurde kein sicherer Ort gefunden. Versuch es gleich nochmal.").withStyle(ChatFormatting.RED));
            return false;
        }
        LAST.put(p.getUUID(), now);
        p.teleportTo(w, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), true);
        p.sendSystemMessage(Component.literal("Zufalls-Teleport nach " + Homes.dimName(w.dimension().identifier().toString())
                + ": X " + pos.getX() + " Y " + pos.getY() + " Z " + pos.getZ()).withStyle(ChatFormatting.GREEN));
        return true;
    }

    /** Sucht einen sicheren Standplatz (Fuesse). Null, wenn nach vielen Versuchen nichts passt. */
    public static BlockPos find(ServerLevel w, RandomSource r) {
        boolean nether = w.dimension() == Level.NETHER;
        double half = w.getWorldBorder().getSize() / 2 - 32;
        int radius = (int) Math.max(64, Math.min(nether ? RADIUS / 8 : RADIUS, half));
        int cx = (int) w.getWorldBorder().getCenterX();
        int cz = (int) w.getWorldBorder().getCenterZ();
        boolean end = w.dimension() == Level.END;
        for (int tries = 0; tries < 40; tries++) {
            int x;
            int z;
            if (end) {
                // Haupt-Insel oder die Aussen-Inseln (ab ca. 1000 Bloecke)
                double ang = r.nextDouble() * Math.PI * 2;
                double d = r.nextBoolean() ? 20 + r.nextDouble() * 50 : 1000 + r.nextDouble() * 1500;
                x = cx + (int) (Math.cos(ang) * d);
                z = cz + (int) (Math.sin(ang) * d);
            } else {
                x = cx + r.nextInt(radius * 2 + 1) - radius;
                z = cz + r.nextInt(radius * 2 + 1) - radius;
            }
            w.getChunk(x >> 4, z >> 4);
            BlockPos feet = nether ? netherSpot(w, x, z) : surfaceSpot(w, x, z);
            if (feet != null) {
                return feet;
            }
        }
        return null;
    }

    private static BlockPos surfaceSpot(ServerLevel w, int x, int z) {
        int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= w.getMinY() + 1) {
            return null;
        }
        return safe(w, new BlockPos(x, y, z)) ? new BlockPos(x, y, z) : null;
    }

    private static BlockPos netherSpot(ServerLevel w, int x, int z) {
        for (int y = 120; y > 35; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (safe(w, p)) {
                return p;
            }
        }
        return null;
    }

    /** Fuesse bei p: Boden darunter fest und ungefaehrlich, zwei Bloecke Platz, keine Fluessigkeit. */
    static boolean safe(ServerLevel w, BlockPos p) {
        BlockState ground = w.getBlockState(p.below());
        if (!ground.isFaceSturdy(w, p.below(), Direction.UP) || !ground.getFluidState().isEmpty()) {
            return false;
        }
        if (ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CACTUS) || ground.is(Blocks.CAMPFIRE) || ground.is(Blocks.SOUL_CAMPFIRE)
                || ground.is(Blocks.POWDER_SNOW) || ground.is(Blocks.BEDROCK) && p.getY() > 100) {
            return false;
        }
        for (int i = 0; i < 2; i++) {
            BlockPos q = p.above(i);
            BlockState s = w.getBlockState(q);
            if (!s.getCollisionShape(w, q).isEmpty() || !s.getFluidState().isEmpty() || s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE)
                    || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.WITHER_ROSE) || s.is(Blocks.COBWEB)) {
                return false;
            }
        }
        return true;
    }
}
