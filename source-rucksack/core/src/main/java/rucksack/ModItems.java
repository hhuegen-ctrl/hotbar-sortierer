package rucksack;

import java.util.List;
import java.util.function.Function;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Tool.Rule;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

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

    private static Item reg(String path, Function<Item.Properties, Item> factory, Item.Properties settings) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("rucksackplus", path));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(settings.setId(key)));
    }

    /** Ein Werkzeug fuer alles: Schwert, Spitzhacke, Axt, Schaufel und Hacke in einem. Haelt doppelt so lange. */
    private static Item.Properties multi(ToolMaterial m, boolean fireproof) {
        final float bonus = 1.10f; // Multitool baut alles 10 % schneller als das Einzelwerkzeug der gleichen Stufe
        final float sp = m.speed() * bonus;
        Item.Properties s = new Item.Properties().sword(m, 3.0f, -2.4f)
                .durability(m.durability() * 2)
                // Die Block-Listen (Tags) gibt es erst nach dem Laden der Welt: Minecraft setzt diesen Bestandteil spaeter ein
                .delayedComponent(DataComponents.TOOL, l -> new Tool(List.of(
                        Rule.deniesDrops(l.getOrThrow(m.incorrectBlocksForDrops())),
                        Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0f * bonus),
                        Rule.overrideSpeed(l.getOrThrow(BlockTags.SWORD_INSTANTLY_MINES), Float.MAX_VALUE),
                        Rule.minesAndDrops(l.getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE), sp),
                        Rule.minesAndDrops(l.getOrThrow(BlockTags.MINEABLE_WITH_AXE), sp),
                        Rule.minesAndDrops(l.getOrThrow(BlockTags.MINEABLE_WITH_SHOVEL), sp),
                        Rule.minesAndDrops(l.getOrThrow(BlockTags.MINEABLE_WITH_HOE), sp),
                        Rule.overrideSpeed(l.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5f * bonus)), 1.0f, 1, true));
        return fireproof ? s.fireResistant() : s;
    }

    private static Item.Properties sickle(ToolMaterial m, boolean fireproof) {
        Item.Properties s = new Item.Properties().hoe(m, -2.0f, -1.0f);
        return fireproof ? s.fireResistant() : s;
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
