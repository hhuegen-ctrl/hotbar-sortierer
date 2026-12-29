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
        RegistryKey<Item> rk = RegistryKey.of(RegistryKeys.ITEM, Identifier.of("rucksackplus", "lab_room"));
        LAB_ROOM = Registry.register(Registries.ITEM, rk, new LabRoomItem(new Item.Settings().maxCount(1).registryKey(rk)));
    }
}
