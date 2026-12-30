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

/** In einer Hardcore-Welt gibt es beim ersten Betreten ein Startpaket: Full Iron. */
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

    /** Eisenruestung angezogen, dazu Schwert, Spitzhacke, Axt, Schaufel und Hacke (damit das Eisen-Multitool sofort craftbar ist). */
    public static void give(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        for (ItemStack s : new ItemStack[] { new ItemStack(Items.IRON_SWORD), new ItemStack(Items.IRON_PICKAXE),
                new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.IRON_HOE) }) {
            p.getInventory().add(s);
        }
        giveElytra(p);
        p.getInventory().add(Spawners.spawnerItem("minecraft:creeper"));
        p.getInventory().add(new ItemStack(Items.EMERALD, 10));
        p.setAttached(Skills.BONUS, 10);
        p.sendSystemMessage(Component.literal("Hardcore-Startpaket: Full Iron, eine Elytra (nur 50 Haltbarkeit), ein Creeper-Spawner, 10 Smaragde und 10 Skillpunkte (Taste K). Viel Erfolg!"));
    }

    /** Elytra mit nur 50 Haltbarkeit (liegt im Inventar, damit die Eisen-Brustplatte angezogen bleiben kann). */
    public static ItemStack startElytra() {
        ItemStack e = new ItemStack(Items.ELYTRA);
        e.set(DataComponents.MAX_DAMAGE, 50);
        e.set(DataComponents.DAMAGE, 0);
        return e;
    }

    public static void giveElytra(ServerPlayer p) {
        p.getInventory().placeItemBackInInventory(startElytra(), net.minecraft.util.Prediction.SERVER_ONLY);
    }
}
