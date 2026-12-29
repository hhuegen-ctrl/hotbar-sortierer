package rucksack;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Eigener Kreativ-Reiter "Rucksack Plus" mit allen neuen Gegenstaenden, dazu Eintraege in den Standard-Reitern. */
public final class CreativeTab {
    public static final Identifier ID = Identifier.of("rucksackplus", "main");
    private static boolean inited;

    private CreativeTab() {
    }

    private static Item[] tools() {
        return new Item[] { ModItems.MULTITOOL_IRON, ModItems.MULTITOOL_DIAMOND, ModItems.MULTITOOL_NETHERITE,
                ModItems.SICKLE_IRON, ModItems.SICKLE_DIAMOND, ModItems.SICKLE_NETHERITE };
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        ItemGroup group = FabricItemGroup.builder()
                .icon(() -> new ItemStack(ModItems.MULTITOOL_DIAMOND))
                .displayName(Text.translatable("itemGroup.rucksackplus.main"))
                .entries((ctx, entries) -> {
                    entries.add(ModBlocks.LAB_TABLE_ITEM);
                    entries.add(ModBlocks.LAB_ROOM);
                    entries.add(ModBlocks.LAB_CHEST_ITEM);
                    entries.add(ModBlocks.COCKPIT_ITEM);
                    for (Item i : tools()) {
                        entries.add(i);
                    }
                })
                .build();
        Registry.register(Registries.ITEM_GROUP, RegistryKey.of(RegistryKeys.ITEM_GROUP, ID), group);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> {
            for (Item i : tools()) {
                e.add(i);
            }
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(e -> {
            e.add(ModBlocks.LAB_TABLE_ITEM);
            e.add(ModBlocks.LAB_ROOM);
            e.add(ModBlocks.LAB_CHEST_ITEM);
        });
    }
}
