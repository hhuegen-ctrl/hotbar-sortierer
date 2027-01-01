package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.*;
import java.util.*;
import java.util.function.Consumer;
/** Kisten-Sucher. In der eigenen Welt schaut er in alle Kisten der Nähe. Auf Servern kennt er nur, was man selbst schon geöffnet hat. */
final class Chests {
    static final int RANGE = 50; static class Store { int x, y, z; String dim; Map<String, Integer> items = new TreeMap<>(); BlockPos pos() { return new BlockPos(x, y, z); } } static class Data { List<Store> list = new ArrayList<>(); }
    record Spot(BlockPos pos, int count) {}
    private static Data data = new Data(); private static String world; private static BlockPos used, open; private static long usedAt; private static int slots, tick; private static Store live; static boolean remote;
    static Item item; static List<Spot> spots = List.of(); static int index; private static long until; static Path path;
    private static boolean own() { return !remote && Minecraft.getInstance().getSingleplayerServer() != null; }
    private static java.nio.file.Path file() { return Config.DIR.resolve("kisten").resolve(world + ".json"); }
    private static void load() { String k = Waypoints.worldKey(); if (k.equals(world)) return; world = k; data = Config.read(file(), Data.class); if (data == null || data.list == null) data = new Data(); data.list.removeIf(s -> s == null || s.dim == null || s.items == null); }
    static int known() { if (Minecraft.getInstance().level == null) return 0; load(); return data.list.size(); }
    static void forget() { load(); data.list.clear(); Config.write(file(), data); stop(); }
    private static boolean box(BlockState s) { Block b = s.getBlock(); return b instanceof ChestBlock || b instanceof BarrelBlock || b instanceof ShulkerBoxBlock || b instanceof EnderChestBlock; }
    /** Doppelkisten zählen als eine. */
    private static BlockPos first(Level l, BlockPos p) { BlockState s = l.getBlockState(p); if (s.getBlock() instanceof ChestBlock && s.getValue(ChestBlock.TYPE) != ChestType.SINGLE) { BlockPos o = p.relative(ChestBlock.getConnectedDirection(s)); return o.compareTo(p) < 0 ? o : p; } return p; }
    static void use(Level l, BlockPos p) { BlockState s = l.getBlockState(p); if (!box(s)) return; used = p.immutable(); usedAt = System.currentTimeMillis(); slots = s.getBlock() instanceof ChestBlock && s.getValue(ChestBlock.TYPE) != ChestType.SINGLE ? 54 : 27; }
    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { world = null; stop(); used = open = null; live = null; return; } tick++;
        if (mc.screen instanceof AbstractContainerScreen<?> s) {
            if (open == null && used != null && System.currentTimeMillis() - usedAt < 3000) { long n = s.getMenu().slots.stream().filter(x -> !(x.container instanceof Inventory)).count(); if (n == slots) { open = used; if (item != null && !spots.isEmpty() && (first(mc.level, open).equals(spots.get(index).pos) || open.equals(spots.get(index).pos))) { PvpMod.msg("Gefunden!"); Alerts.sound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, .5f, 1.5f); stop(); } } used = null; }
            if (open != null && Config.get().chests && tick % 4 == 0) { Store t = new Store(); BlockPos p = first(mc.level, open); boolean ender = mc.level.getBlockState(open).getBlock() instanceof EnderChestBlock; t.x = p.getX(); t.y = p.getY(); t.z = p.getZ(); t.dim = ender ? "ender" : Waypoints.dim(); for (var x : s.getMenu().slots) if (!(x.container instanceof Inventory)) count(x.getItem(), t.items); live = t; }
        } else if (open != null) { open = null; if (live != null) { load(); Store t = live; live = null; data.list.removeIf(x -> t.dim.equals("ender") ? x.dim.equals("ender") : x.dim.equals(t.dim) && x.x == t.x && x.y == t.y && x.z == t.z); if (!t.items.isEmpty()) data.list.add(t); while (data.list.size() > 4000) data.list.remove(0); Config.write(file(), data); } }
        if (item != null) { if (System.currentTimeMillis() > until || spots.isEmpty()) { stop(); return; } BlockPos p = spots.get(index).pos; if (mc.level.isLoaded(p) && !box(mc.level.getBlockState(p))) { PvpMod.msg("Die Kiste ist nicht mehr da"); data.list.removeIf(x -> x.pos().equals(p) && x.dim.equals(Waypoints.dim())); next(); return; } if (path != null) path.tick(mc); }
    }
    /** Zählt auch, was in Shulker-Kisten steckt. */
    private static void count(ItemStack s, Map<String, Integer> m) { if (s.isEmpty()) return; m.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount(), Integer::sum); var c = s.get(DataComponents.CONTAINER); if (c != null) for (ItemStack i : c.nonEmptyItems()) count(i, m); }
    /** Alle bekannten Kisten im Umkreis; die Antwort kommt im Spiel-Thread. */
    static void scan(Consumer<List<Store>> done) {
        Minecraft mc = Minecraft.getInstance(); load(); String dim = Waypoints.dim(); Vec3 me = mc.player.position(); BlockPos at = mc.player.blockPosition(); List<Store> l = new ArrayList<>(); if (!own()) { for (Store s : data.list) if (s.dim.equals(dim) && Vec3.atCenterOf(s.pos()).distanceTo(me) <= RANGE) l.add(s); }
        Store ender = null; for (Store s : data.list) if (s.dim.equals("ender")) ender = s; if (ender != null) { BlockPos e = null; for (BlockEntity b : near(mc.level, at)) if (b.getBlockState().getBlock() instanceof EnderChestBlock && (e == null || b.getBlockPos().distSqr(at) < e.distSqr(at))) e = b.getBlockPos(); if (e != null) { Store s = new Store(); s.x = e.getX(); s.y = e.getY(); s.z = e.getZ(); s.dim = dim; s.items = ender.items; l.add(s); } }
        if (!own()) { done.accept(l); return; } var sv = mc.getSingleplayerServer(); var key = mc.level.dimension();
        sv.execute(() -> { var lv = sv.getLevel(key); Map<BlockPos, Store> m = new LinkedHashMap<>(); if (lv != null) for (BlockEntity b : near(lv, at)) if (box(b.getBlockState()) && b instanceof Container c && !(b instanceof RandomizableContainer r && r.getLootTable() != null)) { BlockPos p = first(lv, b.getBlockPos()); Store s = m.computeIfAbsent(p, q -> { Store n = new Store(); n.x = q.getX(); n.y = q.getY(); n.z = q.getZ(); n.dim = dim; return n; }); for (int i = 0; i < c.getContainerSize(); i++) count(c.getItem(i), s.items); } mc.execute(() -> { l.addAll(m.values()); done.accept(l); }); });
    }
    /** Alles Bekannte: auf Servern der ganze Server, in der eigenen Welt die Umgebung. */
    static void all(Consumer<List<Store>> done) { load(); if (own()) scan(done); else done.accept(List.copyOf(data.list)); }
    private static List<BlockEntity> near(Level l, BlockPos p) { List<BlockEntity> o = new ArrayList<>(); for (int x = p.getX() - RANGE >> 4; x <= p.getX() + RANGE >> 4; x++) for (int z = p.getZ() - RANGE >> 4; z <= p.getZ() + RANGE >> 4; z++) if (l.hasChunk(x, z)) for (BlockEntity b : l.getChunk(x, z).getBlockEntities().values()) if (b.getBlockPos().distSqr(p) <= RANGE * RANGE) o.add(b); return o; }
    /** Taste gedrückt: Item in der Hand suchen; nochmal drücken zeigt die nächste Kiste. */
    static void key(Minecraft mc) { ItemStack s = mc.player.getMainHandItem(); if (item != null && (s.isEmpty() || s.is(item))) { next(); return; } if (s.isEmpty()) mc.setScreen(new ChestScreen(null)); else find(s.getItem()); }
    static void find(Item i) {
        String id = BuiltInRegistries.ITEM.getKey(i).toString(), name = new ItemStack(i).getHoverName().getString(); stop();
        scan(l -> { var p = Minecraft.getInstance().player; if (p == null) return; List<Spot> o = new ArrayList<>(); for (Store s : l) { int n = s.items.getOrDefault(id, 0); if (n > 0) o.add(new Spot(s.pos(), n)); } o.sort(Comparator.comparingDouble(s -> s.pos.distSqr(p.blockPosition()))); if (o.isEmpty()) { PvpMod.msg(own() ? "Keine Kiste mit " + name + " in der Nähe" : "Keine Kiste mit " + name + " bekannt. Öffne Kisten einmal, dann merke ich sie mir"); return; }
            item = i; spots = o; index = 0; until = System.currentTimeMillis() + 300_000; aim(); PvpMod.msg(name + " in " + o.size() + (o.size() == 1 ? " Kiste" : " Kisten") + " gefunden"); Alerts.sound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), .7f, 1.5f); });
    }
    private static void aim() { path = new Path(spots.get(index).pos); }
    static void next() { if (++index >= spots.size()) { stop(); PvpMod.msg("Suche beendet"); } else { aim(); PvpMod.msg("Kiste " + (index + 1) + " von " + spots.size()); } }
    static void stop() { item = null; spots = List.of(); index = 0; path = null; }
    /** Kiste leuchtet durch Wände, dazu die Linie am Boden. */
    static void world(Minecraft mc) {
        if (item == null || spots.isEmpty()) return; BlockPos p = spots.get(index).pos; AABB b = new AABB(p); BlockState s = mc.level.getBlockState(p); if (s.getBlock() instanceof ChestBlock && s.getValue(ChestBlock.TYPE) != ChestType.SINGLE) b = b.minmax(new AABB(p.relative(ChestBlock.getConnectedDirection(s)))); float a = .55f + .35f * (float) Math.sin(net.minecraft.util.Util.getMillis() % 100000 / 250.0);
        boolean glow = Config.get().chestGlow; top(Gizmos.cuboid(b.inflate(.03), GizmoStyle.strokeAndFill(Draw.alpha(Draw.ACCENT, 1), 3, Draw.alpha(Draw.ACCENT, .25f * a))), glow); if (path != null) path.draw(mc);
    }
    private static void top(GizmoProperties p, boolean on) { if (on) p.setAlwaysOnTop(); }
    static Waypoint label() { Waypoint w = new Waypoint(); w.name = new ItemStack(item).getHoverName().getString() + " x" + spots.get(index).count; w.color = Draw.ACCENT & 0xFFFFFF; w.friend = true; return w; }

    /** Sucht einen begehbaren Weg (A*), jeden Tick ein Stück, damit nichts ruckelt. */
    static final class Path {
        final BlockPos goal; List<BlockPos> way = List.of(); boolean done, direct; private record Node(BlockPos p, double f) {} private PriorityQueue<Node> heap; private Map<BlockPos, BlockPos> from; private Map<BlockPos, Double> cost; private int seen; private long at;
        Path(BlockPos g) { goal = g; }
        private void start(Minecraft mc) { BlockPos s = mc.player.blockPosition(); for (int i = 0; i < 4 && !stand(mc.level, s); i++) s = s.below(); if (!stand(mc.level, s)) s = mc.player.blockPosition(); heap = new PriorityQueue<>(Comparator.comparingDouble(Node::f)); from = new HashMap<>(); cost = new HashMap<>(); seen = 0; heap.add(new Node(s, 0)); cost.put(s, 0.0); at = System.currentTimeMillis(); }
        private double h(BlockPos p) { return Math.sqrt(p.distSqr(goal)); }
        private static boolean free(Level l, BlockPos p) { BlockState s = l.getBlockState(p); if (s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock) return true; var c = s.getCollisionShape(l, p); return c.isEmpty() && !s.is(Blocks.LAVA) && !s.is(Blocks.FIRE); }
        private static boolean low(Level l, BlockPos p) { var c = l.getBlockState(p).getCollisionShape(l, p); return !c.isEmpty() && c.max(Direction.Axis.Y) <= .6; }
        private static boolean swim(Level l, BlockPos p) { BlockState s = l.getBlockState(p); return s.getFluidState().is(net.minecraft.tags.FluidTags.WATER) || s.is(net.minecraft.tags.BlockTags.CLIMBABLE); }
        static boolean stand(Level l, BlockPos p) { if (!free(l, p.above())) return false; if (low(l, p)) return true; if (!free(l, p)) return false; if (swim(l, p)) return true; var c = l.getBlockState(p.below()).getCollisionShape(l, p.below()); return !c.isEmpty() && c.max(Direction.Axis.Y) > .6 && c.max(Direction.Axis.Y) <= 1; }
        void tick(Minecraft mc) {
            if (!done) { if (heap == null) start(mc); step(mc.level, 1200); return; } long now = System.currentTimeMillis(); if (now - at < 1500) return; BlockPos p = mc.player.blockPosition(); double d = way.stream().mapToDouble(x -> x.distSqr(p)).min().orElse(0); if (direct ? now - at > 5000 : d > 9) { done = false; heap = null; }
        }
        private void step(Level l, int n) {
            while (n-- > 0) { Node c = heap.poll(); if (c == null || ++seen > 30000) { done = direct = true; way = List.of(); heap = null; return; } BlockPos p = c.p; double k = cost.get(p); if (c.f - h(p) > k + 1e-6) continue;
                if (Math.abs(p.getX() - goal.getX()) + Math.abs(p.getZ() - goal.getZ()) <= 1 && p.getY() - goal.getY() <= 1 && goal.getY() - p.getY() <= 2) { List<BlockPos> w = new ArrayList<>(); for (BlockPos q = p; q != null; q = from.get(q)) w.add(q); Collections.reverse(w); way = w; done = true; direct = false; heap = null; return; }
                for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos q = p.relative(d); if (stand(l, q)) add(p, q, k + 1); else if (stand(l, q.above()) && free(l, p.above(2))) add(p, q.above(), k + 1.6); else if (free(l, q) && free(l, q.above())) for (int i = 1; i <= 3; i++) { BlockPos b = q.below(i); if (stand(l, b)) { add(p, b, k + 1 + i * .5); break; } if (!free(l, b)) break; } }
                if (swim(l, p)) { if (stand(l, p.above())) add(p, p.above(), k + 1.5); if (stand(l, p.below())) add(p, p.below(), k + 1.2); } else if (swim(l, p.below()) && stand(l, p.below())) add(p, p.below(), k + 1.2); }
        }
        private void add(BlockPos a, BlockPos b, double k) { if (k < cost.getOrDefault(b, Double.MAX_VALUE)) { cost.put(b, k); from.put(b, a); heap.add(new Node(b, k + h(b))); } }
        void draw(Minecraft mc) {
            List<Vec3> v = new ArrayList<>(); if (direct || way.isEmpty()) { if (!done) return; v.add(mc.player.position().add(0, .2, 0)); v.add(Vec3.atCenterOf(goal)); } else { BlockPos p = mc.player.blockPosition(); int s = 0; double best = Double.MAX_VALUE; for (int i = 0; i < way.size(); i++) { double d = way.get(i).distSqr(p); if (d <= best) { best = d; s = i; } } for (int i = s; i < way.size(); i++) v.add(Vec3.atBottomCenterOf(way.get(i)).add(0, .12, 0)); v.add(Vec3.atCenterOf(goal)); }
            float t = net.minecraft.util.Util.getMillis() % 1200 / 1200f; for (int i = 0; i + 1 < v.size(); i++) { float w = (i / 8f - t + 1) % 1; int c = Draw.mix(Draw.ACCENT, Draw.ACCENT2, .5f + .5f * (float) Math.sin(i * .4)); if (Config.get().chestGlow) Gizmos.line(v.get(i), v.get(i + 1), Draw.alpha(c, .35f), 3).setAlwaysOnTop(); Gizmos.line(v.get(i), v.get(i + 1), Draw.alpha(w < .2f ? 0xFFFFFF : c, 1), 5); }
        }
    }
    static Item item(String id) { Identifier i = Identifier.tryParse(id); return i == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(i); }
}
