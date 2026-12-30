package rucksack;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Der eigene Rucksack (verbreitertes Inventar) wurde entfernt, stattdessen gibt es Traveler's Backpack.
 * Diese Klasse raeumt nur noch auf: Was frueher im alten Rucksack lag, kommt beim Beitreten ins normale Inventar zurueck.
 */
public final class Backpack {
    public static AttachmentType<Integer> LEVEL;
    public static AttachmentType<List<ItemStack>> CONTENTS;
    private static boolean inited;

    private Backpack() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        // Die Datenfelder bleiben angemeldet, damit alte Spielstaende lesbar sind
        LEVEL = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "level"),
                b -> b.persistent(Codec.INT).copyOnDeath().initializer(() -> 0));
        CONTENTS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "contents"),
                b -> b.persistent(ItemStack.OPTIONAL_CODEC.listOf()).copyOnDeath().initializer(ArrayList::new));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> refund(handler.player));
    }

    /** Gibt Inhalt des alten Rucksacks zurueck und setzt ihn auf Stufe 0. Liefert die Zahl der zurueckgegebenen Stapel. */
    public static int refund(ServerPlayer p) {
        List<ItemStack> list = p.getAttached(CONTENTS);
        int n = 0;
        if (list != null) {
            for (ItemStack s : list) {
                if (!s.isEmpty()) {
                    p.getInventory().placeItemBackInInventory(s.copy(), net.minecraft.util.Prediction.SERVER_ONLY);
                    n++;
                }
            }
        }
        Integer lv = p.getAttached(LEVEL);
        if (n > 0 || (lv != null && lv > 0)) {
            p.setAttached(CONTENTS, new ArrayList<>());
            p.setAttached(LEVEL, 0);
            if (n > 0) {
                p.sendSystemMessage(Component.literal("Der alte Rucksack wurde entfernt. Was darin lag (" + n + " Stapel), liegt jetzt in deinem Inventar."));
            }
        }
        return n;
    }
}
