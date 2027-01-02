package de.pvphud;
import java.util.*;
/** Railgun, die sich selbst lädt: Kisten oben, Hebel zum Nachladen. Das Opfer steht bei 0,0,0, die Loren 8 Blöcke weiter westlich. */
final class Guns {
    static final int L = 8; static int total = 38, carts = 50; private static final String W = "redstone_wire";
    /** Ein Lauf. pre = Verzögerung in Redstone-Takten (1 bis 12), flip spiegelt die Seite der Schaltung. */
    static void gun(Gen o, int r, boolean flip, int pre, String w) {
        Gen g = new Gen() { @Override Gen set(int x, int y, int z, String s) { return super.set(x - L, y, flip ? -z : z, flip ? swap(s) : s); } @Override Gen box(int x0, int y0, int z0, int x1, int y1, int z1, String s) { return super.box(x0 - L, y0, flip ? -z0 : z0, x1 - L, y1, flip ? -z1 : z1, flip ? swap(s) : s); } };
        // Lauf: Loren bei 0, Pfeil auf der Falltür bei 2
        g.box(-1, -1, 0, L - 1, -1, 0, w).box(-1, 0, 0, -1, 1, 0, w).box(-1, 0, -1, 3, 1, -1, w).box(-1, 0, 1, 3, 1, 1, w).box(3, 0, -1, L - 1, 0, -1, w).box(3, 0, 1, L - 1, 0, 1, w).box(3, 1, 0, L - 1, 1, 0, w).set(1, 2, 0, w).set(1, 1, 0, "obsidian");
        g.set(0, 0, 0, "activator_rail[shape=north_south,waterlogged=true]").set(1, 0, 0, "water").box(3, 0, 0, L - 1, 0, 0, "dig").set(2, 0, 0, "oak_trapdoor[half=bottom,open=false,powered=false,facing=north]");
        // Kisten, Trichter und Werfer
        g.set(0, 2, 0, "dispenser[facing=down]").set(0, 3, 0, "hopper[facing=down]").set(0, 4, 0, "chest[facing=south,type=left]").set(-1, 4, 0, "chest[facing=south,type=right]").set(2, 1, 0, "dispenser[facing=down]").set(2, 2, 0, "hopper[facing=down]").set(2, 3, 0, "chest[facing=south]");
        // Schutz: Wasser über den Loren schluckt die Explosion. Der Hebel nimmt es beim Laden weg und stellt es wieder hin
        g.set(0, 1, 0, "water[level=1]").set(-1, 1, 0, "water").set(-1, 2, 0, w).set(-2, 1, 0, "dispenser[facing=east]").set(-3, 1, 0, "observer[facing=west]").set(-4, 0, 0, w).set(-4, 1, 0, "lever[face=floor,facing=west,powered=true]");
        // Takt zum Nachladen: Hebel aus = lädt
        g.box(-5, -1, -2, -2, -1, 2, w).set(-4, 0, 1, "redstone_wall_torch[facing=south,lit=false]").set(-5, 0, 1, W).set(-5, 0, 0, Parts.rep(4, "south")).box(-5, 0, -2, -5, 0, -1, W).set(-4, 0, -2, W).set(-4, 0, -1, Parts.rep(1, "north"));
        g.set(-3, 0, 1, Parts.rep(4, "west")).box(-2, 0, 1, -2, 0, 2, W).set(-1, 0, 2, W).set(-1, -1, 2, w).set(0, 0, 2, w).set(0, 1, 2, W).set(0, 2, 1, W);
        // Auslöser: vom Feld unter dem Opfer
        g.box(L, -3, -3, L, -3, 0, w).box(L, -2, -3, L, -2, 0, W).box(4, -3, -3, L, -3, -3, w); int left = pre; for (int x = L - 1; x >= 5; x--) { int d = Math.min(4, left); left -= d; g.set(x, -2, -3, d == 0 ? W : Parts.rep(d, "east")); } g.set(4, -2, -3, W);
        g.box(-6, -2, -3, 3, -2, -3, w).box(0, -1, -3, 3, -1, -3, W).set(0, -1, -2, w).set(0, 0, -2, W).box(-1, -2, -1, 1, -1, 1, "obsidian").box(-1, 0, -1, 1, 0, -1, "obsidian").box(-1, 0, 1, 1, 0, 1, "obsidian").set(-1, 0, 0, "obsidian").box(-1, 1, 1, 1, 1, 1, "obsidian").box(-1, 1, -1, 1, 1, -1, "obsidian");
        g.set(3, -1, -2, w).set(3, 0, -2, W).set(2, 0, -2, w).set(2, 1, -2, W).set(2, 2, -1, W);
        // Kette, die den Pfeil im richtigen Moment loslässt
        int[] d = new int[11]; int rest = total; for (int i = 1; i <= 10; i++) { d[i] = Math.max(1, Math.min(4, rest - (10 - i))); rest -= d[i]; }
        g.box(-7, -2, -3, -7, -2, 4, w).box(-7, -1, -3, -7, -1, 4, W).set(-6, -1, -3, W).set(-6, -1, 4, W).set(-6, -2, -2, w).set(-6, -1, -2, W).box(-7, -2, 4, 2, -2, 4, w); for (int i = 1; i <= 5; i++) g.set(-i, -1, -3, Parts.rep(d[i], "east")); g.set(-5, -1, 4, W); for (int i = 1; i <= 4; i++) g.set(-5 + i, -1, 4, Parts.rep(d[5 + i], "west")); g.box(0, -1, 4, 2, -1, 4, W).box(2, -2, 1, 2, -2, 3, w).set(2, -1, 3, Parts.rep(d[10], "south")).box(2, -1, 1, 2, -1, 2, W);
        g.set(4, -1, -3, "dig").set(3, 0, -3, "dig").set(0, 0, -3, "dig").set(3, 1, -2, "dig").set(2, 2, -2, "dig").set(2, 3, -1, "dig");
        g.mark(-1, 4, 0, "Kiste: 54 TNT-Loren").mark(2, 3, 0, "Kiste: Pfeile").mark(-4, 2, 0, "Lade-Hebel"); o.fill = "auto"; o.add(g, 0, 0, 0, r);
    }
    private static String swap(String s) { return s.contains("type=left") ? s.replace("type=left", "type=right").replace("facing=south", "facing=north") : s.contains("type=right") ? s.replace("type=right", "type=left").replace("facing=south", "facing=north") : s.contains("facing=north") ? s.replace("facing=north", "facing=south") : s.replace("facing=south", "facing=north"); }
    /** Zelle aus drei Läufen: West, Nord und Süd, kurz nacheinander. Das Signal kommt vom Feld 0,-1,0. */
    static void triple(Gen g, String w, int[] pre) { gun(g, 0, false, pre[0], w); gun(g, 1, false, pre[1], w); gun(g, 3, true, pre[2], w); g.set(0, -1, 0, w).box(1, 0, 0, 1, 1, 0, w).box(0, 0, 0, 0, 1, 0, "dig"); }
    static final int[] PRE = {1, 7, 12};
    static final String[] LOAD = {"Nachladen: In jede der drei großen Kisten 54 TNT-Loren legen, also ganz voll machen. In die drei kleinen Kisten kommen Pfeile.", "In den Werfer neben dem Hebel gehört ein leerer Eimer. Er nimmt das Schutz-Wasser beim Laden weg.", "Alle drei Lade-Hebel umlegen und eine Minute warten, bis es nicht mehr klackert. Dann alle Hebel zurücklegen. Fertig geladen!", "Nach jedem Schuss nur neue Loren in die Kisten und wieder laden. Solange der Auslöser noch an ist, lädt sie zur Sicherheit nicht.", "Wichtig: Beim Laden ist das Schutz-Wasser weg. In dieser Minute darf keiner die Trap auslösen, sonst sprengt sie sich selbst."};
    /** Gang mit Köder: Er läuft zur Truhe, hinter ihm schließt ein Kolben, dann feuern drei Läufe. */
    static Traps.Probe hall(Gen g, String w, String floor) {
        triple(g, w, PRE); g.set(0, 0, 0, "stone_pressure_plate").set(0, 2, 0, w).set(-1, 1, 0, "chest[facing=east]"); g.box(1, -1, 0, 6, -1, 0, floor).box(1, 0, -1, 6, 2, -1, w).box(1, 0, 1, 6, 2, 1, w).box(2, 2, 0, 6, 2, 0, w).box(1, 0, 0, 6, 1, 0, "dig").set(1, 2, 0, "deepslate_tiles").set(1, 3, 0, "sticky_piston[facing=down]");
        g.box(1, -3, 0, 4, -3, 0, w).box(1, -2, 0, 4, -2, 0, W).box(4, -3, 1, 4, -3, 2, w).set(4, -2, 1, Parts.rep(4, "north")).set(4, -2, 2, W).set(4, -2, 3, w).set(4, -1, 3, "redstone_torch[lit=true]").set(4, 0, 3, w).set(4, 1, 3, "redstone_torch[lit=false]").set(4, 2, 2, w).set(4, 2, 3, w).box(4, 3, 0, 4, 3, 3, W).box(2, 3, 0, 3, 3, 0, W);
        g.mark(6, 1, 0, "Hier kommt er rein").mark(0, 1, 0, "Platte: löst aus").mark(-1, 1, 0, "Köder-Truhe"); return new Traps.Probe(Traps.Check.KILL, 0, 0, 0, 0, 0, 0, 7, 0, true);
    }
}
