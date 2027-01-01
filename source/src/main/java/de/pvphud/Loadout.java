package de.pvphud;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.enchantment.*;
import java.util.*;
import static net.minecraft.world.item.enchantment.Enchantments.*;
/** Kits für die Trainingswelt: fertige und selbst gebaute. 0–8 Hotbar, 9–35 Inventar, 36–39 Schuhe bis Helm, 40 Nebenhand. */
final class Loadout {
    enum Kit { ALLES("Alles dabei", Items.NETHER_STAR, "Von jedem etwas"), MACE("Mace", Items.MACE, "Hoch springen und draufschlagen"), CRYSTAL("Crystal", Items.END_CRYSTAL, "Crystals, Anchor und Totems"), SCHWERT("Schwert", Items.NETHERITE_SWORD, "Nur Nahkampf und Äpfel"), AXT("Axt und Schild", Items.NETHERITE_AXE, "Schild brechen, dann zuschlagen"), POT("Tränke", Items.SPLASH_POTION, "Heiltränke statt Äpfel"), BOGEN("Bogen", Items.BOW, "Auf Abstand bleiben"), DIAMANT("Fair in Diamant", Items.DIAMOND_CHESTPLATE, "Gleich stark wie die Gegner"); final String title, info; final Item icon; Kit(String t, Item i, String n) { title = t; icon = i; info = n; } }
    /** Fünf feste Plätze für eigene Kits, danach kommen die fertigen. */
    static final int OWN = 5; static class Data { List<Kits.Kit> list = new ArrayList<>(); } private static final java.nio.file.Path FILE = Config.DIR.resolve("arena-kits.json"); private static Data data;
    static synchronized List<Kits.Kit> own() { if (data == null) { data = Config.read(FILE, Data.class); if (data == null || data.list == null) data = new Data(); for (int i = 0; i < data.list.size(); i++) if (data.list.get(i) == null || data.list.get(i).slots == null) data.list.set(i, new Kits.Kit()); while (data.list.size() < OWN) data.list.add(new Kits.Kit()); for (int i = 0; i < OWN; i++) if (data.list.get(i).name == null || data.list.get(i).name.isBlank()) data.list.get(i).name = "Kit " + (i + 1); } return data.list; } static void save() { Config.write(FILE, data); }
    static int count() { return OWN + Kit.values().length; } static int pick() { return Math.max(0, Math.min(count() - 1, Config.get().arenaKit)); } static String name(int i) { return i < OWN ? own().get(i).name : Kit.values()[i - OWN].title; } static boolean blank(int i) { return i < OWN && own().get(i).slots.isEmpty(); }
    /** Ein leeres eigenes Kit zählt beim Kämpfen wie „Alles dabei“, damit niemand nackt dasteht. */
    static ItemStack[] get(int i, HolderLookup.Provider r) { return blank(i) ? preset(Kit.ALLES, r) : i < OWN ? load(own().get(i), r) : preset(Kit.values()[i - OWN], r); }
    static ItemStack[] load(Kits.Kit k, HolderLookup.Provider r) { ItemStack[] o = empty(); var ops = r.createSerializationContext(JsonOps.INSTANCE); k.slots.forEach((i, j) -> { if (i >= 0 && i < o.length) ItemStack.CODEC.parse(ops, j).result().ifPresent(s -> o[i] = s); }); return o; }
    static Map<Integer, JsonElement> store(ItemStack[] a, HolderLookup.Provider r) { Map<Integer, JsonElement> m = new TreeMap<>(); var ops = r.createSerializationContext(JsonOps.INSTANCE); for (int i = 0; i < a.length; i++) { int q = i; if (!a[i].isEmpty()) ItemStack.CODEC.encodeStart(ops, a[i]).result().ifPresent(j -> m.put(q, j)); } return m; }
    static ItemStack[] empty() { ItemStack[] o = new ItemStack[41]; Arrays.fill(o, ItemStack.EMPTY); return o; }
    /** Ins Inventar legen. */
    static void wear(net.minecraft.world.entity.player.Player p, ItemStack[] a) { p.getInventory().clearContent(); for (int i = 0; i < 41; i++) p.getInventory().setItem(i, a[i].copy()); }

    // ---- Fertig verzauberte Sachen ----
    private record Ench(ResourceKey<Enchantment> k, int l) {} private static Ench e(ResourceKey<Enchantment> k, int l) { return new Ench(k, l); }
    private static ItemStack of(HolderLookup.Provider r, Item i, Ench... es) { ItemStack s = new ItemStack(i); var q = r.lookupOrThrow(Registries.ENCHANTMENT); for (Ench x : es) s.enchant(q.getOrThrow(x.k), x.l); return s; }
    private static ItemStack n(Item i, int n) { return new ItemStack(i, n); } private static ItemStack pot(Item i, Holder<Potion> p) { return PotionContents.createItemStack(i, p); }
    private static ItemStack sword(HolderLookup.Provider r, Item i) { return of(r, i, e(SHARPNESS, 5), e(FIRE_ASPECT, 2), e(SWEEPING_EDGE, 3), e(KNOCKBACK, 1), e(UNBREAKING, 3)); } private static ItemStack axe(HolderLookup.Provider r, Item i) { return of(r, i, e(SHARPNESS, 5), e(EFFICIENCY, 5), e(UNBREAKING, 3)); } private static ItemStack pick(HolderLookup.Provider r) { return of(r, Items.NETHERITE_PICKAXE, e(EFFICIENCY, 5), e(UNBREAKING, 3)); }
    private static ItemStack bow(HolderLookup.Provider r) { return of(r, Items.BOW, e(POWER, 5), e(PUNCH, 2), e(FLAME, 1), e(INFINITY, 1), e(UNBREAKING, 3)); } private static ItemStack cross(HolderLookup.Provider r) { return of(r, Items.CROSSBOW, e(QUICK_CHARGE, 3), e(MULTISHOT, 1), e(UNBREAKING, 3)); } private static ItemStack shield(HolderLookup.Provider r) { return of(r, Items.SHIELD, e(UNBREAKING, 3)); }
    private static ItemStack mace(HolderLookup.Provider r, boolean breach) { return breach ? of(r, Items.MACE, e(BREACH, 4), e(UNBREAKING, 3)) : of(r, Items.MACE, e(DENSITY, 5), e(WIND_BURST, 3), e(UNBREAKING, 3)); }
    private static ItemStack[] armor(HolderLookup.Provider r, boolean dia) { return new ItemStack[]{of(r, dia ? Items.DIAMOND_BOOTS : Items.NETHERITE_BOOTS, e(PROTECTION, 4), e(UNBREAKING, 3), e(FEATHER_FALLING, 4), e(DEPTH_STRIDER, 3)), of(r, dia ? Items.DIAMOND_LEGGINGS : Items.NETHERITE_LEGGINGS, e(PROTECTION, 4), e(UNBREAKING, 3), e(SWIFT_SNEAK, 3)), of(r, dia ? Items.DIAMOND_CHESTPLATE : Items.NETHERITE_CHESTPLATE, e(PROTECTION, 4), e(UNBREAKING, 3)), of(r, dia ? Items.DIAMOND_HELMET : Items.NETHERITE_HELMET, e(PROTECTION, 4), e(UNBREAKING, 3))}; }
    private static ItemStack[] set(ItemStack[] armor, ItemStack off, ItemStack[] bar, ItemStack... bag) { ItemStack[] o = empty(); System.arraycopy(bar, 0, o, 0, bar.length); System.arraycopy(bag, 0, o, 9, bag.length); System.arraycopy(armor, 0, o, 36, 4); o[40] = off; return o; }
    private static ItemStack[] bar(ItemStack... a) { return a; } private static void fill(ItemStack[] o, int from, int n, ItemStack s) { for (int i = from; n > 0 && i < 36; i++) if (o[i].isEmpty()) { o[i] = s.copy(); n--; } }
    static ItemStack[] preset(Kit k, HolderLookup.Provider r) {
        ItemStack tot = n(Items.TOTEM_OF_UNDYING, 1), perl = n(Items.ENDER_PEARL, 16), gap = n(Items.GOLDEN_APPLE, 64), str = pot(Items.SPLASH_POTION, Potions.STRONG_STRENGTH), spd = pot(Items.SPLASH_POTION, Potions.STRONG_SWIFTNESS), heal = pot(Items.SPLASH_POTION, Potions.STRONG_HEALING); ItemStack[] a = armor(r, k == Kit.DIAMANT), o;
        switch (k) {
            case MACE -> { o = set(a, tot, bar(mace(r, false), n(Items.WIND_CHARGE, 64), sword(r, Items.NETHERITE_SWORD), axe(r, Items.NETHERITE_AXE), perl, gap, mace(r, true), shield(r), n(Items.WIND_CHARGE, 64)), n(Items.WIND_CHARGE, 64), n(Items.WIND_CHARGE, 64), n(Items.ENDER_PEARL, 16), of(r, Items.ELYTRA, e(UNBREAKING, 3)), n(Items.FIREWORK_ROCKET, 64), n(Items.COBWEB, 32), n(Items.WATER_BUCKET, 1)); fill(o, 18, 6, tot); fill(o, 18, 2, str); fill(o, 18, 2, spd); }
            case CRYSTAL -> { o = set(a, tot, bar(sword(r, Items.NETHERITE_SWORD), n(Items.END_CRYSTAL, 64), n(Items.OBSIDIAN, 64), perl, n(Items.RESPAWN_ANCHOR, 64), n(Items.GLOWSTONE, 64), gap, pick(r), tot), n(Items.END_CRYSTAL, 64), n(Items.END_CRYSTAL, 64), n(Items.OBSIDIAN, 64), n(Items.ENDER_PEARL, 16), n(Items.ENDER_PEARL, 16), n(Items.EXPERIENCE_BOTTLE, 64), cross(r), n(Items.ARROW, 64)); fill(o, 18, 10, tot); fill(o, 18, 2, str); fill(o, 18, 2, spd); }
            case SCHWERT -> o = set(a, shield(r), bar(sword(r, Items.NETHERITE_SWORD), gap, perl), n(Items.COOKED_BEEF, 64));
            case AXT -> o = set(a, shield(r), bar(axe(r, Items.NETHERITE_AXE), sword(r, Items.NETHERITE_SWORD), cross(r), gap, perl), n(Items.ARROW, 64), shield(r), n(Items.COOKED_BEEF, 64));
            case POT -> { o = set(a, tot, bar(sword(r, Items.NETHERITE_SWORD), perl, n(Items.COOKED_BEEF, 64), str, spd), str, str, spd, spd); fill(o, 5, 26, heal); }
            case BOGEN -> o = set(a, shield(r), bar(bow(r), sword(r, Items.NETHERITE_SWORD), cross(r), perl, gap, n(Items.COBWEB, 32), n(Items.WIND_CHARGE, 64)), n(Items.ARROW, 64), n(Items.ARROW, 64), n(Items.SPECTRAL_ARROW, 64));
            case DIAMANT -> o = set(a, shield(r), bar(sword(r, Items.DIAMOND_SWORD), axe(r, Items.DIAMOND_AXE), bow(r), perl, n(Items.GOLDEN_APPLE, 16)), n(Items.ARROW, 64), n(Items.COOKED_BEEF, 64));
            default -> { o = set(a, tot, bar(sword(r, Items.NETHERITE_SWORD), axe(r, Items.NETHERITE_AXE), mace(r, false), n(Items.WIND_CHARGE, 64), perl, gap, n(Items.END_CRYSTAL, 64), n(Items.OBSIDIAN, 64), bow(r)), n(Items.ARROW, 64), cross(r), shield(r), n(Items.RESPAWN_ANCHOR, 64), n(Items.GLOWSTONE, 64), pick(r), n(Items.COBWEB, 32), n(Items.ENDER_PEARL, 16), n(Items.ENCHANTED_GOLDEN_APPLE, 16)); fill(o, 18, 6, tot); fill(o, 18, 3, str); fill(o, 18, 3, spd); fill(o, 18, 6, heal); }
        } return o;
    }
    /** Alles, woraus man ein eigenes Kit baut. */
    static List<ItemStack> palette(HolderLookup.Provider r) {
        List<ItemStack> l = new ArrayList<>(List.of(sword(r, Items.NETHERITE_SWORD), axe(r, Items.NETHERITE_AXE), mace(r, false), mace(r, true), of(r, Items.TRIDENT, e(IMPALING, 5), e(LOYALTY, 3), e(UNBREAKING, 3)), bow(r), cross(r), shield(r), pick(r), sword(r, Items.DIAMOND_SWORD), axe(r, Items.DIAMOND_AXE), n(Items.IRON_SWORD, 1), n(Items.TOTEM_OF_UNDYING, 1), n(Items.GOLDEN_APPLE, 64), n(Items.ENCHANTED_GOLDEN_APPLE, 16), n(Items.COOKED_BEEF, 64), n(Items.ENDER_PEARL, 16), n(Items.WIND_CHARGE, 64), n(Items.END_CRYSTAL, 64), n(Items.OBSIDIAN, 64), n(Items.RESPAWN_ANCHOR, 64), n(Items.GLOWSTONE, 64), n(Items.COBWEB, 32), n(Items.ARROW, 64), n(Items.SPECTRAL_ARROW, 64), n(Items.EXPERIENCE_BOTTLE, 64), n(Items.FIREWORK_ROCKET, 64), of(r, Items.ELYTRA, e(UNBREAKING, 3)), n(Items.WATER_BUCKET, 1), n(Items.LAVA_BUCKET, 1), n(Items.FLINT_AND_STEEL, 1), n(Items.TNT, 64), n(Items.SNOWBALL, 16), of(r, Items.FISHING_ROD, e(UNBREAKING, 3)), n(Items.OAK_PLANKS, 64), n(Items.MILK_BUCKET, 1)));
        for (Holder<Potion> p : List.of(Potions.STRONG_HEALING, Potions.STRONG_STRENGTH, Potions.STRONG_SWIFTNESS, Potions.STRONG_REGENERATION, Potions.LONG_FIRE_RESISTANCE, Potions.STRONG_TURTLE_MASTER, Potions.SLOW_FALLING, Potions.LONG_WEAKNESS)) l.add(pot(Items.SPLASH_POTION, p)); ItemStack[] a = armor(r, false), d = armor(r, true); for (int i = 3; i >= 0; i--) l.add(a[i]); for (int i = 3; i >= 0; i--) l.add(d[i]); return l;
    }
    static int armorSlot(ItemStack s) { var q = s.get(DataComponents.EQUIPPABLE); return q == null ? -1 : switch (q.slot()) { case FEET -> 36; case LEGS -> 37; case CHEST -> 38; case HEAD -> 39; default -> -1; }; }
}
