package rucksack;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Eigener Kreativ-Reiter "Rucksack Plus" mit allen neuen Gegenstaenden, dazu Eintraege in den Standard-Reitern. */
public final class CreativeTab {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("rucksackplus", "main");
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
        CreativeModeTab group = FabricCreativeModeTab.builder()
                .icon(() -> new ItemStack(ModItems.MULTITOOL_DIAMOND))
                .title(Component.translatable("itemGroup.rucksackplus.main"))
                .displayItems((ctx, entries) -> {
                    entries.accept(ModBlocks.LAB_TABLE_ITEM);
                    entries.accept(ModBlocks.LAB_ROOM);
                    entries.accept(ModBlocks.LAB_CHEST_ITEM);
                    entries.accept(ModBlocks.COCKPIT_ITEM);
                    for (Item i : tools()) {
                        entries.accept(i);
                    }
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ResourceKey.create(Registries.CREATIVE_MODE_TAB, ID), group);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
            for (Item i : tools()) {
                e.accept(i);
            }
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(e -> {
            e.accept(ModBlocks.LAB_TABLE_ITEM);
            e.accept(ModBlocks.LAB_ROOM);
            e.accept(ModBlocks.LAB_CHEST_ITEM);
        });
    }
}
