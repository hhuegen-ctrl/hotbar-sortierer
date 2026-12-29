package rucksack;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

/** Labortisch (Block) und Laborraum (Item). */
public final class ModBlocks {
    public static Block LAB_TABLE;
    public static BlockEntityType<LabTableEntity> LAB_TABLE_ENTITY;
    public static Item LAB_TABLE_ITEM;
    public static Item LAB_ROOM;
    public static Block LAB_CHEST;
    public static Item LAB_CHEST_ITEM;
    public static Block COCKPIT;
    public static Item COCKPIT_ITEM;
    private static boolean inited;

    private ModBlocks() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        Identifier id = Identifier.of("rucksackplus", "lab_table");
        RegistryKey<Block> bk = RegistryKey.of(RegistryKeys.BLOCK, id);
        LAB_TABLE = Registry.register(Registries.BLOCK, bk,
                new LabTableBlock(AbstractBlock.Settings.copy(Blocks.ENCHANTING_TABLE).registryKey(bk)));
        LAB_TABLE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id,
                FabricBlockEntityTypeBuilder.create(LabTableEntity::new, LAB_TABLE).build());
        RegistryKey<Item> ik = RegistryKey.of(RegistryKeys.ITEM, id);
        LAB_TABLE_ITEM = Registry.register(Registries.ITEM, ik,
                new BlockItem(LAB_TABLE, new Item.Settings().useBlockPrefixedTranslationKey().registryKey(ik)));
        Identifier cid = Identifier.of("rucksackplus", "lab_chest");
        RegistryKey<Block> cbk = RegistryKey.of(RegistryKeys.BLOCK, cid);
        LAB_CHEST = Registry.register(Registries.BLOCK, cbk,
                new UpgradeChestBlock(AbstractBlock.Settings.copy(Blocks.ENCHANTING_TABLE).registryKey(cbk)));
        RegistryKey<Item> cik = RegistryKey.of(RegistryKeys.ITEM, cid);
        LAB_CHEST_ITEM = Registry.register(Registries.ITEM, cik,
                new BlockItem(LAB_CHEST, new Item.Settings().useBlockPrefixedTranslationKey().registryKey(cik)));
        Identifier kid = Identifier.of("rucksackplus", "cockpit");
        RegistryKey<Block> kbk = RegistryKey.of(RegistryKeys.BLOCK, kid);
        COCKPIT = Registry.register(Registries.BLOCK, kbk,
                new CockpitBlock(AbstractBlock.Settings.copy(Blocks.BEDROCK).registryKey(kbk)));
        RegistryKey<Item> kik = RegistryKey.of(RegistryKeys.ITEM, kid);
        COCKPIT_ITEM = Registry.register(Registries.ITEM, kik,
                new BlockItem(COCKPIT, new Item.Settings().useBlockPrefixedTranslationKey().registryKey(kik)));
        RegistryKey<Item> rk = RegistryKey.of(RegistryKeys.ITEM, Identifier.of("rucksackplus", "lab_room"));
        LAB_ROOM = Registry.register(Registries.ITEM, rk, new LabRoomItem(new Item.Settings().maxCount(1).registryKey(rk)));
    }
}
