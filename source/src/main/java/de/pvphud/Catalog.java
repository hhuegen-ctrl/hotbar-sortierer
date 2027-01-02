package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;
/** Alle fertigen Pläne: 0 Traps, 1 Bases, 2 Anderes. Die Blöcke entstehen erst, wenn man sie braucht. */
final class Catalog {
    static final class Entry {
        final int cat, power; final String sub, fam, name, info, like; Traps.Probe probe; final Consumer<Gen> build; int w, h, d, sink, n;
        Entry(int cat, String sub, String fam, String name, String info, int power, String like, Traps.Probe probe, Consumer<Gen> build) { this.cat = cat; this.sub = sub; this.fam = fam; this.name = name; this.info = info; this.power = power; this.like = like; this.probe = probe; this.build = build; }
        boolean totem() { return probe != null && (probe.check() == Traps.Check.KILL || probe.check() == Traps.Check.CELL) || probe == null && cat == 0 && !fam.startsWith("Tropfstein") || sub.equals("Basen mit Fallen"); } List<Traps.Probe> probes() { return probe != null ? List.of(probe) : gen == null ? List.of() : gen.probes; }
        Gen gen; List<String> steps = List.of(); Plan.Bp make() { Gen g = new Gen(); build.accept(g); Plan.Bp p = g.make(name, info); gen = g; steps = List.copyOf(g.steps); if (!g.marks.isEmpty()) Plan.NOTES.put(p, g.marks.stream().map(k -> new Gen.Mark(k.x() + g.ox, k.y() + g.oy, k.z() + g.oz, k.text())).toList()); w = p.w(); h = p.h(); d = p.d(); sink = p.sink(); n = p.count(); return p; }
    }
    private static List<Entry> all; static volatile boolean ready; static synchronized List<Entry> all() { if (all == null) { List<Entry> l = new ArrayList<>(Traps.all()); List<Entry> b = Homes.bases(); l.addAll(Forts.all(b)); l.addAll(b); l.addAll(Homes.other()); all = l; } return all; }
    /** Größen im Hintergrund ausrechnen. */
    private static boolean started; static void warm() { if (started) return; started = true; Thread t = new Thread(() -> { for (Entry e : all()) { e.make(); e.gen = null; } ready = true; }, "PvP-Mod Pläne"); t.setDaemon(true); t.start(); }
    static Entry named(String n) { for (Entry e : all()) if (e.name.equals(n)) { if (e.steps.isEmpty()) e.make(); return e; } return null; }
    static int count(int cat) { int n = 0; for (Entry e : all()) if (e.cat == cat) n++; return n; }
    static Map<String, Integer> subs(int cat) { Map<String, Integer> m = new LinkedHashMap<>(); if (cat == 0) for (String s : Traps.SUBS) m.put(s, 0); for (Entry e : all()) if (e.cat == cat) m.merge(e.sub, 1, Integer::sum); return m; }
    // ---- Was passt auf diese Fläche? ----
    /** Die markierte Fläche: Ecke, Breite, Tiefe, freie Höhe darüber, Platz nach unten und der Boden. */
    record Area(BlockPos at, int w, int d, int up, int down, String floor) {} static Area area; record Hit(Entry e, int score, String why, boolean turn) {}
    static Area measure(BlockPos a, BlockPos b) {
        var mc = Minecraft.getInstance(); var lv = mc.level; int x0 = Math.min(a.getX(), b.getX()), z0 = Math.min(a.getZ(), b.getZ()), w = Math.abs(a.getX() - b.getX()) + 1, d = Math.abs(a.getZ() - b.getZ()) + 1, y = Math.max(a.getY(), b.getY()); var m = new BlockPos.MutableBlockPos(); int up = 40, sx = Math.max(1, w / 12), sz = Math.max(1, d / 12); Map<String, Integer> f = new HashMap<>();
        for (int x = x0; x < x0 + w; x += sx) for (int z = z0; z < z0 + d; z += sz) { int q = 0; while (q < up && lv.getBlockState(m.set(x, y + 1 + q, z)).canBeReplaced()) q++; if (q > 0 || w * d < 4) up = Math.min(up, q); f.merge(BuiltInRegistries.BLOCK.getKey(lv.getBlockState(m.set(x, y, z)).getBlock()).getPath(), 1, Integer::sum); }
        String floor = f.entrySet().stream().filter(e -> !e.getKey().equals("air")).max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("air"); return new Area(new BlockPos(x0, y, z0), w, d, up, y - lv.getMinY() - 1, floor);
    }
    /** Die besten zuerst; von jeder Bauart kommt erst eine dran, damit man viel Auswahl hat. */
    static List<Hit> best(int cat, Area a) {
        List<Hit> l = new ArrayList<>(); for (Entry e : all()) { if (e.cat != cat || e.w == 0) continue; boolean fit = e.w <= a.w && e.d <= a.d, turn = !fit && e.d <= a.w && e.w <= a.d; if (!fit && !turn || e.h - e.sink > a.up || e.sink > a.down) continue; int cover = 100 * e.w * e.d / (a.w * a.d), s = cover * 30 / 100 + e.power * 7 + (e.fam.equals("Flat Ground") || e.fam.equals("Pizza") ? 14 : 0); boolean ground = !e.like.isEmpty() && Pattern.compile(e.like).matcher(a.floor).find(); if (ground) s += 25; else if (!e.like.isEmpty()) s -= 15; if (e.n > 400) s -= 5; if (e.totem()) s += 20; l.add(new Hit(e, s, "Füllt " + cover + " %" + (ground ? ", passt zum Boden" : "") + (e.totem() ? ", gegen Totems" : ""), turn)); }
        l.sort(Comparator.comparingInt((Hit h) -> -h.score).thenComparing(h -> h.e.name)); return mix(l); }
    /** Von jeder Bauart erst eine, dann die zweite und so weiter. */
    static List<Hit> mix(List<Hit> l) { Map<String, Integer> seen = new HashMap<>(); Map<Hit, Integer> rank = new HashMap<>(); for (Hit h : l) rank.put(h, seen.merge(h.e.fam, 1, Integer::sum)); l.sort(Comparator.comparingInt(rank::get)); return l;
    }
    /** Stellt den Plan mitten auf die Fläche. */
    static void put(Entry e, Area a) { Plan.Bp p = e.make(); if (p.w() > a.w || p.d() > a.d) p = Plan.turn(p); Plan.show(p, a.at.offset((a.w - p.w()) / 2, 1 - p.sink(), (a.d - p.d()) / 2)); }
    // ---- Umgebung absuchen ----
    record Spot(Area a, Hit best, int dist) {} static List<Spot> spots = List.of(); static final int R = 50;
    /** Sucht in 50 Blöcken zu jeder Seite ebene Plätze auf deiner Höhe und die beste Trap dafür. */
    static List<Spot> scan(Minecraft mc) {
        var lv = mc.level; BlockPos p = mc.player.blockPosition(); int n = R * 2 + 1; int[][] h = new int[n][n], up = new int[n][n]; var m = new BlockPos.MutableBlockPos(); for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) { h[x][z] = Integer.MIN_VALUE; int wx = p.getX() + x - R, wz = p.getZ() + z - R; if (!lv.hasChunkAt(m.set(wx, 64, wz))) continue; for (int k = 0; k < 24; k++) { int y = p.getY() - 1 + (k % 2 == 0 ? -k / 2 : (k + 1) / 2); var s = lv.getBlockState(m.set(wx, y, wz)); if (!s.isSolidRender() || !lv.getBlockState(m.set(wx, y + 1, wz)).canBeReplaced() || !lv.getFluidState(m).isEmpty() || !lv.getBlockState(m.set(wx, y + 2, wz)).canBeReplaced()) continue; int q = 2; while (q < 16 && lv.getBlockState(m.set(wx, y + 1 + q, wz)).canBeReplaced()) q++; h[x][z] = y; up[x][z] = q; break; } }
        // Größtes ebenes Quadrat, dessen Ecke hier liegt
        int[][] q = new int[n][n]; List<int[]> c = new ArrayList<>(); for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) { if (h[x][z] == Integer.MIN_VALUE) continue; q[x][z] = 1; if (x > 0 && z > 0 && h[x - 1][z] == h[x][z] && h[x][z - 1] == h[x][z] && h[x - 1][z - 1] == h[x][z]) q[x][z] = Math.min(13, 1 + Math.min(q[x - 1][z - 1], Math.min(q[x - 1][z], q[x][z - 1]))); if (q[x][z] >= 3) c.add(new int[]{x, z, q[x][z]}); }
        c.sort(Comparator.comparingDouble(a -> -a[2] * 10 + Math.hypot(a[0] - a[2] / 2. - R, a[1] - a[2] / 2. - R) * .8)); boolean[][] used = new boolean[n][n]; List<Spot> l = new ArrayList<>(); Map<String, Integer> fam = new HashMap<>();
        for (int[] a : c) { if (l.size() >= 12) break; int x0 = a[0] - a[2] + 1, z0 = a[1] - a[2] + 1; boolean free = true; for (int x = x0; x <= a[0] && free; x++) for (int z = z0; z <= a[1]; z++) if (used[x][z]) { free = false; break; } if (!free) continue; int y = h[a[0]][a[1]], u = 40; for (int x = x0; x <= a[0]; x++) for (int z = z0; z <= a[1]; z++) u = Math.min(u, up[x][z] >= 16 ? 40 : up[x][z]); BlockPos at = new BlockPos(p.getX() + x0 - R, y, p.getZ() + z0 - R); Area t = measure(at, at.offset(a[2] - 1, 0, a[2] - 1)); t = new Area(t.at, t.w, t.d, u, t.down, t.floor); var hits = best(0, t); if (hits.isEmpty()) continue; Hit b = hits.get(0); for (Hit k : hits.subList(0, Math.min(12, hits.size()))) if (fam.getOrDefault(k.e.fam, 0) < fam.getOrDefault(b.e.fam, 0)) b = k; fam.merge(b.e.fam, 1, Integer::sum); for (int x = Math.max(0, x0 - 2); x <= Math.min(n - 1, a[0] + 2); x++) for (int z = Math.max(0, z0 - 2); z <= Math.min(n - 1, a[1] + 2); z++) used[x][z] = true; l.add(new Spot(t, b, (int) Math.hypot(at.getX() + a[2] / 2. - p.getX(), at.getZ() + a[2] / 2. - p.getZ()))); }
        l.sort(Comparator.comparingInt((Spot s) -> -s.best.score + s.dist / 2)); return l;
    }
    static void startScan(Minecraft mc) { if (mc.player == null) return; if (Plan.locked()) { PvpMod.msg("Auf HugoSMP sind Baupläne gesperrt"); return; } warm(); if (!ready) { PvpMod.msg("Ich messe noch die Traps aus, gleich nochmal drücken"); return; } PlanList.allow(null, () -> { spots = scan(mc); since = System.currentTimeMillis(); Alerts.sound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8f); mc.setScreen(new ScanScreen()); }); } static long since;
    /** Die gefundenen Plätze leuchten eine Minute lang in der Welt. */
    static void world() { if (spots.isEmpty() || System.currentTimeMillis() - since > 60_000 || Plan.cur != null) return; for (int i = 0; i < spots.size(); i++) { Area a = spots.get(i).a; int c = i == 0 ? 0xFF7BE38B : 0xFF6FC3FF; net.minecraft.gizmos.Gizmos.cuboid(new net.minecraft.world.phys.AABB(a.at.getX() + .05, a.at.getY() + 1.02, a.at.getZ() + .05, a.at.getX() + a.w - .05, a.at.getY() + 1.08, a.at.getZ() + a.d - .05), net.minecraft.gizmos.GizmoStyle.strokeAndFill(c, 3, c & 0xFFFFFF | 0x38000000)); } }
}
