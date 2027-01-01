package de.pvphud;
import java.util.*;
/** Sucht die billigste Reihenfolge am Amboss. Rechnet genau so wie Minecraft: Buch-Preis mal Stufe plus Strafe für jede frühere Arbeit. */
final class Anvil {
    /** Ein Buch: Name und Preis, wenn es geopfert wird. */
    record Book(String name, int cost) {} record Step(String left, String right, int cost, int leftMask, int rightMask) {} record Plan(List<Step> steps, int sum, int max) {}
    private record Node(long score, int sum, int max, int a, int wa, int b, int wb) {}
    private static int fee(int w) { return (1 << w) - 1; }
    /** Erfahrungspunkte für so viele Level; billige Schritte sind deshalb besser als ein teurer. */
    static long xp(int l) { return l <= 16 ? (long) l * l + 6L * l : l <= 31 ? Math.round(2.5 * l * l - 40.5 * l + 360) : Math.round(4.5 * l * l - 162.5 * l + 2220); }
    /** Bit 0 ist das Werkzeug, die Bücher danach. null, wenn es nicht ohne „Zu teuer“ geht. */
    static Plan best(String item, List<Book> books) {
        int n = books.size() + 1, full = (1 << n) - 1, W = 7; if (n < 2 || n > 11) return null; Node[][] d = new Node[full + 1][W]; int[] val = new int[full + 1]; for (int m = 1; m <= full; m++) for (int i = 1; i < n; i++) if ((m >> i & 1) == 1) val[m] += books.get(i - 1).cost; for (int i = 0; i < n; i++) d[1 << i][0] = new Node(0, 0, 0, 0, 0, 0, 0);
        for (int m = 1; m <= full; m++) { if (Integer.bitCount(m) < 2) continue; for (int r = m - 1 & m; r > 0; r = r - 1 & m) { if ((r & 1) == 1) continue; int l = m ^ r; for (int wl = 0; wl < W - 1; wl++) { Node a = d[l][wl]; if (a == null) continue; for (int wr = 0; wr < W - 1; wr++) { Node b = d[r][wr]; if (b == null) continue; int c = val[r] + fee(wl) + fee(wr); if (c >= 40) continue; int w = Math.max(wl, wr) + 1; long s = a.score + b.score + xp(c); if (d[m][w] == null || s < d[m][w].score) d[m][w] = new Node(s, a.sum + b.sum + c, Math.max(c, Math.max(a.max, b.max)), l, wl, r, wr); } } } }
        Node x = null; int w = 0; for (int i = 0; i < W; i++) if (d[full][i] != null && (x == null || d[full][i].score < x.score)) { x = d[full][i]; w = i; } if (x == null) return null; List<Step> out = new ArrayList<>(); walk(d, full, w, item, books, val, out); return new Plan(out, x.sum, x.max);
    }
    private static void walk(Node[][] d, int m, int w, String item, List<Book> books, int[] val, List<Step> out) { if (Integer.bitCount(m) < 2) return; Node n = d[m][w]; walk(d, n.a, n.wa, item, books, val, out); walk(d, n.b, n.wb, item, books, val, out); out.add(new Step(name(n.a, item, books), name(n.b, item, books), val[n.b] + fee(n.wa) + fee(n.wb), n.a, n.b)); }
    static String name(int m, String item, List<Book> b) { if ((m & 1) == 1) return item; List<String> l = new ArrayList<>(); for (int i = 1; i <= b.size(); i++) if ((m >> i & 1) == 1) l.add(b.get(i - 1).name); return String.join(" + ", l); }
}
