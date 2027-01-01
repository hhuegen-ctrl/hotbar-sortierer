package de.pvphud;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.*;
public class Waypoint {
    public static final int[] COLORS = {0x4FC3F7, 0x66BB6A, 0xFFD54F, 0xFF8A65, 0xEF5350, 0xF06292, 0xBA68C8, 0xECEFF1};
    public static final String[] CATS = {"Base", "Struktur", "Trap"};
    public static final int[] CAT_COLORS = {0x4FC3F7, 0x66BB6A, 0xEF5350}, STEPS = {25, 50, 75, 100, 150, 200, 250, 300, 400, 500, 750, 1000, 0};
    /** Mit Freunden teilen; Zeitpunkt des Todes (nur beim Todespunkt, sonst 0). */
    public boolean share, fav; public String folder = ""; public long death;
    /** Nur für mitlaufende Freunde: Leben hinter der Entfernung. */
    transient String extra = ""; transient boolean friend;
    /** 0 Base, 1 Struktur, 2 Trap */
    public int cat = 1;
    public int cat() { return Math.max(0, Math.min(2, cat)); }
    public boolean inRange(Vec3 player) { if (death > 0) return true; int r = Config.get().ranges[cat()]; return r <= 0 || box().distanceToSqr(player) <= (double) r * r; }
    static void step(int cat, int dir) { int[] a = Config.get().ranges; int i = 0; while (i < STEPS.length - 1 && STEPS[i] != a[cat] && (a[cat] == 0 || STEPS[i] < a[cat])) i++; a[cat] = STEPS[Math.max(0, Math.min(STEPS.length - 1, i + dir))]; Config.save(); }
    public String name = "", note = "", dim = "";
    public int color = COLORS[0];
    public boolean visible = true;
    public int x1, y1, z1, x2, y2, z2;
    public static Waypoint of(BlockPos a, BlockPos b, String dim) {
        Waypoint w = new Waypoint(); w.dim = dim;
        w.x1 = Math.min(a.getX(), b.getX()); w.y1 = Math.min(a.getY(), b.getY()); w.z1 = Math.min(a.getZ(), b.getZ());
        w.x2 = Math.max(a.getX(), b.getX()); w.y2 = Math.max(a.getY(), b.getY()); w.z2 = Math.max(a.getZ(), b.getZ());
        return w;
    }
    public AABB box() { return new AABB(x1, y1, z1, x2 + 1, y2 + 1, z2 + 1); }
    public long blocks() { return (long) (x2 - x1 + 1) * (y2 - y1 + 1) * (z2 - z1 + 1); }
    public boolean contains(BlockPos p) { return p.getX() >= x1 && p.getX() <= x2 && p.getY() >= y1 && p.getY() <= y2 && p.getZ() >= z1 && p.getZ() <= z2; }
    public Vec3 top() { return new Vec3((x1 + x2 + 1) / 2.0, y2 + 1.45, (z1 + z2 + 1) / 2.0); }
    public String size() { return blocks() == 1 ? "1 Block" : (x2 - x1 + 1) + "×" + (y2 - y1 + 1) + "×" + (z2 - z1 + 1) + " (" + blocks() + " Blöcke)"; }
}
