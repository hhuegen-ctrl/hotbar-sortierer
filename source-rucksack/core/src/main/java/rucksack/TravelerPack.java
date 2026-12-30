package rucksack;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Baut den Start-Rucksack aus der Mod "Traveler's Backpack": Enderman-Rucksack, Netherit-Stufe, 10 Upgrades.
 * Die Mod wird nur ueber Reflexion angesprochen, damit unsere Mod auch ohne sie laeuft (dann gibt es keinen Rucksack).
 */
public final class TravelerPack {
    private static final String PKG = "com.tiviacz.travelersbackpack.";
    /** Netherit-Stufe der Mod: 99 Lagerplaetze, 6 Werkzeugplaetze, hier mit 10 (dem Maximum der Mod) Upgrade-Plaetzen. */
    static final int NETHERITE = 4;
    static final int STORAGE = 99;
    static final int UPGRADE_SLOTS = 10;
    static final int TOOL_SLOTS = 6;
    static final String[] UPGRADES = { "MAGNET_UPGRADE", "PICKUP_UPGRADE", "FEEDING_UPGRADE", "REFILL_UPGRADE",
            "CRAFTING_UPGRADE", "ANVIL_UPGRADE", "STONECUTTER_UPGRADE", "FURNACE_UPGRADE", "BLAST_FURNACE_UPGRADE",
            "SMOKER_UPGRADE" };

    private TravelerPack() {
    }

    public static boolean available() {
        try {
            Class.forName(PKG + "init.ModItems");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static void set(ItemStack s, String component, Object value) throws Exception {
        Class<?> c = Class.forName(PKG + "init.ModDataComponents");
        DataComponentType type = (DataComponentType) c.getField(component).get(null);
        s.set(type, value);
    }

    /** Der fertige Rucksack, oder ein leerer Stapel, wenn die Mod fehlt oder etwas schiefgeht. */
    public static ItemStack create() {
        try {
            Class<?> items = Class.forName(PKG + "init.ModItems");
            Item pack = (Item) items.getField("ENDERMAN_TRAVELERS_BACKPACK").get(null);
            ItemStack s = new ItemStack(pack);
            set(s, "TIER", NETHERITE);
            set(s, "STORAGE_SLOTS", STORAGE);
            set(s, "UPGRADE_SLOTS", UPGRADE_SLOTS);
            set(s, "TOOL_SLOTS", TOOL_SLOTS);
            List<ItemStack> ups = new ArrayList<>();
            for (String name : UPGRADES) {
                Item u = (Item) items.getField(name).get(null);
                ups.add(new ItemStack(u));
            }
            set(s, "STARTER_UPGRADES", ItemContainerContents.fromItems(ups));
            return s;
        } catch (Throwable t) {
            System.out.println("[Rucksack Plus] Traveler's Backpack nicht verfuegbar: " + t);
            return ItemStack.EMPTY;
        }
    }
}
