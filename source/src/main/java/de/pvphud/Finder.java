package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.*;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
/** Findet die nächste Struktur jeder eingeschalteten Art. Nur in eigenen Welten: gerechnet wird auf dem eingebauten Server, auf fremden Servern geht es absichtlich nicht. */
final class Finder {
    enum Kind {
        VILLAGE("Dorf", Items.EMERALD, 0xFFD54F, 0, false, "village_plains", "village_desert", "village_savanna", "village_snowy", "village_taiga"),
        OUTPOST("Plünderer-Turm", Items.CROSSBOW, 0xB0BEC5, 0, false, "pillager_outpost"), TREASURE("Schatz", Items.HEART_OF_THE_SEA, 0x4DD0E1, 0, false, "buried_treasure"),
        DESERT("Wüstentempel", Items.CHISELED_SANDSTONE, 0xFFCC80, 0, false, "desert_pyramid"), JUNGLE("Dschungeltempel", Items.MOSSY_COBBLESTONE, 0x81C784, 0, false, "jungle_pyramid"),
        MONUMENT("Ozeanmonument", Items.PRISMARINE_SHARD, 0x4DB6AC, 0, false, "monument"), MANSION("Waldanwesen", Items.DARK_OAK_LOG, 0xA1887F, 0, false, "mansion"),
        WRECK("Schiffswrack", Items.OAK_BOAT, 0xD7A86E, 0, false, "shipwreck", "shipwreck_beached"), RUIN("Ozeanruine", Items.CRACKED_STONE_BRICKS, 0x80CBC4, 0, false, "ocean_ruin_cold", "ocean_ruin_warm"),
        IGLOO("Iglu", Items.SNOW_BLOCK, 0xE1F5FE, 0, false, "igloo"), HUT("Hexenhütte", Items.CAULDRON, 0xBA68C8, 0, false, "swamp_hut"), TRAIL("Pfadruine", Items.BRUSH, 0xBCAAA4, 0, false, "trail_ruins"),
        PORTAL("Portalruine", Items.CRYING_OBSIDIAN, 0xB388FF, 0, false, "ruined_portal", "ruined_portal_desert", "ruined_portal_jungle", "ruined_portal_swamp", "ruined_portal_mountain", "ruined_portal_ocean", "ruined_portal_nether"),
        STRONGHOLD("Endportal", Items.ENDER_EYE, 0x66BB6A, 0, true, "stronghold"), CITY("Antike Stadt", Items.ECHO_SHARD, 0x26C6DA, 0, true, "ancient_city"), TRIAL("Prüfungskammer", Items.TRIAL_KEY, 0xFF8A65, 0, true, "trial_chambers"), MINE("Mine", Items.RAIL, 0xFFB74D, 0, true, "mineshaft", "mineshaft_mesa"),
        FORTRESS("Netherfestung", Items.NETHER_BRICKS, 0xE57373, 1, true, "fortress"), BASTION("Bastion", Items.GILDED_BLACKSTONE, 0xFFC400, 1, true, "bastion_remnant"), ENDCITY("Endstadt", Items.ELYTRA, 0xCE93D8, 2, false, "end_city");
        final String title; final Item icon; final int color, where; final boolean deep; final String[] ids;
        Kind(String t, Item i, int c, int where, boolean deep, String... ids) { title = t; icon = i; color = c; this.where = where; this.deep = deep; this.ids = ids; }
        boolean in(String dim) { int d = dim.equals("minecraft:the_nether") ? 1 : dim.equals("minecraft:the_end") ? 2 : 0; return where == d || this == PORTAL && d == 1; }
        boolean on() { return Config.get().structs.contains(name()); }
    }
    /** Ergebnis der Suche; box == null heißt: in der Nähe keine gefunden. */
    record Found(Kind kind, String dim, BoundingBox box, ChunkPos chunk, int fx, int fz) { String key() { return kind + "|" + dim + "|" + chunk.x + "|" + chunk.z; } double dist(double x, double z) { double a = Math.max(0, Math.max(box.minX() - x, x - box.maxX() - 1)), b = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ() - 1)); return Math.sqrt(a * a + b * b); } }
    private record Snap(String dim, int x, int z, Set<Kind> want) {} private static class Seen { Set<String> list = new TreeSet<>(); }
    static final Map<Kind, Found> found = new ConcurrentHashMap<>(); private static final Set<String> seen = ConcurrentHashMap.newKeySet(); private static volatile Snap snap; private static String world; private static int tick;
    static boolean own() { return Minecraft.getInstance().getSingleplayerServer() != null; }
    static boolean active() { return Config.get().structFind && own(); }
    private static java.nio.file.Path file() { return Config.DIR.resolve("strukturen").resolve(world + ".json"); }
    private static void save() { Seen s = new Seen(); s.list.addAll(seen); Config.write(file(), s); }
    static int count() { return seen.size(); }
    static void forget() { seen.clear(); found.clear(); if (world != null) save(); }
    static void tick(Minecraft mc) {
        if (mc.player == null || !active()) { snap = null; if (!own() || mc.player == null) { found.clear(); world = null; } return; }
        String k = Waypoints.worldKey(); if (!Objects.equals(k, world)) { world = k; found.clear(); seen.clear(); Seen s = Config.read(file(), Seen.class); if (s != null && s.list != null) { s.list.remove(null); seen.addAll(s.list); } }
        String dim = Waypoints.dim(); Set<Kind> want = EnumSet.noneOf(Kind.class); for (Kind x : Kind.values()) if (x.on() && x.in(dim)) want.add(x); found.keySet().removeIf(x -> !x.on());
        Vec3 p = mc.player.position(); if (++tick % 10 == 0) for (Kind x : want) { Found f = here(x); if (f != null && f.box != null && visited(mc, f, p)) { skip(x); PvpMod.msg(x.title + " besucht! Suche die nächste Stelle …"); Alerts.sound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, .5f, 1.4f); } }
        snap = new Snap(dim, mc.player.getBlockX(), mc.player.getBlockZ(), want);
    }
    static Found here(Kind k) { Found f = found.get(k); return f != null && f.dim.equals(Waypoints.dim()) ? f : null; }
    private static boolean visited(Minecraft mc, Found f, Vec3 p) {
        if (f.kind == Kind.TREASURE) return mc.screen instanceof AbstractContainerScreen<?> && f.dist(p.x, p.z) < 6; // erst wenn die Truhe offen ist
        return f.dist(p.x, p.z) < 3 && (!f.kind.deep || p.y > f.box.minY() - 4 && p.y < f.box.maxY() + 4);
    }
    /** Als besucht merken; danach wird sofort die nächste gesucht. */
    static void skip(Kind k) { Found f = found.remove(k); if (f != null && f.box != null) { seen.add(f.key()); save(); } }
    /** Die genaue Höhe steht erst fest, wenn der Ort geladen ist. Bis dahin liegt das Schild auf Augenhöhe. */
    static Vec3 spot(Minecraft mc, Found f, Vec3 eye) { int x = f.box.minX() + f.box.getXSpan() / 2, z = f.box.minZ() + f.box.getZSpan() / 2; double y = f.kind.deep ? f.box.minY() + f.box.getYSpan() / 2.0 : Math.abs(x - eye.x) < 1000 && mc.level.getChunkSource().getChunk(x >> 4, z >> 4, ChunkStatus.FULL, false) != null ? mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 2 : eye.y; return new Vec3(x + .5, y, z + .5); }
    static String info(Kind k) { if (!k.in(Waypoints.dim())) return k.where == 1 ? "Nur im Nether" : k.where == 2 ? "Nur im Ende" : "Nur in der Oberwelt"; Found f = here(k); var p = Minecraft.getInstance().player; return f == null || p == null ? "Suche …" : f.box == null ? "Keine in der Nähe" : Math.round(f.dist(p.getX(), p.getZ())) + " m entfernt"; }

    // ---- ab hier läuft alles im Server-Thread der eigenen Welt ----
    private static Job job; private static int turn; private static Object server;
    static void serverTick(MinecraftServer s) {
        if (server != s) { server = s; job = null; } Snap n = snap; if (n == null || n.want.isEmpty()) { job = null; return; } long end = System.nanoTime() + 3_000_000;
        if (job != null && (!n.want.contains(job.kind) || !n.dim.equals(job.dim))) job = null; if (job == null) job = next(s, n); if (job == null) return;
        try { do { if (job.step()) { Found f = job.best != null ? job.best : new Found(job.kind, job.dim, null, null, job.fx, job.fz); if (f.box == null || !seen.contains(f.key())) found.put(job.kind, f); job = null; return; } } while (System.nanoTime() < end); }
        catch (RuntimeException e) { PvpMod.LOG.warn("Struktur-Suche fehlgeschlagen: {}", job.kind, e); found.put(job.kind, new Found(job.kind, job.dim, null, null, job.fx, job.fz)); job = null; }
    }
    private static Job next(MinecraftServer s, Snap n) {
        Kind[] all = Kind.values(); for (int i = 0; i < all.length; i++) { Kind k = all[(turn + i) % all.length]; if (!n.want.contains(k)) continue; Found f = found.get(k);
            // Nach einem Stück Weg könnte eine andere näher sein.
            if (f != null && f.dim.equals(n.dim) && Math.hypot(n.x - f.fx, n.z - f.fz) < (f.box == null ? 1000 : 250)) continue; turn = (turn + i + 1) % all.length; ServerLevel l = s.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(n.dim))); return l == null ? null : new Job(l, k, n); }
        return null;
    }
    private static final class Job {
        final ServerLevel level; final Kind kind; final String dim; final int fx, fz; Found best; private double bestD = Double.MAX_VALUE; private int ring = -1, last = Integer.MAX_VALUE;
        private record Place(StructurePlacement p, List<Holder<Structure>> l) {} private record Cand(Place p, ChunkPos c, double d) {} private final List<Place> places = new ArrayList<>(); private final ArrayDeque<Cand> queue = new ArrayDeque<>();
        Job(ServerLevel l, Kind k, Snap n) {
            level = l; kind = k; dim = n.dim; fx = n.x; fz = n.z; var reg = l.registryAccess().lookupOrThrow(Registries.STRUCTURE); var st = l.getChunkSource().getGeneratorState(); Map<StructurePlacement, List<Holder<Structure>>> m = new LinkedHashMap<>();
            for (String id : k.ids) reg.get(ResourceKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace(id))).ifPresent(h -> { for (StructurePlacement p : st.getPlacementsForStructure(h)) m.computeIfAbsent(p, x -> new ArrayList<>()).add(h); }); m.forEach((p, h) -> places.add(new Place(p, h)));
        }
        private double d(ChunkPos c) { return Math.hypot(c.getMiddleBlockX() - fx, c.getMiddleBlockZ() - fz); }
        /** Ein kleiner Schritt; true, wenn die Suche fertig ist. */
        boolean step() {
            if (queue.isEmpty()) { if (places.isEmpty() || ring >= last) return true; if (!fill(++ring)) return true; if (queue.isEmpty()) return false; }
            Cand c = queue.poll(); if (c.d >= bestD) return false; if (c.p.p instanceof RandomSpreadStructurePlacement && !c.p.p.isStructureChunk(level.getChunkSource().getGeneratorState(), c.c.x, c.c.z)) return false;
            if (seen.contains(kind + "|" + dim + "|" + c.c.x + "|" + c.c.z)) return false; var man = level.structureManager();
            for (Holder<Structure> h : c.p.l) { if (man.checkStructurePresence(c.c, h.value(), c.p.p, false) == StructureCheckResult.START_NOT_PRESENT) continue;
                ChunkAccess a = level.getChunk(c.c.x, c.c.z, ChunkStatus.STRUCTURE_STARTS); StructureStart s = man.getStartForStructure(SectionPos.bottomOf(a), h.value(), a); if (s == null || !s.isValid()) continue;
                best = new Found(kind, dim, s.getBoundingBox(), c.c, fx, fz); bestD = c.d; last = Math.min(last, ring + 1); break; }
            return false;
        }
        /** Nächster Ring um den Startpunkt, von nah nach fern. */
        private boolean fill(int r) {
            List<Cand> l = new ArrayList<>(); boolean more = false; var st = level.getChunkSource().getGeneratorState(); int cx = fx >> 4, cz = fz >> 4;
            for (Place p : places) {
                if (p.p instanceof ConcentricRingsStructurePlacement q) { if (r == 0) { var x = st.getRingPositionsFor(q); if (x != null) for (ChunkPos c : x) l.add(new Cand(p, c, d(c))); more = true; } continue; }
                if (!(p.p instanceof RandomSpreadStructurePlacement q)) continue; int sp = q.spacing(); if (r > (sp < 8 ? 250 : Math.min(100, 1000 / sp))) continue; more = true;
                for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j += Math.abs(i) == r || r == 0 ? 1 : 2 * r) { ChunkPos c = q.getPotentialStructureChunk(st.getLevelSeed(), cx + sp * i, cz + sp * j); l.add(new Cand(p, c, d(c))); }
            }
            l.sort(Comparator.comparingDouble(Cand::d)); queue.addAll(l); return more;
        }
    }
}
