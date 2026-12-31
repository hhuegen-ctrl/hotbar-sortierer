package de.pvphud;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
/** Was ein Freund von sich zeigt. Kommt aus dem Internet, deshalb wird alles geprüft (clean). */
class FriendState {
    static class Item { String i; int c, left, max; boolean g; private transient ItemStack stack;
        static Item of(ItemStack s, int count) { if (s.isEmpty()) return null; Item r = new Item(); r.i = BuiltInRegistries.ITEM.getKey(s.getItem()).toString(); r.c = count; r.g = s.hasFoil(); if (s.isDamageableItem()) { r.max = s.getMaxDamage(); r.left = r.max - s.getDamageValue(); } return r; }
        ItemStack stack() {
            if (stack == null) { Identifier id = Identifier.tryParse(i); stack = id == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new).orElse(ItemStack.EMPTY); if (!stack.isEmpty() && g) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true); }
            return stack;
        }
        boolean ok() { return i != null && i.length() <= 80 && c >= 0 && c <= 99999 && max >= 0 && max <= 999999 && left >= 0 && left <= max; }
    }
    /** Effekt: d = Restzeit in Sekunden beim Senden, -1 = unendlich. */
    static class Fx { String i; int a, d;
        net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> holder() { Identifier id = Identifier.tryParse(i); return id == null ? null : BuiltInRegistries.MOB_EFFECT.get(id).orElse(null); }
        boolean ok() { return i != null && i.length() <= 80 && a >= 0 && a <= 255 && d >= -1 && d <= 999999; }
    }
    int ga, ega; Fx[] fx; transient long at = System.nanoTime();
    /** Restzeit läuft hier weiter, ohne dass ständig neue Nachrichten nötig sind. */
    int left(Fx f) { return f.d < 0 ? -1 : Math.max(0, f.d - (int) ((System.nanoTime() - at) / 1_000_000_000L)); }
    int v = 2; long t; boolean on; String n; float hp, max, abs; int food; Item[] a; Item m, o; String srv, dim; int[] pos;
    boolean clean() {
        if (n == null || !n.matches("[A-Za-z0-9_]{1,16}")) return false; if (!on) return true;
        if (!(hp >= 0 && hp <= 2048 && max > 0 && max <= 2048 && abs >= 0 && abs <= 2048) || food < 0 || food > 20 || a == null || a.length != 4) return false;
        if (ga < 0 || ga > 99999 || ega < 0 || ega > 99999 || fx != null && fx.length > 3) return false; if (fx != null) for (Fx x : fx) if (x == null || !x.ok()) return false;
        for (Item x : a) if (x != null && !x.ok()) return false;
        return (m == null || m.ok()) && (o == null || o.ok()) && (pos == null || pos.length == 3) && (srv == null || srv.length() <= 64) && (dim == null || dim.length() <= 100);
    }
}
