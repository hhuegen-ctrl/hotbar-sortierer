package de.pvphud;
import java.util.*;
/** Bauteile der echten Traps: Kolben-Boden und Perlen-Kammer. Eigene Schaltungen, nach dem Prinzip der bekannten Traps. */
final class Parts {
    static final String CROSS = "redstone_wire[north=side,south=side,east=side,west=side]", W = "redstone_wire"; static String rep(int d, String f) { return "repeater[delay=" + d + ",facing=" + f + "]"; }
    /** Kolben-Boden: eine Reihe Felder. off[i] = Verschiebung der Reihe z = i nach Osten (0 = gerade, schräg = Pizza). Der Boden geht erst runter, dann zur Seite weg. */
    static void floor(Gen g, int[] off, String ground, String body) {
        int n = off.length; for (int z = 0; z < n; z++) { int o = off[z]; g.set(o, -1, z, ground).set(o, -2, z, "piston_head[facing=up,type=sticky]").set(o, -3, z, "sticky_piston[facing=up,extended=true]");
            g.set(o + 1, -1, z, ground).set(o + 2, -1, z, ground).set(o + 1, -2, z, "piston_head[facing=west,type=sticky]").set(o + 2, -2, z, "sticky_piston[facing=west,extended=true]").set(o + 1, -3, z, "piston_head[facing=west,type=sticky]").set(o + 2, -3, z, "sticky_piston[facing=west,extended=true]");
            g.set(o + 3, -2, z, "repeater[facing=east,delay=1,powered=true]").set(o + 3, -3, z, body).set(o + 4, -2, z, W + "[power=15]").set(o + 4, -3, z, body).set(o - 1, -2, z, W + "[power=15]").set(o - 1, -3, z, body); for (int x : new int[]{o - 1, o + 3, o + 4}) g.set(x, -1, z, ground);
            if (z > 0 && off[z] > off[z - 1]) g.set(o - 2, -2, z, W + "[power=15]").set(o - 2, -3, z, body).set(o - 2, -1, z, ground).set(o + 4, -2, z - 1, W + "[power=15]").set(o + 4, -3, z - 1, body).set(o + 4, -1, z - 1, ground); }
        // Schaltung am Nordende: Auslöser, Umkehrer, Verzögerung für die seitlichen Kolben
        int o = off[0], a = o - 1, b = o + 4, t = o + 1; g.set(a, -3, -1, body).set(b, -3, -1, body).set(a, -2, -1, W + "[power=15]").set(b, -2, -1, W + "[power=15]"); for (int x = a; x <= b; x++) { g.set(x, -4, -2, body).set(x, -3, -2, x == o + 3 ? "repeater[facing=west,delay=3,powered=true]" : W + "[power=15]").set(x, -2, -2, "dig").set(x, -1, -2, ground).set(x, -1, -1, ground); }
        g.set(t, -3, -3, "redstone_wall_torch[facing=south,lit=true]").set(t, -3, -4, body).set(t, -2, -3, "glass").set(t, -2, -4, W).set(t, -1, -3, ground).set(t, -1, -4, ground);
    }
    /** Wo der Auslöser der Kolben-Böden steht. */
    static int[] trigger(int[] off) { return new int[]{off[0] + 1, 0, -4}; }
    /** Perlen-Kammer: Die Perle schwebt in Blasen. Kommt das Signal, klappt die Falltür zu und die Perle holt dich her. Der Draht muss bei x-3 enden. */
    static void stasis(Gen g, int x, int y, int z, String w) { g.set(x - 2, y, z, w).set(x - 2, y + 1, z, "redstone_torch[lit=true]").set(x - 2, y + 2, z, w).box(x - 1, y, z, x - 1, y + 1, z, w).set(x - 1, y + 2, z, CROSS).box(x + 1, y, z, x + 1, y + 1, z, w).box(x, y, z - 1, x, y + 1, z - 1, w).box(x, y, z + 1, x, y + 1, z + 1, w).set(x, y - 1, z, "soul_sand").box(x, y, z, x, y + 1, z, "water").set(x, y + 2, z, "oak_trapdoor[half=bottom,open=true,powered=true,facing=east]"); }
}
