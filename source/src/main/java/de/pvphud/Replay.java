package de.pvphud;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.ItemStack;
import java.util.*;
/** Kampf-Wiederholung: merkt sich in der Arena jeden Schritt und spielt ihn mit Figuren wieder ab. */
final class Replay {
    private static final EquipmentSlot[] ES = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}; static final int MAX = 12000, SHOW = 1800;
    private static final class Track { final ItemStack[] gear = new ItemStack[6]; int from; float[] d = new float[600]; int n; final TreeMap<Integer, ItemStack> hand = new TreeMap<>(); com.mojang.authlib.GameProfile who; Mannequin e; int swing = -1; }
    private static final Map<LivingEntity, Track> tracks = new LinkedHashMap<>(); private static int now; static volatile boolean ready; static volatile double pos = -1, speed = 1; private static int end;
    static void reset() { tracks.clear(); now = 0; ready = false; pos = -1; }
    static void record(Iterable<? extends LivingEntity> all) {
        if (now >= MAX) return; for (LivingEntity e : all) { Track t = tracks.get(e); if (t == null) { if (!e.isAlive()) continue; t = new Track(); t.from = now; for (int i = 0; i < 6; i++) t.gear[i] = e.getItemBySlot(ES[i]).copy(); if (e instanceof ServerPlayer p) t.who = p.getGameProfile(); tracks.put(e, t); } if (t.n + 6 > t.d.length) t.d = Arrays.copyOf(t.d, t.d.length * 2); if (!e.isAlive() && t.n > 0 && t.d[t.n - 1] >= 16) continue;
            t.d[t.n++] = (float) e.getX(); t.d[t.n++] = (float) e.getY(); t.d[t.n++] = (float) e.getZ(); t.d[t.n++] = e.getYHeadRot(); t.d[t.n++] = e.getXRot(); t.d[t.n++] = (e.swinging && e.swingTime <= 1 ? 1 : 0) | (e.isCrouching() ? 2 : 0) | (e.hurtTime == e.hurtDuration - 1 && e.hurtTime > 0 ? 4 : 0) | (e.isUsingItem() ? 8 : 0) | (e.isAlive() ? 0 : 16); ItemStack h = e.getMainHandItem(); var l = t.hand.lastEntry(); if (l == null || !ItemStack.isSameItem(l.getValue(), h)) t.hand.put(t.n / 6 - 1, h.copy()); } now++;
    }
    static void done() { end = now; ready = end > 20; } static int seconds() { return Math.min(SHOW, end) / 20; }
    /** Figuren aufstellen; gezeigt werden höchstens die letzten 90 Sekunden. */
    static void play(ServerLevel lv, double v) { speed = v; pos = Math.max(0, end - SHOW); for (Track t : tracks.values()) { t.e = null; t.swing = -1; } }
    private static Mannequin make(ServerLevel lv, Track t) { Mannequin m = (Mannequin) EntityType.MANNEQUIN.create(lv, EntitySpawnReason.COMMAND); m.setHideDescription(true); m.setNoGravity(true); m.setInvulnerable(true); m.noPhysics = true; if (t.who != null) m.setComponent(net.minecraft.core.component.DataComponents.PROFILE, net.minecraft.world.item.component.ResolvableProfile.createResolved(t.who)); for (int i = 0; i < 6; i++) m.setItemSlot(ES[i], t.gear[i].copy()); return m; }
    /** false, wenn der Film zu Ende ist. */
    static boolean tick(ServerLevel lv) {
        if (pos < 0) return false; int f = (int) pos; for (Track t : tracks.values()) { int i = f - t.from; if (i < 0 || i * 6 >= t.n || ((int) t.d[i * 6 + 5] & 16) != 0) { if (t.e != null) { if (i * 6 < t.n && i >= 0) t.e.kill(lv); else t.e.discard(); t.e = null; } continue; } int o = i * 6, fl = (int) t.d[o + 5]; boolean neu = t.e == null; if (neu) t.e = make(lv, t); t.e.snapTo(t.d[o], t.d[o + 1], t.d[o + 2], t.d[o + 3], t.d[o + 4]); t.e.setYHeadRot(t.d[o + 3]); t.e.setYBodyRot(t.d[o + 3]); t.e.setDeltaMovement(0, 0, 0); t.e.setPose((fl & 2) != 0 ? Pose.CROUCHING : Pose.STANDING); var h = t.hand.floorEntry(i); if (h != null && !ItemStack.isSameItem(h.getValue(), t.e.getMainHandItem())) t.e.setItemSlot(EquipmentSlot.MAINHAND, h.getValue().copy()); if (neu) lv.addFreshEntity(t.e); if (t.swing != i) { t.swing = i; if ((fl & 1) != 0) t.e.swing(InteractionHand.MAIN_HAND, true); if ((fl & 4) != 0) lv.broadcastDamageEvent(t.e, lv.damageSources().generic()); } }
        pos += speed; if (pos < end) return true; pos = -1; for (Track t : tracks.values()) { if (t.e != null) t.e.discard(); t.e = null; } return false;
    }
    static void stop() { pos = -1; } static int figures() { int n = 0; for (Track t : tracks.values()) if (t.e != null) n++; return n; }
}
