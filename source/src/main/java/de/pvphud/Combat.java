package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import java.time.LocalTime;
import java.util.*;
/** Totem-Warnung, Abklingzeiten, ablaufende Effekte und Todespunkt. Zeigt nur an, macht nichts selbst. */
final class Combat {
    static final long DESPAWN = 300_000; private static int totems = -1, missing; private static boolean hadOff, dead; private static Object level; private static final Map<Object, Integer> left = new HashMap<>();
    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player; if (mc.level != level) { level = mc.level; totems = -1; missing = 0; left.clear(); }
        if (p == null) return; death(mc, p); if (!p.isAlive()) { totems = -1; missing = 0; left.clear(); return; } totem(mc, p); effects(p);
    }
    private static void totem(Minecraft mc, LocalPlayer p) {
        int n = 0; for (ItemStack s : p.getInventory().getNonEquipmentItems()) if (s.is(Items.TOTEM_OF_UNDYING)) n += s.getCount(); boolean off = p.getOffhandItem().is(Items.TOTEM_OF_UNDYING); if (off) n += p.getOffhandItem().getCount();
        // Beim Umräumen in Kisten oder im Inventar nicht nerven.
        if (Config.get().totemWarn && totems >= 0 && !(mc.screen instanceof AbstractContainerScreen<?>)) {
            if (Arena.running) {} else if (n == 0 && totems > 0) alarm("Kein Totem mehr!", 0xFF5C5C); else if (n == 1 && totems > 1) alarm("Nur noch 1 Totem!", 0xFFB74D);
            missing = off || n == 0 ? 0 : hadOff || missing > 0 ? missing + 1 : 0; if (missing == 15) alarm("Kein Totem in der Nebenhand!", 0xFF5C5C);
        }
        totems = n; hadOff = off;
    }
    private static void alarm(String t, int c) { Alerts.show(t, c, 2500); Alerts.sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1, .7f); }
    private static void effects(LocalPlayer p) {
        if (!Config.get().effectSound) { left.clear(); return; } Set<Object> now = new HashSet<>();
        for (MobEffectInstance e : p.getActiveEffects()) { Object k = e.getEffect(); now.add(k); int d = e.isInfiniteDuration() ? Integer.MAX_VALUE : e.getDuration(); Integer old = left.put(k, d);
            if (old != null && old > 200 && old < Integer.MAX_VALUE && d <= 200 && d > 180 && e.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) { PvpMod.msg(Effects.name(e) + " läuft in 10 Sekunden ab"); Alerts.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1, .8f); } }
        left.keySet().retainAll(now);
    }
    private static void death(Minecraft mc, LocalPlayer p) {
        if (!p.isAlive()) { if (dead) return; dead = true; if (!Config.get().deathPoint) return;
            Waypoints.all().removeIf(w -> w.death > 0); Waypoint w = Waypoint.of(p.blockPosition(), p.blockPosition(), Waypoints.dim()); w.name = "Todespunkt"; w.note = String.format("Gestorben um %02d:%02d Uhr", LocalTime.now().getHour(), LocalTime.now().getMinute()); w.color = 0xECEFF1; w.death = System.currentTimeMillis(); Waypoints.all().add(w); Waypoints.save(); return; }
        dead = false; long now = System.currentTimeMillis(); Waypoint hit = null;
        for (Waypoint w : Waypoints.all()) if (w.death > 0 && now - w.death > 3000 && w.dim.equals(Waypoints.dim()) && w.box().distanceToSqr(p.position()) < 9) hit = w;
        if (hit != null) { Waypoints.all().remove(hit); Waypoints.save(); PvpMod.msg("Todespunkt erreicht"); }
    }
    static String timer(long death) { long s = (DESPAWN - (System.currentTimeMillis() - death)) / 1000; return s > 0 ? String.format("  noch %d:%02d", s / 60, s % 60) : "  Zeit abgelaufen"; }
    static void cooldowns(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player; if (p == null || !Config.get().cooldowns || p.isSpectator() || Marker.active || mc.screen != null) return;
        var cd = p.getCooldowns(); if (cd.cooldowns.isEmpty()) return; Map<Identifier, ItemStack> l = new LinkedHashMap<>();
        for (int i = 0; i < 9; i++) put(l, cd, p.getInventory().getItem(i)); put(l, cd, p.getOffhandItem()); if (l.isEmpty()) return;
        int n = Math.min(5, l.size()), x = g.guiWidth() / 2 - n * 12, y = g.guiHeight() / 2 + 14, i = 0;
        for (var e : l.entrySet()) { if (i >= n) break; var c = cd.cooldowns.get(e.getKey()); float t = Math.max(0, (c.endTime() - cd.tickCount) / 20f); int bx = x + i++ * 24; Draw.round(g, bx + 1, y, 22, 29, Draw.PANEL); g.renderItem(e.getValue(), bx + 4, y + 1);
            int len = Math.max(1, c.endTime() - c.startTime()), h = Math.round(18f * Math.min(1, t * 20 / len)); g.fill(bx + 4, y + 18, bx + 4 + Math.round(16f * h / 18), y + 19, Draw.ACCENT); g.drawCenteredString(mc.font, t >= 10 ? String.valueOf(Math.round(t)) : String.format(Locale.ROOT, "%.1f", t), bx + 12, y + 20, Draw.TEXT); }
    }
    private static void put(Map<Identifier, ItemStack> l, ItemCooldowns c, ItemStack s) { if (s.isEmpty()) return; Identifier id = c.getCooldownGroup(s); if (c.cooldowns.containsKey(id)) l.putIfAbsent(id, s); }
}
