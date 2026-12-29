package rucksack;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** In einer Hardcore-Welt gibt es beim ersten Betreten ein Startpaket: Full Iron. */
public final class StarterKit {
    public static AttachmentType<Boolean> GIVEN;
    public static AttachmentType<Boolean> ELYTRA_GIVEN;

    private StarterKit() {
    }

    public static void init() {
        GIVEN = AttachmentRegistry.create(Identifier.of("rucksackplus", "kit_given"),
                b -> b.persistent(Codec.BOOL).initializer(() -> false));
        ELYTRA_GIVEN = AttachmentRegistry.create(Identifier.of("rucksackplus", "kit_elytra_given"),
                b -> b.persistent(Codec.BOOL).initializer(() -> false));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            if (server.isHardcore() && !Boolean.TRUE.equals(p.getAttached(GIVEN))) {
                give(p);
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
    public static void give(ServerPlayerEntity p) {
        p.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        p.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        p.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        p.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        for (ItemStack s : new ItemStack[] { new ItemStack(Items.IRON_SWORD), new ItemStack(Items.IRON_PICKAXE),
                new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.IRON_HOE) }) {
            p.getInventory().insertStack(s);
        }
        giveElytra(p);
        p.sendMessage(Text.literal("Hardcore-Startpaket: Full Iron und eine Elytra (nur 50 Haltbarkeit). Viel Erfolg!"), false);
    }

    /** Elytra mit nur 50 Haltbarkeit (liegt im Inventar, damit die Eisen-Brustplatte angezogen bleiben kann). */
    public static ItemStack startElytra() {
        ItemStack e = new ItemStack(Items.ELYTRA);
        e.set(DataComponentTypes.MAX_DAMAGE, 50);
        e.set(DataComponentTypes.DAMAGE, 0);
        return e;
    }

    public static void giveElytra(ServerPlayerEntity p) {
        p.getInventory().offerOrDrop(startElytra());
    }
}
