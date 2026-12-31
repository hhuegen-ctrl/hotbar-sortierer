package de.pvphud;
import java.util.*;
/** Einzelne Nachricht an Freunde: "ping" (Zeichen setzen) oder "wp" (geteilte Waypoints, in Teilen). Kommt aus dem Internet: alles prüfen. */
class FriendEvent {
    int v = 1; long t; String k, srv, dim; int x, y, z; boolean foe; long rev; int i, n; List<Waypoint> list;
    static String text(String s, int max) { if (s == null) return ""; s = s.replaceAll("[\\p{Cntrl}§]", " ").strip(); return s.length() > max ? s.substring(0, max) : s; }
    static boolean pos(int x, int y, int z) { return Math.abs((long) x) <= 30_000_000 && Math.abs((long) z) <= 30_000_000 && Math.abs((long) y) <= 4096; }
    boolean clean() {
        if (k == null || srv != null && srv.length() > 64 || dim != null && dim.length() > 100) return false;
        if (k.equals("ping")) return dim != null && pos(x, y, z);
        if (!k.equals("wp") || list == null || list.size() > 10 || n < 1 || n > 10 || i < 0 || i >= n) return false;
        for (Waypoint w : list) {
            if (w == null || w.dim == null || w.dim.length() > 100 || !pos(w.x1, w.y1, w.z1) || !pos(w.x2, w.y2, w.z2) || w.x2 < w.x1 || w.y2 < w.y1 || w.z2 < w.z1 || w.x2 - w.x1 > 1024 || w.y2 - w.y1 > 1024 || w.z2 - w.z1 > 1024) return false;
            w.name = text(w.name, 32); w.note = text(w.note, 200); w.color &= 0xFFFFFF; w.visible = true; w.share = false; w.death = 0;
        }
        return true;
    }
}
