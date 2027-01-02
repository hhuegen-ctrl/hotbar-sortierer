package de.pvphud;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
/** Kleiner Baukasten für Pläne. y = 0 ist die erste Lage über dem Boden, y = -1 der Boden selbst. */
class Gen {
    /** Hier muss man graben: das Feld soll leer sein. */
    static final BlockState DIG = Blocks.STRUCTURE_VOID.defaultBlockState(); private static final Map<String, BlockState> C = new ConcurrentHashMap<>();
    static BlockState st(String s) { return s.equals("dig") ? DIG : C.computeIfAbsent(s, k -> { BlockState b = Plan.parse("minecraft:" + k); if (b.isAir() && !k.equals("air")) throw new IllegalStateException("Block unbekannt: " + k); return b; }); }
    record P(int x, int y, int z) {} final Map<P, BlockState> m = new HashMap<>(); String fill = ""; final List<Traps.Probe> probes = new ArrayList<>();
    /** Beschriftung im Test und Anleitung in Schritten. */
    record Mark(int x, int y, int z, String text) {} final List<Mark> marks = new ArrayList<>(); final List<String> steps = new ArrayList<>(); /** Wo man zum Schlagen steht und wo der Backup-Auslöser sitzt. */ int[] stand, backup;
    Gen mark(int x, int y, int z, String t) { marks.add(new Mark(x, y, z, t)); return this; }
    /** Graben, aber nichts überschreiben, was schon geplant ist. */
    Gen hollow(int x0, int y0, int z0, int x1, int y1, int z1) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) m.putIfAbsent(new P(x, y, z), DIG); return this; }
    Gen set(int x, int y, int z, String s) { m.put(new P(x, y, z), st(s)); return this; }
    Gen box(int x0, int y0, int z0, int x1, int y1, int z1, String s) { BlockState b = st(s); for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) m.put(new P(x, y, z), b); return this; }
    /** Nur die vier Wände. */
    Gen wall(int x0, int y0, int z0, int x1, int y1, int z1, String s) { return box(x0, y0, z0, x1, y1, z0, s).box(x0, y0, z1, x1, y1, z1, s).box(x0, y0, z0, x0, y1, z1, s).box(x1, y0, z0, x1, y1, z1, s); }
    boolean has(int x, int y, int z) { BlockState b = m.get(new P(x, y, z)); return b != null && !b.isAir(); }
    Gen door(int x, int y, int z, String d, String f) { return set(x, y, z, d + "_door[half=lower,facing=" + f + "]").set(x, y + 1, z, d + "_door[half=upper,facing=" + f + "]"); }
    /** Bett: Fußende hier, Kopfende in Blickrichtung. */
    Gen bed(int x, int y, int z, String c, String f) { int dx = f.equals("east") ? 1 : f.equals("west") ? -1 : 0, dz = f.equals("south") ? 1 : f.equals("north") ? -1 : 0; return set(x, y, z, c + "_bed[part=foot,facing=" + f + "]").set(x + dx, y, z + dz, c + "_bed[part=head,facing=" + f + "]"); }
    int ox, oy, oz;
    Plan.Bp make(String name, String info) {
        int[] lo = {9999, 9999, 9999}, hi = {-9999, -9999, -9999}; for (var e : m.entrySet()) { if (e.getValue().isAir()) continue; P p = e.getKey(); lo[0] = Math.min(lo[0], p.x); lo[1] = Math.min(lo[1], p.y); lo[2] = Math.min(lo[2], p.z); hi[0] = Math.max(hi[0], p.x); hi[1] = Math.max(hi[1], p.y); hi[2] = Math.max(hi[2], p.z); } lo[1] = Math.min(lo[1], 0);
        ox = -lo[0]; oy = -lo[1]; oz = -lo[2]; int w = hi[0] - lo[0] + 1, h = hi[1] - lo[1] + 1, d = hi[2] - lo[2] + 1; BlockState[] b = new BlockState[w * h * d]; Arrays.fill(b, Blocks.AIR.defaultBlockState()); m.forEach((p, s) -> { if (!s.isAir()) b[((p.y + oy) * d + p.z + oz) * w + p.x + ox] = s; }); return new Plan.Bp(name, info, w, h, d, b, oy, fill);
    }
    /** Setzt etwas anderes hinein, um r Vierteldrehungen gedreht. */
    Gen add(Gen o, int dx, int dy, int dz, int r, Traps.Probe... pr) { Rotation q = Rotation.values()[r]; o.m.forEach((p, s) -> { int[] t = turn(p.x, p.z, r); m.put(new P(t[0] + dx, p.y + dy, t[1] + dz), s.rotate(q)); }); for (var p : pr) { int[] v = turn(p.vx(), p.vz(), r), t = turn(p.tx(), p.tz(), r); int[] s = turn(p.sx(), p.sz(), r); probes.add(new Traps.Probe(p.check(), v[0] + dx, p.vy() + dy, v[1] + dz, t[0] + dx, p.ty() + dy, t[1] + dz, s[0] + dx, s[1] + dz, p.run())); } for (Mark k : o.marks) { int[] t = turn(k.x, k.z, r); marks.add(new Mark(t[0] + dx, k.y + dy, t[1] + dz, k.text)); } if (!o.fill.isEmpty()) fill = o.fill; return this; }
    private static int[] turn(int x, int z, int r) { for (int i = 0; i < r; i++) { int t = x; x = -z; z = t; } return new int[]{x, z}; }
}
