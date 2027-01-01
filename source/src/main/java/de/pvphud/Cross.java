package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;
/** Selbst gemaltes Fadenkreuz: 15 x 15 Punkte, gespeichert als Text. Punkt = leer, 0-8 = Farbe, a = Farbe des Designs. */
final class Cross {
    static final int N = 15; static final int[] COLORS = {0xFFFFFF, 0x101318, 0xFF4D4D, 0xFF9F43, 0xFFE04D, 0x5CE06A, 0x3DE0FF, 0x4D7CFF, 0xFF6BD0}; static final String CODES = "012345678a"; static final float[] SIZES = {.5f, .75f, 1, 1.5f, 2};
    static final String[] NAMES = {"Kreuz", "Lücke", "Punkt", "Kreis", "X", "T-Form", "Ecken"}; private record Run(int x, int y, int w, char c) {} private static String cached; private static List<Run> runs = List.of();
    static String empty() { return ".".repeat(N * N); }
    static boolean valid(String s) { return s != null && s.matches("[.0-8a]{" + N * N + "}"); }
    static String preset(int p, char c) {
        StringBuilder b = new StringBuilder(empty()); for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) { int a = Math.abs(x - 7), d = Math.abs(y - 7); double r = Math.hypot(a, d);
            boolean on = switch (p) { case 0 -> a == 0 && d <= 4 || d == 0 && a <= 4; case 1 -> a == 0 && d >= 2 && d <= 5 || d == 0 && a >= 2 && a <= 5; case 2 -> a <= 1 && d <= 1; case 3 -> r > 4.4 && r < 5.5 || a + d == 0; case 4 -> a == d && a >= 1 && a <= 4; case 5 -> d == 0 && a >= 2 && a <= 5 || x == 7 && y >= 9 && y <= 12 || a + d == 0; default -> (a == 5 && d >= 3 && d <= 5 || d == 5 && a >= 3 && a <= 5) || a + d == 0; }; if (on) b.setCharAt(y * N + x, c); } return b.toString();
    }
    static int rgb(char c) { return c == 'a' ? Draw.ACCENT : 0xFF000000 | COLORS[c - '0']; }
    static boolean active() { Config c = Config.get(); return c.cross && !c.crossPix.equals(empty()); }
    /** Mitte auf dem normalen Fadenkreuz. */
    static void draw(GuiGraphics g, float cx, float cy, float s) {
        String t = Config.get().crossPix; if (!t.equals(cached)) { List<Run> l = new ArrayList<>(); for (int y = 0; y < N; y++) for (int x = 0; x < N; ) { char c = t.charAt(y * N + x); int w = 1; while (x + w < N && t.charAt(y * N + x + w) == c) w++; if (c != '.') l.add(new Run(x, y, w, c)); x += w; } runs = l; cached = t; }
        g.pose().pushMatrix(); g.pose().translate(cx, cy); g.pose().scale(s, s); g.pose().translate(-N / 2f, -N / 2f); for (Run r : runs) g.fill(r.x, r.y, r.x + r.w, r.y + 1, rgb(r.c)); g.pose().popMatrix();
    }
    static void hud(GuiGraphics g) { draw(g, (g.guiWidth() - 15) / 2 + 7.5f, (g.guiHeight() - 15) / 2 + 7.5f, SIZES[Config.get().crossSize]); }
}
