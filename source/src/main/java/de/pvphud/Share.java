package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.*;
/** Waypoints mit Freunden teilen und Zeichen (Pings) setzen. */
final class Share {
    record Ping(String who, String dim, Vec3 pos, boolean foe, long until) {}
    private record Sent(long rev, long at) {} private static class Parts { long rev; List<Waypoint>[] list; }
    static final List<Ping> pings = new ArrayList<>(); private static final Map<String, Sent> sent = new HashMap<>(); private static final Map<String, Parts> parts = new HashMap<>(); private static final Map<String, Long> lastPing = new HashMap<>();
    private static String content = "", world = ""; private static long rev, myPing; private static int tick;
    static void tick(Minecraft mc) {
        pings.removeIf(p -> System.currentTimeMillis() > p.until); if (mc.player == null || ++tick % 20 != 0 || !Friends.connected()) return;
        List<Waypoint> l = new ArrayList<>(); for (Waypoint w : Waypoints.all()) if (w.share && w.death == 0 && l.size() < 60) l.add(copy(w));
        String j = Config.GSON.toJson(l), k = String.valueOf(Waypoints.worldKey()); long now = System.currentTimeMillis(); if (!j.equals(content) || !k.equals(world)) { content = j; world = k; rev = Math.max(rev + 1, now); sent.clear(); }
        for (var f : Friends.data().list) { FriendState s = Friends.state(f); if (s == null || !Friends.sameServer(s)) { sent.remove(f.code); continue; } Sent o = sent.get(f.code); if (o != null && o.rev == rev && now - o.at < 60000) continue; sent.put(f.code, new Sent(rev, now));
            int n = Math.max(1, (l.size() + 9) / 10); for (int i = 0; i < n; i++) { FriendEvent e = event("wp"); e.rev = rev; e.i = i; e.n = n; e.list = l.subList(Math.min(l.size(), i * 10), Math.min(l.size(), i * 10 + 10)); Friends.event(f.code, e); } }
    }
    private static Waypoint copy(Waypoint w) { Waypoint c = new Waypoint(); c.name = w.name; c.note = w.note; c.dim = w.dim; c.color = w.color; c.cat = w.cat(); c.x1 = w.x1; c.y1 = w.y1; c.z1 = w.z1; c.x2 = w.x2; c.y2 = w.y2; c.z2 = w.z2; return c; }
    private static FriendEvent event(String k) { FriendEvent e = new FriendEvent(); e.k = k; e.srv = Friends.serverId(); e.dim = Waypoints.dim(); return e; }
    /** Läuft im Spiel-Thread. */
    @SuppressWarnings("unchecked") static void receive(String code, FriendEvent e) {
        Minecraft mc = Minecraft.getInstance(); Friends.Friend f = null; for (var x : Friends.data().list) if (x.code.equals(code)) f = x;
        if (f == null) return; if (e.k.equals("msg") || e.k.equals("come")) { Talk.receive(f, e); return; } if (e.k.equals("go") || e.k.equals("skin") || e.k.equals("kit")) { Extras.receive(f, e); return; } if (e.k.equals("deko") || e.k.equals("tanz")) { Deco.receive(f, e); return; } if (e.k.equals("star") || e.k.equals("capegift")) { Extras.small(f, e); return; } if (e.k.equals("plan")) { PlanList.receive(f, e); return; } if (e.k.equals("look")) { Style.receive(f, e); return; } if (e.k.equals("cape")) { Cape.receive(f, e); return; }
        if (mc.player == null || !Friends.here(e.srv)) return;
        if (e.k.equals("ping")) { long now = System.currentTimeMillis(); if (!Config.get().pings || !f.show || now - lastPing.getOrDefault(code, 0L) < 500) return; lastPing.put(code, now); add(f.name.isEmpty() ? "Freund" : f.name, e); return; }
        Parts p = parts.get(code); if (p == null || p.rev != e.rev || p.list.length != e.n) { if (p != null && e.rev < p.rev) return; p = new Parts(); p.rev = e.rev; p.list = new List[e.n]; parts.put(code, p); } p.list[e.i] = e.list;
        List<Waypoint> all = new ArrayList<>(); for (var x : p.list) { if (x == null) return; all.addAll(x); } Waypoints.friend(code, all);
    }
    /** Zeigt eine Minute lang, wo ein Freund einen gerufen hat. */
    static void show(String who, FriendEvent e) { pings.removeIf(p -> p.who.equals(who)); pings.add(new Ping(who, e.dim, new Vec3(e.x + .5, e.y + 1.2, e.z + .5), false, System.currentTimeMillis() + 60_000)); }
    private static void add(String who, FriendEvent e) { pings.removeIf(p -> p.who.equals(who)); pings.add(new Ping(who, e.dim, new Vec3(e.x + .5, e.y + 1.2, e.z + .5), e.foe, System.currentTimeMillis() + 7000)); Alerts.sound(e.foe ? SoundEvents.NOTE_BLOCK_PLING.value() : SoundEvents.EXPERIENCE_ORB_PICKUP, 1, e.foe ? .7f : 1.2f); }
    /** Zeichen dort, wo man hinschaut. Gegner nur, wenn man sie wirklich sieht (nicht durch Wände, nicht unsichtbar). */
    static void ping(Minecraft mc) {
        long now = System.currentTimeMillis(); if (!Config.get().pings || Marker.drone || now - myPing < 1000 || !mc.player.isAlive()) return;
        Vec3 a = mc.player.getEyePosition(), d = mc.player.getViewVector(1), b = a.add(d.scale(160)); BlockHitResult h = mc.level.clip(new ClipContext(a, b, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player)); if (h.getType() != HitResult.Type.MISS) b = h.getLocation();
        EntityHitResult x = ProjectileUtil.getEntityHitResult(mc.player, a, b, new AABB(a, b).inflate(1), o -> o instanceof Player && !o.isSpectator() && !o.isInvisibleTo(mc.player), a.distanceToSqr(b));
        if (x == null && h.getType() == HitResult.Type.MISS) { PvpMod.msg("Zu weit weg für ein Zeichen"); return; } myPing = now;
        FriendEvent e = event("ping"); var pos = x != null ? x.getEntity().blockPosition().above() : h.getBlockPos(); e.x = pos.getX(); e.y = pos.getY(); e.z = pos.getZ(); if (x != null) { String n = ((Player) x.getEntity()).getGameProfile().name(); e.foe = Friends.data().list.stream().noneMatch(f -> f.name.equals(n)); }
        add("Du", e); for (var f : Friends.data().list) { FriendState s = Friends.state(f); if (s != null && Friends.sameServer(s)) Friends.event(f.code, e); }
    }
}
