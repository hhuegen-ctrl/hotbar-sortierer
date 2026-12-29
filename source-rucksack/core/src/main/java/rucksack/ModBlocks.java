package rucksack;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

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
        Identifier id = Identifier.fromNamespaceAndPath("rucksackplus", "lab_table");
        ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, id);
        LAB_TABLE = Registry.register(BuiltInRegistries.BLOCK, bk,
                new LabTableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ENCHANTING_TABLE).setId(bk)));
        LAB_TABLE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id,
                FabricBlockEntityTypeBuilder.create(LabTableEntity::new, LAB_TABLE).build());
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, id);
        LAB_TABLE_ITEM = Registry.register(BuiltInRegistries.ITEM, ik,
                new BlockItem(LAB_TABLE, new Item.Properties().useBlockDescriptionPrefix().setId(ik)));
        Identifier cid = Identifier.fromNamespaceAndPath("rucksackplus", "lab_chest");
        ResourceKey<Block> cbk = ResourceKey.create(Registries.BLOCK, cid);
        LAB_CHEST = Registry.register(BuiltInRegistries.BLOCK, cbk,
                new UpgradeChestBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ENCHANTING_TABLE).setId(cbk)));
        ResourceKey<Item> cik = ResourceKey.create(Registries.ITEM, cid);
        LAB_CHEST_ITEM = Registry.register(BuiltInRegistries.ITEM, cik,
                new BlockItem(LAB_CHEST, new Item.Properties().useBlockDescriptionPrefix().setId(cik)));
        Identifier kid = Identifier.fromNamespaceAndPath("rucksackplus", "cockpit");
        ResourceKey<Block> kbk = ResourceKey.create(Registries.BLOCK, kid);
        COCKPIT = Registry.register(BuiltInRegistries.BLOCK, kbk,
                new CockpitBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).setId(kbk)));
        ResourceKey<Item> kik = ResourceKey.create(Registries.ITEM, kid);
        COCKPIT_ITEM = Registry.register(BuiltInRegistries.ITEM, kik,
                new BlockItem(COCKPIT, new Item.Properties().useBlockDescriptionPrefix().setId(kik)));
        ResourceKey<Item> rk = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("rucksackplus", "lab_room"));
        LAB_ROOM = Registry.register(BuiltInRegistries.ITEM, rk, new LabRoomItem(new Item.Properties().stacksTo(1).setId(rk)));
    }
}
