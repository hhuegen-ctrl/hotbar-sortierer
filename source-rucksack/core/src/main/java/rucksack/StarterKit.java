package rucksack;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** In einer Hardcore-Welt gibt es beim ersten Betreten ein Startpaket: Full Diamond. */
public final class StarterKit {
    public static AttachmentType<Boolean> GIVEN;
    public static AttachmentType<Boolean> ELYTRA_GIVEN;

    private StarterKit() {
    }

    public static void init() {
        GIVEN = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "kit_given"),
                b -> b.persistent(Codec.BOOL).initializer(() -> false));
        ELYTRA_GIVEN = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "kit_elytra_given"),
                b -> b.persistent(Codec.BOOL).initializer(() -> false));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer p = handler.player;
            if (server.isHardcore() && !Boolean.TRUE.equals(p.getAttached(GIVEN))) {
                give(p);
                VillageStart.onFirstJoin(server, p);
                p.setAttached(GIVEN, true);
                p.setAttached(ELYTRA_GIVEN, true);
            } else if (server.isHardcore() && !Boolean.TRUE.equals(p.getAttached(ELYTRA_GIVEN))) {
                // Wer das Startpaket schon hatte, bekommt die Elytra einmal nachtraeglich
                giveElytra(p);
                p.setAttached(ELYTRA_GIVEN, true);
            }
        });
    }

    /** Diamantruestung angezogen, dazu Diamant-Multitool, Power-5-Bogen mit einem Stack Pfeile und die Elytra. */
    public static void give(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        p.getInventory().add(new ItemStack(ModItems.MULTITOOL_DIAMOND));
        p.getInventory().add(startBow(p));
        p.getInventory().add(new ItemStack(Items.ARROW, Items.ARROW.getDefaultMaxStackSize()));
        p.getInventory().add(enchanted(p, new ItemStack(Items.MACE), net.minecraft.world.item.enchantment.Enchantments.WIND_BURST, 3));
        p.getInventory().add(new ItemStack(Items.TOTEM_OF_UNDYING));
        giveElytra(p);
        p.getInventory().add(Spawners.spawnerItem("minecraft:creeper"));
        p.getInventory().add(new ItemStack(Items.EMERALD, 10));
        ItemStack pack = TravelerPack.create();
        if (!pack.isEmpty()) {
            p.getInventory().placeItemBackInInventory(pack, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        p.setAttached(Skills.BONUS, 10);
        // Käfer-Verwandlung ist von Anfang an frei: nichts abgeben, keine 100 Level
        p.setAttached(Upgrade.UNLOCKED, true);
        p.sendSystemMessage(Component.literal("Hardcore-Startpaket: Full Diamond, Diamant-Multitool, Power-5-Bogen mit einem Stack Pfeilen, Mace mit Windstoß 3, ein Totem, Elytra mit Mending und Unbreaking 3, einen Enderman-Rucksack (Netherit, 10 Upgrades mit Wassertank, Taste B), ein Creeper-Spawner, 10 Smaragde und 10 Skillpunkte (Taste K) und die Käfer-Verwandlung ist schon freigeschaltet. Viel Erfolg!"));
    }

    private static ItemStack enchanted(ServerPlayer p, ItemStack s, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key, int level) {
        var reg = p.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        s.enchant(reg.getOrThrow(key), level);
        return s;
    }

    /** Bogen mit Power 5. */
    public static ItemStack startBow(ServerPlayer p) {
        return enchanted(p, new ItemStack(Items.BOW), net.minecraft.world.item.enchantment.Enchantments.POWER, 5);
    }

    /** Elytra mit normaler Haltbarkeit, Mending und Unbreaking 3 (liegt im Inventar, damit die Brustplatte angezogen bleibt). */
    public static ItemStack startElytra(ServerPlayer p) {
        ItemStack e = new ItemStack(Items.ELYTRA);
        enchanted(p, e, net.minecraft.world.item.enchantment.Enchantments.MENDING, 1);
        enchanted(p, e, net.minecraft.world.item.enchantment.Enchantments.UNBREAKING, 3);
        return e;
    }

    public static void giveElytra(ServerPlayer p) {
        p.getInventory().placeItemBackInInventory(startElytra(p), net.minecraft.util.Prediction.SERVER_ONLY);
    }
}
