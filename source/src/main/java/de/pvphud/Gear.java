package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import java.util.*;
/** Meldet, wenn im Inventar bessere Rüstung liegt als man trägt. Zieht nichts von selbst an. */
final class Gear {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}; private static final Set<String> told = new HashSet<>(); private static int age; private static String since = ""; private static long at;
    /** Schutz eines Teils: Rüstung, Härte und Schutz-Verzauberungen. */
    static double value(ItemStack s, EquipmentSlot slot) {
        if (s.isEmpty()) return 0; var eq = s.get(DataComponents.EQUIPPABLE); if (eq == null || eq.slot() != slot) return 0; double[] v = {0}; s.forEachModifier(slot, (a, m) -> { if (a.is(Attributes.ARMOR)) v[0] += m.amount() * 4; else if (a.is(Attributes.ARMOR_TOUGHNESS)) v[0] += m.amount() * 2; else if (a.is(Attributes.KNOCKBACK_RESISTANCE)) v[0] += m.amount() * 10; }); if (v[0] <= 0) return 0;
        for (var e : s.getEnchantments().entrySet()) { var k = e.getKey(); v[0] += k.is(Enchantments.PROTECTION) ? e.getIntValue() * 2.5 : k.is(Enchantments.BLAST_PROTECTION) ? e.getIntValue() * 2 : k.is(Enchantments.FIRE_PROTECTION) || k.is(Enchantments.PROJECTILE_PROTECTION) ? e.getIntValue() : 0; } if (s.isDamageableItem() && (s.getMaxDamage() - s.getDamageValue()) * 20 < s.getMaxDamage()) v[0] *= .3; return v[0];
    }
    /** Bestes Teil im Inventar, wenn es besser ist als das angezogene; sonst null. */
    static ItemStack better(net.minecraft.world.entity.player.Player p, EquipmentSlot slot) { ItemStack worn = p.getItemBySlot(slot); if (worn.has(DataComponents.GLIDER)) return null; double best = value(worn, slot) + .5; ItemStack r = null; for (ItemStack s : p.getInventory().getNonEquipmentItems()) { double v = value(s, slot); if (v > best) { best = v; r = s; } } return r; }
    static void tick(Minecraft mc) {
        if (mc.player == null) { told.clear(); since = ""; return; } if (++age % 20 != 0 || Arena.here() || !Config.get().armorHint || !mc.player.isAlive() || mc.player.isCreative() || mc.player.isSpectator() || mc.screen instanceof AbstractContainerScreen<?>) return; List<String> keys = new ArrayList<>(), names = new ArrayList<>();
        for (EquipmentSlot s : SLOTS) { ItemStack b = better(mc.player, s); if (b == null) continue; keys.add(s + "|" + mc.player.getItemBySlot(s).getItem() + "|" + b.getItem()); names.add(b.getHoverName().getString()); } String k = String.join(";", keys); long now = System.currentTimeMillis(); if (!k.equals(since)) { since = k; at = now; return; } if (keys.isEmpty()) { told.clear(); return; } if (now - at < 3000 || told.containsAll(keys)) return; told.addAll(keys);
        Alerts.show(names.size() == 1 ? "Bessere Rüstung dabei: " + names.get(0) : names.size() + " bessere Rüstungsteile dabei!", 0xFFB74D, 3500); Alerts.sound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1, 1); if (names.size() > 1) PvpMod.chat("Im Inventar liegt Besseres: " + String.join(", ", names));
    }
}
