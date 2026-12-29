package rucksack;

import java.util.List;
import java.util.function.Function;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.component.type.ToolComponent.Rule;
import net.minecraft.item.Item;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;

/** Multitool und Sichel in Eisen, Diamant und Netherit. */
public final class ModItems {
    public static Item MULTITOOL_IRON;
    public static Item MULTITOOL_DIAMOND;
    public static Item MULTITOOL_NETHERITE;
    public static Item SICKLE_IRON;
    public static Item SICKLE_DIAMOND;
    public static Item SICKLE_NETHERITE;
    private static boolean inited;

    private ModItems() {
    }

    private static Item reg(String path, Function<Item.Settings, Item> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of("rucksackplus", path));
        return Registry.register(Registries.ITEM, key, factory.apply(settings.registryKey(key)));
    }

    /** Ein Werkzeug fuer alles: Schwert, Spitzhacke, Axt, Schaufel und Hacke in einem. Haelt doppelt so lange. */
    private static Item.Settings multi(ToolMaterial m, boolean fireproof) {
        RegistryEntryLookup<Block> l = Registries.createEntryLookup(Registries.BLOCK);
        final float bonus = 1.10f; // Multitool baut alles 10 % schneller als das Einzelwerkzeug der gleichen Stufe
        final float sp = m.speed() * bonus;
        List<Rule> rules = List.of(
                Rule.ofNeverDropping(l.getOrThrow(m.incorrectBlocksForDrops())),
                Rule.ofAlwaysDropping(RegistryEntryList.of(Blocks.COBWEB.getRegistryEntry()), 15.0f * bonus),
                Rule.of(l.getOrThrow(BlockTags.SWORD_INSTANTLY_MINES), Float.MAX_VALUE),
                Rule.ofAlwaysDropping(l.getOrThrow(BlockTags.PICKAXE_MINEABLE), sp),
                Rule.ofAlwaysDropping(l.getOrThrow(BlockTags.AXE_MINEABLE), sp),
                Rule.ofAlwaysDropping(l.getOrThrow(BlockTags.SHOVEL_MINEABLE), sp),
                Rule.ofAlwaysDropping(l.getOrThrow(BlockTags.HOE_MINEABLE), sp),
                Rule.of(l.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5f * bonus));
        Item.Settings s = new Item.Settings().sword(m, 3.0f, -2.4f)
                .maxDamage(m.durability() * 2)
                .component(DataComponentTypes.TOOL, new ToolComponent(rules, 1.0f, 1, true));
        return fireproof ? s.fireproof() : s;
    }

    private static Item.Settings sickle(ToolMaterial m, boolean fireproof) {
        Item.Settings s = new Item.Settings().hoe(m, -2.0f, -1.0f);
        return fireproof ? s.fireproof() : s;
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        MULTITOOL_IRON = reg("multitool_iron", MultitoolItem::new, multi(ToolMaterial.IRON, false));
        MULTITOOL_DIAMOND = reg("multitool_diamond", MultitoolItem::new, multi(ToolMaterial.DIAMOND, false));
        MULTITOOL_NETHERITE = reg("multitool_netherite", MultitoolItem::new, multi(ToolMaterial.NETHERITE, true));
        SICKLE_IRON = reg("sickle_iron", s -> new SickleItem(s, 1), sickle(ToolMaterial.IRON, false));
        SICKLE_DIAMOND = reg("sickle_diamond", s -> new SickleItem(s, 2), sickle(ToolMaterial.DIAMOND, false));
        SICKLE_NETHERITE = reg("sickle_netherite", s -> new SickleItem(s, 3), sickle(ToolMaterial.NETHERITE, true));
    }
}
