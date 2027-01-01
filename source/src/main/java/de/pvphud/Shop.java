package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import java.util.*;
/** Einkaufslisten. Die Mod öffnet nur die Suche im Auktionshaus, gekauft wird immer von Hand. */
final class Shop {
    static class Need { String id; int n; Need() {} Need(Item i, int n) { id = key(i); this.n = n; } Item item() { return Chests.item(id); } } static class Plan { String name = ""; List<Need> list = new ArrayList<>(); } static class Data { List<Plan> plans = new ArrayList<>(); int open; boolean chests = true; }
    static final int PLANS = 12, ITEMS = 40; private static final java.nio.file.Path FILE = Config.DIR.resolve("einkauf.json"); private static Data d; static Map<String, Integer> stock = Map.of(); static String lastSearch = "";
    static String key(Item i) { return BuiltInRegistries.ITEM.getKey(i).toString(); }
    static Data data() { if (d == null) { d = Config.read(FILE, Data.class); if (d == null || d.plans == null) d = new Data(); d.plans.removeIf(p -> p == null || p.list == null); for (Plan p : d.plans) { p.name = FriendEvent.text(p.name, 20); p.list.removeIf(n -> n == null || n.id == null || n.n < 1 || n.item() == Items.AIR); } } d.open = Math.max(0, Math.min(d.open, d.plans.size() - 1)); return d; }
    static void save() { Config.write(FILE, data()); }
    static Plan now() { return data().plans.isEmpty() ? null : data().plans.get(data().open); }
    static Plan add(String name) { Plan p = new Plan(); p.name = name; data().plans.add(p); d.open = d.plans.size() - 1; save(); return p; }
    static void put(Plan p, Item i, int n) { String k = key(i); for (Need x : p.list) if (x.id.equals(k)) { x.n = Math.min(99_999, x.n + n); save(); return; } if (p.list.size() < ITEMS) p.list.add(new Need(i, Math.min(99_999, n))); save(); }
    /** „64“, „3s“ (Stapel) oder leer für 1; sonst -1. */
    static int count(String s, Item i) { s = s.strip().toLowerCase(Locale.ROOT); if (s.isEmpty()) return 1; if (!s.matches("\\d{1,5}s?")) return -1; int n = Integer.parseInt(s.replace("s", "")); if (s.endsWith("s")) n *= new ItemStack(i).getMaxStackSize(); return n < 1 || n > 99_999 ? -1 : n; }
    private static void bag(ItemStack s, Map<String, Integer> m) { if (s.isEmpty()) return; m.merge(key(s.getItem()), s.getCount(), Integer::sum); var c = s.get(DataComponents.CONTAINER); if (c != null) for (ItemStack i : c.nonEmptyItems()) bag(i, m); }
    /** Zählt, was man dabei hat, und was in den bekannten Kisten liegt. */
    static void refresh() {
        var mc = Minecraft.getInstance(); if (mc.player == null) { stock = Map.of(); return; } Map<String, Integer> m = new HashMap<>(); for (ItemStack s : mc.player.getInventory().getNonEquipmentItems()) bag(s, m); bag(mc.player.getOffhandItem(), m); bag(mc.player.containerMenu.getCarried(), m);
        if (!data().chests) { stock = m; return; } Chests.all(l -> { for (var s : l) s.items.forEach((k, v) -> m.merge(k, v, Integer::sum)); stock = m; });
    }
    static int have(Need n) { return stock.getOrDefault(n.id, 0); } static boolean done(Need n) { return have(n) >= n.n; }
    static Need next(Plan p) { for (Need n : p.list) if (!done(n)) return n; return null; }
    /** Englischer Name, so wie ihn die Suche auf dem Server kennt. */
    static String search(Need n) { return n.id.substring(n.id.indexOf(':') + 1).replace('_', ' '); }
    static Smp market() { for (Smp s : List.of(Smp.DONUT, Smp.HUGO)) if (s.here()) return s; return null; }
    /** Ein Klick = eine Suche. */
    static String buy(Need n) { Smp s = market(); if (s == null) return "Das geht nur auf DonutSMP oder HugoSMP."; if (n == null) return "Du hast schon alles!"; lastSearch = search(n); s.run("ah " + lastSearch); return null; }
    private static Plan plan(String name, Object... l) { Plan p = new Plan(); p.name = name; for (int i = 0; i < l.length; i += 2) p.list.add(new Need((Item) l[i], (Integer) l[i + 1])); return p; }
    /** Vorschläge zum Anpassen, keine genauen Baupläne. */
    static List<Plan> tips() { return List.of(
        plan("Zuckerrohr", Items.SUGAR_CANE, 8, Items.OBSERVER, 8, Items.PISTON, 8, Items.REDSTONE, 8, Items.SMOOTH_STONE, 32, Items.GLASS, 24, Items.WATER_BUCKET, 1, Items.HOPPER, 2, Items.CHEST, 2),
        plan("Kaktus", Items.CACTUS, 16, Items.SAND, 16, Items.OAK_FENCE, 16, Items.SMOOTH_STONE, 64, Items.WATER_BUCKET, 2, Items.HOPPER, 2, Items.CHEST, 2),
        plan("Eisenfarm", Items.WHITE_BED, 3, Items.COMPOSTER, 3, Items.NAME_TAG, 1, Items.LAVA_BUCKET, 1, Items.WATER_BUCKET, 2, Items.OAK_SIGN, 4, Items.GLASS, 32, Items.SMOOTH_STONE, 128, Items.HOPPER, 2, Items.CHEST, 2)); }
}
