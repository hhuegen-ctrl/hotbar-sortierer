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
        final int cat, power; final String sub, fam, name, info, like; final Traps.Probe probe; private final Consumer<Gen> build; int w, h, d, sink, n;
        Entry(int cat, String sub, String fam, String name, String info, int power, String like, Traps.Probe probe, Consumer<Gen> build) { this.cat = cat; this.sub = sub; this.fam = fam; this.name = name; this.info = info; this.power = power; this.like = like; this.probe = probe; this.build = build; }
        Gen gen; Plan.Bp make() { Gen g = new Gen(); build.accept(g); Plan.Bp p = g.make(name, info); gen = g; w = p.w(); h = p.h(); d = p.d(); sink = p.sink(); n = p.count(); return p; }
    }
    private static List<Entry> all; static volatile boolean ready; static synchronized List<Entry> all() { if (all == null) { List<Entry> l = new ArrayList<>(Traps.all()); l.addAll(Homes.bases()); l.addAll(Homes.other()); all = l; } return all; }
    /** Größen im Hintergrund ausrechnen. */
    private static boolean started; static void warm() { if (started) return; started = true; Thread t = new Thread(() -> { for (Entry e : all()) { e.make(); e.gen = null; } ready = true; }, "PvP-Mod Pläne"); t.setDaemon(true); t.start(); }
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
        List<Hit> l = new ArrayList<>(); for (Entry e : all()) { if (e.cat != cat || e.w == 0) continue; boolean fit = e.w <= a.w && e.d <= a.d, turn = !fit && e.d <= a.w && e.w <= a.d; if (!fit && !turn || e.h - e.sink > a.up || e.sink > a.down) continue; int cover = 100 * e.w * e.d / (a.w * a.d), s = cover * 45 / 100 + e.power * 7; boolean ground = !e.like.isEmpty() && Pattern.compile(e.like).matcher(a.floor).find(); if (ground) s += 25; else if (!e.like.isEmpty()) s -= 15; if (e.n > 400) s -= 5; l.add(new Hit(e, s, "Füllt " + cover + " %" + (ground ? ", passt zum Boden" : ""), turn)); }
        l.sort(Comparator.comparingInt((Hit h) -> -h.score).thenComparing(h -> h.e.name)); return mix(l); }
    /** Von jeder Bauart erst eine, dann die zweite und so weiter. */
    static List<Hit> mix(List<Hit> l) { Map<String, Integer> seen = new HashMap<>(); Map<Hit, Integer> rank = new HashMap<>(); for (Hit h : l) rank.put(h, seen.merge(h.e.fam, 1, Integer::sum)); l.sort(Comparator.comparingInt(rank::get)); return l;
    }
    /** Stellt den Plan mitten auf die Fläche. */
    static void put(Entry e, Area a) { Plan.Bp p = e.make(); if (p.w() > a.w || p.d() > a.d) p = Plan.turn(p); Plan.show(p, a.at.offset((a.w - p.w()) / 2, 1 - p.sink(), (a.d - p.d()) / 2)); }
}
