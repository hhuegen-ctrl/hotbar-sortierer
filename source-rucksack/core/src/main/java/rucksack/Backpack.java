package rucksack;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Daten des Rucksacks: Ausbaustufe und Inhalt, am Spieler gespeichert. */
public final class Backpack {
    public static final int BASE_ROWS = 3;
    public static final int MAX_ROWS = 5;
    public static final int COST_LEVELS = 10;
    public static final int MAX_SLOTS = MAX_ROWS * 9;

    public static AttachmentType<Integer> LEVEL;
    public static AttachmentType<List<ItemStack>> CONTENTS;

    private Backpack() {
    }

    static void register() {
        LEVEL = AttachmentRegistry.create(Identifier.of("rucksackplus", "level"),
                b -> b.persistent(Codec.INT).copyOnDeath().initializer(() -> 0));
        CONTENTS = AttachmentRegistry.create(Identifier.of("rucksackplus", "contents"),
                b -> b.persistent(ItemStack.OPTIONAL_CODEC.listOf()).copyOnDeath().initializer(ArrayList::new));
    }

    /** Anzahl gekaufter Ausbauten (0 bis 2). */
    public static int level(ServerPlayerEntity p) {
        Integer v = p.getAttached(LEVEL);
        return v == null ? 0 : Math.max(0, Math.min(MAX_ROWS - BASE_ROWS, v));
    }

    public static void setLevel(ServerPlayerEntity p, int level) {
        p.setAttached(LEVEL, level);
    }

    public static int rows(ServerPlayerEntity p) {
        return BASE_ROWS + level(p);
    }

    public static List<ItemStack> contents(ServerPlayerEntity p) {
        List<ItemStack> list = p.getAttached(CONTENTS);
        return list == null ? new ArrayList<>() : list;
    }

    public static void setContents(ServerPlayerEntity p, List<ItemStack> list) {
        p.setAttached(CONTENTS, list);
    }

    public static void open(ServerPlayerEntity p) {
        BackpackView view = new BackpackView(p);
        p.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inv, player) -> new BackpackHandler(syncId, inv, view, p),
                Text.literal("Rucksack")));
    }
}
