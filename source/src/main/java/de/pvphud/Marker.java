package de.pvphud;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.List;
/** Markier-Modus: mit Drohne (freie Kamera) oder ohne (aus der eigenen Sicht). */
public final class Marker {
    public static boolean active, drone;
    static BlockPos first, target;
    static float speed = 10;
    static Vec3 pos = Vec3.ZERO, vel = Vec3.ZERO; static float yaw, pitch;
    private static long lastNanos; private static float startHealth; private static Object level;
    static boolean droneAllowed() {
        Minecraft mc = Minecraft.getInstance();
        if (Cams.locked()) return false; if (mc.hasSingleplayerServer()) return true;
        String ip = Waypoints.serverIp(); return ip != null && Config.get().droneServers.contains(ip);
    }
    static void toggle() { if (active) stop(); else start(); }
    static void start() {
        Minecraft mc = Minecraft.getInstance(); if (mc.player == null || !mc.player.isAlive() || mc.player.isSpectator()) return;
        boolean free = !blocked(mc, mc.player.getEyePosition());
        if (droneAllowed() && !free) PvpMod.msg("Hier ist zu wenig Platz für die Drohne");
        active = true; drone = droneAllowed() && free; first = null; target = null; level = mc.level;
        if (!Config.get().waypoints) { Config.get().waypoints = true; Config.save(); }
        pos = mc.player.getEyePosition(); vel = Vec3.ZERO; yaw = mc.player.getYRot(); pitch = mc.player.getXRot();
        startHealth = mc.player.getHealth(); lastNanos = System.nanoTime();
        if (drone) mc.options.setCameraType(CameraType.FIRST_PERSON);
    }
    public static void stop() { active = false; drone = false; first = null; target = null; }
    static void tick(Minecraft mc) {
        if (!active) return;
        if (mc.player == null || mc.level != level || !mc.player.isAlive()) { stop(); return; }
        float h = mc.player.getHealth();
        if (drone && h < startHealth - .01f) { stop(); PvpMod.msg("Du wirst angegriffen – zurück zum Spieler!"); return; }
        startHealth = h;
    }
    public static void turn(double dx, double dy) { yaw += (float) dx * .15f; pitch = Mth.clamp(pitch + (float) dy * .15f, -90, 90); }
    public static void scroll(double d) { speed = Mth.clamp(speed * (float) Math.pow(1.2, d), 2, 40); }
    public static double maxRange() { return Math.min(160, Math.max(32, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 - 16)); }
    /** Einmal pro Bild: Drohne weich bewegen, sie fliegt nicht durch Blöcke. */
    public static void frame() {
        Minecraft mc = Minecraft.getInstance(); long n = System.nanoTime(); double dt = Math.min(.05, (n - lastNanos) / 1e9); lastNanos = n;
        if (mc.level == null || mc.player == null) return;
        Vec3 want = Vec3.ZERO;
        if (mc.screen == null) {
            Options o = mc.options; double fw = axis(o.keyUp, o.keyDown), side = axis(o.keyLeft, o.keyRight), up = axis(o.keyJump, o.keyShift);
            double r = Math.toRadians(yaw);
            want = new Vec3(-Math.sin(r) * fw + Math.cos(r) * side, up, Math.cos(r) * fw + Math.sin(r) * side);
            if (want.lengthSqr() > 1) want = want.normalize();
            want = want.scale(speed * (o.keySprint.isDown() ? 2 : 1));
        }
        // Wurde ein Block auf die Drohne gesetzt, geht es sofort zurück zum Spieler.
        if (blocked(mc, pos)) { stop(); PvpMod.msg("Drohne blockiert – zurück zum Spieler"); return; }
        vel = vel.lerp(want, 1 - Math.exp(-12 * dt));
        Vec3 d = vel.scale(dt); if (d.lengthSqr() < 1e-10) return;
        Vec3 home = mc.player.getEyePosition(), next = pos.add(d); double max = maxRange();
        if (next.distanceTo(home) > max && next.distanceTo(home) > pos.distanceTo(home)) { vel = Vec3.ZERO; return; }
        // In kleinen Schritten, jeder Schritt wird geprüft: die Drohne darf nie in einem Block sein.
        int steps = Math.max(1, (int) Math.ceil(d.length() / .15)); Vec3 part = d.scale(1.0 / steps);
        for (int i = 0; i < steps; i++) {
            Vec3 to = pos.add(Entity.collideBoundingBox(null, part, body(pos), mc.level, List.of()));
            if (blocked(mc, to)) { vel = Vec3.ZERO; return; }
            pos = to;
        }
    }
    private static final double SIZE = .4;
    private static AABB body(Vec3 p) { return AABB.ofSize(p, SIZE, SIZE, SIZE); }
    /** Fester Block, Pulverschnee oder noch nicht geladenes Gebiet. */
    static boolean blocked(Minecraft mc, Vec3 p) {
        AABB b = body(p).deflate(1e-4);
        for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(b.minX, b.minY, b.minZ), BlockPos.containing(b.maxX, b.maxY, b.maxZ))) {
            if (mc.level.getChunkSource().getChunk(q.getX() >> 4, q.getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) == null) return true;
            if (mc.level.getBlockState(q).is(net.minecraft.world.level.block.Blocks.POWDER_SNOW)) return true;
        }
        return mc.level.getBlockCollisions(null, b).iterator().hasNext();
    }
    private static double axis(KeyMapping a, KeyMapping b) { return (a.isDown() ? 1 : 0) - (b.isDown() ? 1 : 0); }
    public static float yaw() { return yaw; }
    public static float pitch() { return pitch; }
    public static Vec3 position() { return pos; }
    static void aim() {
        Minecraft mc = Minecraft.getInstance(); Camera c = mc.gameRenderer.getMainCamera(); target = null;
        if (mc.level == null || mc.player == null || mc.screen != null) return;
        Vec3 from = drone ? c.position() : mc.player.getEyePosition(c.getPartialTickTime());
        Vec3 dir = drone ? Vec3.directionFromRotation(pitch, yaw) : mc.player.getViewVector(c.getPartialTickTime());
        BlockHitResult hit = mc.level.clip(new ClipContext(from, from.add(dir.scale(128)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() == HitResult.Type.BLOCK) target = hit.getBlockPos().immutable();
    }
    /** Vor der normalen Tastenverarbeitung: Klicks markieren, statt zu schlagen oder abzubauen. */
    public static void keys(Options o) {
        Minecraft mc = Minecraft.getInstance();
        while (o.keyAttack.consumeClick()) left(mc);
        while (o.keyUse.consumeClick()) right(mc);
        while (o.keyPickItem.consumeClick()) first = null;
        o.keyAttack.setDown(false); o.keyUse.setDown(false);
        if (drone) {
            for (KeyMapping k : o.keyHotbarSlots) drain(k);
            drain(o.keyDrop); drain(o.keySwapOffhand); drain(o.keyTogglePerspective); drain(o.keyInventory);
        }
    }
    private static void drain(KeyMapping k) { while (k.consumeClick()) { } }
    private static void left(Minecraft mc) {
        if (target == null || mc.screen != null) return;
        if (first == null) first = target; else label(mc, first, target);
    }
    private static void right(Minecraft mc) {
        if (mc.screen != null) return;
        if (first != null) { label(mc, first, first); return; }
        if (target == null) return;
        Waypoint best = null;
        for (Waypoint w : Waypoints.here()) if (w.visible && w.inRange(mc.player.position()) && w.contains(target) && (best == null || w.blocks() < best.blocks())) best = w;
        if (best != null) mc.setScreen(new EditScreen(null, best, false)); else label(mc, target, target);
    }
    private static void label(Minecraft mc, BlockPos a, BlockPos b) {
        Waypoint w = Waypoint.of(a, b, Waypoints.dim()); w.cat = Config.get().lastCat; w.color = Waypoint.CAT_COLORS[w.cat];
        first = null; mc.setScreen(new EditScreen(null, w, true));
    }
}
