package rucksack;

import java.util.Map;
import java.util.Set;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.storage.LevelData;

/**
 * Neue Hardcore-Welt: Start mitten in einem Plains-Dorf. Direkt darunter liegt ein Stronghold-Portalraum
 * mit allen 12 Augen (Portal offen). Eingang: Falltuer im Boden mit Leiter.
 */
public final class VillageStart {
    public static AttachmentType<Boolean> DONE;
    private static boolean inited;
    /** Zuletzt gebauter Eingang (fuer Tests): Position ueber der Falltuer. */
    public static BlockPos lastShaft;

    private VillageStart() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        DONE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "village_start_done"),
                b -> b.persistent(Codec.BOOL).initializer(() -> false));
    }

    /** Wird beim allerersten Betreten einer Hardcore-Welt (zusammen mit dem Startpaket) aufgerufen. */
    public static void onFirstJoin(MinecraftServer server, ServerPlayer p) {
        ServerLevel ow = server.overworld();
        if (Boolean.TRUE.equals(ow.getAttached(DONE))) {
            return;
        }
        ow.setAttached(DONE, true);
        server.execute(() -> {
            try {
                run(server, p);
            } catch (Throwable t) {
                System.out.println("[Rucksack Plus] Dorf-Start fehlgeschlagen: " + t);
                t.printStackTrace(System.out);
            }
        });
    }

    /** Sucht das naechste Plains-Dorf, baut darunter den Portalraum und setzt den Spieler hinein. Gibt die Mitte zurueck oder null. */
    public static BlockPos run(MinecraftServer server, ServerPlayer p) {
        ServerLevel ow = server.overworld();
        Holder<Structure> village = ow.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.VILLAGE_PLAINS);
        BlockPos origin = ow.getRespawnData().pos();
        BlockPos found = ow.findNearestMapStructure(HolderSet.direct(village), origin, 100, false);
        if (found == null) {
            p.sendSystemMessage(Component.literal("Kein Plains-Dorf in der Naehe gefunden, du startest am normalen Spawnpunkt."));
            return null;
        }
        // Umgebung laden, damit das Dorf wirklich steht
        int ccx = found.getX() >> 4;
        int ccz = found.getZ() >> 4;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                ow.getChunk(ccx + dx, ccz + dz);
            }
        }
        int cx = found.getX();
        int cz = found.getZ();
        ChunkAccess chunk = ow.getChunk(ccx, ccz);
        for (Map.Entry<Structure, StructureStart> en : chunk.getAllStarts().entrySet()) {
            if (en.getKey() == village.value()) {
                BoundingBox bb = en.getValue().getBoundingBox();
                cx = (bb.minX() + bb.maxX()) / 2;
                cz = (bb.minZ() + bb.maxZ()) / 2;
            }
        }
        ow.getChunk(cx >> 4, cz >> 4);
        int spawnY = ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
        BlockPos shaft = findShaft(ow, cx, cz);
        lastShaft = shaft;
        buildStronghold(ow, new BlockPos(cx, shaft.getY(), cz), shaft);
        HardcoreStart.protect(ow, cx, cz);
        HardcoreStart.populate(ow, cx, cz, shaft);
        ow.setRespawnData(LevelData.RespawnData.of(Level.OVERWORLD, new BlockPos(cx, spawnY, cz), 0f, 0f));
        p.teleportTo(ow, cx + 0.5, spawnY, cz + 0.5, Set.of(), 0f, 0f, true);
        p.sendSystemMessage(Component.literal("Du startest in einem Dorf. Direkt darunter liegt ein Stronghold mit offenem End-Portal: Der Eingang ist eine Falltuer im Boden bei X " + shaft.getX() + " Y " + (shaft.getY() - 1) + " Z " + shaft.getZ() + " (Leiter nach unten)."));
        return new BlockPos(cx, spawnY, cz);
    }

    private static void set(ServerLevel w, int x, int y, int z, BlockState s) {
        w.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS | 16);
    }

    private static BlockState brick(int x, int y, int z) {
        int h = Math.floorMod(x * 31 + y * 17 + z * 13, 10);
        if (h < 6) {
            return Blocks.STONE_BRICKS.defaultBlockState();
        }
        return h < 8 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    }

    /** Portalraum 11x11 innen, 7 hoch, mit 12 Augen, dazu Schacht mit Leiter bis zur Falltuer. */
    /** Sucht eine freie Gelaendestelle (nichts gebaut darueber, ebene Nachbarn) im Raum, naechst zur Mitte. Gibt die Position ueber der Oberflaeche zurueck. */
    static BlockPos findShaft(ServerLevel w, int cx, int cz) {
        BlockPos best = null;
        int bestD = Integer.MAX_VALUE;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (Math.abs(dx) <= 3 && Math.abs(dz) <= 3) {
                    continue;                           // nicht ueber dem Portal selbst
                }
                int x = cx + dx;
                int z = cz + dz;
                int t = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (!natural(w.getBlockState(new BlockPos(x, t - 1, z)))) {
                    continue;
                }
                boolean ok = true;
                for (int ax = -1; ax <= 1 && ok; ax++) {
                    for (int az = -1; az <= 1 && ok; az++) {
                        int nt = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + ax, z + az);
                        ok = Math.abs(nt - t) <= 1 && natural(w.getBlockState(new BlockPos(x + ax, nt - 1, z + az)));
                    }
                }
                if (ok) {
                    int d = dx * dx + dz * dz;
                    if (d < bestD) {
                        bestD = d;
                        best = new BlockPos(x, t, z);
                    }
                }
            }
        }
        if (best == null) {
            best = new BlockPos(cx + 5, w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx + 5, cz + 5), cz + 5);
        }
        return best;
    }

    private static boolean natural(BlockState s) {
        return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.PODZOL)
                || s.is(Blocks.SAND) || s.is(Blocks.RED_SAND) || s.is(Blocks.STONE) || s.is(Blocks.GRAVEL)
                || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.SANDSTONE) || s.is(Blocks.TERRACOTTA) || s.is(Blocks.MYCELIUM);
    }

    static void buildStronghold(ServerLevel w, BlockPos centre, BlockPos shaft) {
        int cx = centre.getX();
        int cz = centre.getZ();
        int top = shaft.getY();                        // erster freier Block ueber dem Boden am Eingang
        int floor = Math.max(w.getMinY() + 12, top - 34);
        int ceil = floor + 8;
        // Huelle und Innenraum
        for (int x = cx - 6; x <= cx + 6; x++) {
            for (int z = cz - 6; z <= cz + 6; z++) {
                for (int y = floor; y <= ceil; y++) {
                    boolean shell = x == cx - 6 || x == cx + 6 || z == cz - 6 || z == cz + 6 || y == floor || y == ceil;
                    set(w, x, y, z, shell ? brick(x, y, z) : Blocks.AIR.defaultBlockState());
                }
            }
        }
        // Portal: 12 Rahmen mit Auge, 3x3 offenes Portal
        int py = floor + 1;
        for (int d = -1; d <= 1; d++) {
            frame(w, cx + d, py, cz - 2, Direction.SOUTH);
            frame(w, cx + d, py, cz + 2, Direction.NORTH);
            frame(w, cx - 2, py, cz + d, Direction.EAST);
            frame(w, cx + 2, py, cz + d, Direction.WEST);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(w, cx + dx, py, cz + dz, Blocks.END_PORTAL.defaultBlockState());
            }
        }
        // Fackeln an den Waenden
        for (int k : new int[] { -3, 3 }) {
            set(w, cx - 5, floor + 3, cz + k, Blocks.WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, Direction.EAST));
            set(w, cx + 5, floor + 3, cz + k, Blocks.WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, Direction.WEST));
            set(w, cx + k, floor + 3, cz - 5, Blocks.WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, Direction.SOUTH));
            set(w, cx + k, floor + 3, cz + 5, Blocks.WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, Direction.NORTH));
        }
        // Schacht in der Suedost-Ecke: Leiter von der Falltuer bis zum Raumboden
        int sx = shaft.getX();
        int sz = shaft.getZ();
        int groundTop = top - 1;                        // oberster fester Block
        for (int y = ceil; y <= groundTop; y++) {
            set(w, sx, y, sz, Blocks.AIR.defaultBlockState());
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int wx = sx + d.getStepX();
                int wz = sz + d.getStepZ();
                if (y > ceil && !(y == groundTop && false)) {
                    set(w, wx, y, wz, (y - ceil) % 8 == 4 ? Blocks.SEA_LANTERN.defaultBlockState() : brick(wx, y, wz));
                }
            }
        }
        // Ausnahmen oben: ueber dem Boden soll nichts Zusaetzliches stehen
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        for (int y = floor + 1; y <= groundTop; y++) {
            set(w, sx, y, sz, ladder);
        }
        set(w, sx, groundTop, sz, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, false)
                .setValue(TrapDoorBlock.HALF, net.minecraft.world.level.block.state.properties.Half.BOTTOM));
        // Stuetze fuer die Leiter auch im Raum (falls der Schacht mitten ueber dem Raum liegt)
        for (int y = floor + 1; y <= ceil; y++) {
            set(w, sx, y, sz + 1, brick(sx, y, sz + 1));
        }
        // direkt unter der Falltuer soll die Leiter wieder stehen
        set(w, sx, groundTop - 1, sz, ladder);
    }

    private static void frame(ServerLevel w, int x, int y, int z, Direction facing) {
        set(w, x, y, z, Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, facing).setValue(EndPortalFrameBlock.HAS_EYE, true));
    }
}
