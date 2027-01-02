package de.pvphud;
import java.util.*;
/** Fünfzig Basen mit eingebauten Fallen: zehn Stile, fünf Arten. */
final class Forts {
    private static void base(List<Catalog.Entry> b, Gen g, String name) { for (var e : b) if (e.name.equals(name)) { e.build.accept(g); return; } throw new IllegalStateException(name); }
    /** Draht und Verstärker im Boden unter Teppich verstecken. */
    static void rugs(Gen g, String color) { for (var e : new ArrayList<>(g.m.entrySet())) { var p = e.getKey(); String n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(e.getValue().getBlock()).getPath(); if (p.y() == -1 && (n.equals("redstone_wire") || n.equals("repeater")) && !g.has(p.x(), 0, p.z())) g.set(p.x(), 0, p.z(), color + "_carpet"); } }
    private static void path(Gen g, int x, int z, int n, boolean slant) { Gen t = new Gen(); var p = Traps.flat(t, n, slant, "grass_block", "oak_pressure_plate", 0, Traps.TNT); g.add(t, x, 0, z, 2, p); }
    private static void bait(Gen g, int x, int z, String floor) { Gen t = new Gen(); var p = Traps.island(t, floor, true, Traps.TNT); g.add(t, x, 0, z, 0, p); }
    static List<Catalog.Entry> all(List<Catalog.Entry> b) {
        List<Catalog.Entry> l = new ArrayList<>(); String fill = " Die Werfer unten mit TNT füllen."; for (var s : Homes.S) {
            l.add(e("Trap-Haus", "Trap-Haus, " + s.name(), "Vor der Tür liegt ein 5x1 Flat Ground, drinnen steht eine Köder-Truhe auf einer Falltür. Du selbst gehst außen herum." + fill, g -> { base(b, g, "Haus, " + s.name() + ", groß"); path(g, 6, 17, 5, false); bait(g, 9, 7, s.floor()); }));
            l.add(e("Railgun-Bunker", "Railgun-Bunker, " + s.name(), "Wer durch die Tür kommt, tritt auf die Platte und steht genau vor der Railgun. " + Traps.RAIL, g -> { base(b, g, "Bunker, " + s.name() + ", groß"); Gen t = new Gen(); Parts.rail(t, 7, 76, s.wall()); g.add(t, -1, 0, 9, 0, new Traps.Probe(Traps.Check.KILL, 7, 0, 0, 7, 0, 0)); g.fill = "railgun"; g.box(3, 1, 9, 9, 1, 9, "air"); rugs(g, s.color()); }));
            l.add(e("TP-Basis", "TP-Basis, " + s.name(), "In der Mitte steht eine TP-Zelle. Lass Gegner zu dir teleportieren, drück den Knopf, und deine Perle holt dich raus. Vor dem Eingang liegt noch ein 3x1 Flat Ground." + fill, g -> { g.box(-5, -1, -3, 12, -1, 8, s.floor()).wall(-5, 0, -3, 12, 4, 8, s.wall()).box(-5, 5, -3, 12, 5, 8, s.roof()); for (int x : new int[]{-5, 12}) for (int z : new int[]{-3, 8}) g.box(x, 0, z, x, 4, z, s.post()); g.box(-2, 2, -3, 9, 2, -3, s.glass()); Gen t = new Gen(); Traps.tp(t, "obsidian", 8, Traps.TNT); g.add(t, 0, 0, 0, 0, new Traps.Probe(Traps.Check.KILL, 0, 0, 0, 0, 0, 0)); Homes.door(g, 5, 0, 8, s); Homes.light(g, 6, 4, 4); Homes.light(g, -3, 4, 4); g.set(11, 0, 5, "chest[facing=west]").set(11, 0, 4, "ender_chest[facing=west]").set(11, 0, 6, "crafting_table"); path(g, 5, 13, 3, false); rugs(g, s.color()); }));
            l.add(e("Trap-Burg", "Trap-Burg, " + s.name(), "Vor dem Tor liegt eine Pizza Trap, im Haus in der Mitte eine Köder-Truhe." + fill, g -> { base(b, g, "Burg, " + s.name() + ", groß"); path(g, 14, 31, 5, true); bait(g, 14, 15, s.floor()); }));
            l.add(e("Trap-Turm", "Trap-Turm, " + s.name(), "Vor der Tür ein 3x1 Flat Ground, unten im Turm eine Köder-Truhe." + fill, g -> { base(b, g, "Wohnturm, " + s.name() + ", groß"); path(g, 4, 13, 3, false); bait(g, 4, 5, s.floor()); })); }
        return l;
    }
    private static Catalog.Entry e(String fam, String name, String info, java.util.function.Consumer<Gen> b) { return new Catalog.Entry(1, "Basen mit Fallen", fam, name, info, 5, "", null, b); }
}
