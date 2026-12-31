package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import java.util.*;
/** Freunde als Waypoint, der sich mitbewegt. Nur wer seine Koordinaten teilt und auf demselben Server in derselben Welt ist. */
final class FriendMarks {
    record Mark(Waypoint w, Vec3 pos) {}
    private static final Map<String, Vec3> smooth = new HashMap<>(); private static long last;
    static List<Mark> list(Minecraft mc) {
        long now = System.nanoTime(); double dt = Math.min(.25, (now - last) / 1e9); last = now; Config c = Config.get(); List<Mark> r = new ArrayList<>();
        if (!c.friends || !c.friendMarks) { smooth.clear(); return r; }
        float part = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false); String dim = Waypoints.dim(); Set<String> seen = new HashSet<>();
        for (Friends.Friend f : Friends.data().list) {
            FriendState s = f.show ? Friends.state(f) : null; if (s == null || s.pos == null || s.hp <= 0 || !Friends.sameServer(s) || !dim.equals(s.dim)) continue;
            Vec3 to = new Vec3(s.pos[0] + .5, s.pos[1], s.pos[2] + .5); boolean live = false;
            // In der Nähe kennt das Spiel seine genaue Position, das ist flüssiger.
            for (var p : mc.level.players()) if (p != mc.player && p.getGameProfile().name().equals(s.n) && p.position().distanceToSqr(to) < 400) { to = p.getPosition(part); live = true; break; }
            // Sonst kommen etwa zwei Meldungen pro Sekunde: dazwischen weich gleiten, bei Teleport springen.
            Vec3 old = smooth.get(f.code), at = old == null || live || old.distanceToSqr(to) > 1600 ? to : old.lerp(to, 1 - Math.exp(-4 * dt));
            smooth.put(f.code, at); seen.add(f.code);
            Waypoint w = new Waypoint(); w.name = s.n; w.friend = true; w.color = 0x7BE38B; w.extra = "  " + PvpHud.heartText(s.hp + s.abs) + " \u2764"; r.add(new Mark(w, at));
        }
        smooth.keySet().retainAll(seen); return r;
    }
}
