package rucksack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.world.rule.GameRules;

/**
 * Rucksack im Inventar (E). Stufe 1: 3 Spalten links, Stufe 2: 3 Spalten rechts (Reihen werden 12, dann 15 lang).
 * Stufe 3 und 4: je eine neue Reihe unter den drei Inventar-Reihen, ueber der Hotbar (15 Plaetze); die Hotbar rutscht nach unten.
 */
public final class Backpack {
    public static final int MAX_LEVEL = 4;
    public static final int SIDE_LEVELS = 2;
    public static final int COLS_PER_LEVEL = 3;
    public static final int ROWS = 3;
    public static final int SIDE_COLS = SIDE_LEVELS * COLS_PER_LEVEL;
    public static final int SIDE_SLOTS = ROWS * SIDE_COLS;
    public static final int BOTTOM_COLS = 9 + SIDE_COLS;
    public static final int BOTTOM_ROWS = MAX_LEVEL - SIDE_LEVELS;
    public static final int SLOTS = SIDE_SLOTS + BOTTOM_ROWS * BOTTOM_COLS;
    public static final int COST_LEVELS = 10;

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
        LEVEL = AttachmentRegistry.create(Identifier.of("rucksackplus", "level"),
                b -> b.persistent(Codec.INT).copyOnDeath().initializer(() -> 0)
                        .syncWith(PacketCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));
        CONTENTS = AttachmentRegistry.create(Identifier.of("rucksackplus", "contents"),
                b -> b.persistent(ItemStack.OPTIONAL_CODEC.listOf()).copyOnDeath().initializer(ArrayList::new));

        PayloadTypeRegistry.playC2S().register(UpgradePayload.ID, UpgradePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(UpgradePayload.ID,
                (payload, context) -> tryUpgrade(context.player()));

        // Beim Tod faellt der Rucksack-Inhalt wie das Inventar, ausser bei keepInventory
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayerEntity sp)) {
                return;
            }
            ServerWorld world = sp.getEntityWorld();
            if (world.getGameRules().getValue(GameRules.KEEP_INVENTORY)) {
                return;
            }
            for (ItemStack s : contents(sp)) {
                if (!s.isEmpty()) {
                    ItemScatterer.spawn(world, sp.getX(), sp.getY(), sp.getZ(), s.copy());
                }
            }
            setContents(sp, new ArrayList<>());
        });
    }

    /** Pixel, um die der normale Inhalt nach rechts rutscht (linke Rucksack-Spalten): ab Stufe 1. */
    public static final int LEFT_PX = COLS_PER_LEVEL * 18;
    /** Spalten links (Stufe 1) und rechts (Stufe 2) vom normalen Inventar. */
    public static final int LEFT_COLS = COLS_PER_LEVEL;

    /** Die Plaetze und ihre Lage im Inventar-Fenster (Slot 46 und weiter). Links Stufe 1, rechts Stufe 2. */
    public static void addSlots(PlayerEntity owner, Consumer<Slot> adder) {
        BackpackInv inv = new BackpackInv(owner);
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < SIDE_COLS; col++) {
                boolean left = col < LEFT_COLS;
                int x = left ? 8 + col * 18 : 8 + LEFT_PX + 9 * 18 + (col - LEFT_COLS) * 18;
                adder.accept(new BackpackSlot(inv, row * SIDE_COLS + col, x, 84 + row * 18, left ? 1 : 2, owner));
            }
        }
        for (int row = 0; row < BOTTOM_ROWS; row++) {
            for (int col = 0; col < BOTTOM_COLS; col++) {
                int x = bottomX(col);
                adder.accept(new BackpackSlot(inv, SIDE_SLOTS + row * BOTTOM_COLS + col, x, 138 + row * 18,
                        SIDE_LEVELS + row + 1, owner));
            }
        }
    }

    /** x-Lage einer Spalte der neuen unteren Reihen: 3 links, 9 beim normalen Inventar, 3 rechts. */
    public static int bottomX(int col) {
        if (col < LEFT_COLS) {
            return 8 + col * 18;
        }
        if (col < LEFT_COLS + 9) {
            return 8 + LEFT_PX + (col - LEFT_COLS) * 18;
        }
        return 8 + LEFT_PX + 9 * 18 + (col - LEFT_COLS - 9) * 18;
    }

    /** Aktuelle Ausbaustufe (0 bis 4); auch auf dem Client lesbar. */
    public static int level(PlayerEntity p) {
        Integer v = p.getAttached(LEVEL);
        return v == null ? 0 : Math.max(0, Math.min(MAX_LEVEL, v));
    }

    public static void setLevel(ServerPlayerEntity p, int level) {
        p.setAttached(LEVEL, level);
    }

    public static List<ItemStack> contents(ServerPlayerEntity p) {
        List<ItemStack> list = p.getAttached(CONTENTS);
        return list == null ? new ArrayList<>() : list;
    }

    public static void setContents(ServerPlayerEntity p, List<ItemStack> list) {
        p.setAttached(CONTENTS, list);
    }

    /** Naechster Ausbau, wenn genug Level da sind. */
    public static boolean tryUpgrade(ServerPlayerEntity p) {
        int level = level(p);
        if (level >= MAX_LEVEL) {
            return false;
        }
        boolean free = p.isCreative();
        if (!free && p.experienceLevel < COST_LEVELS) {
            p.sendMessage(Text.literal("Du brauchst " + COST_LEVELS + " Level für den nächsten Ausbau."), true);
            return false;
        }
        if (!free) {
            p.addExperienceLevels(-COST_LEVELS);
        }
        setLevel(p, level + 1);
        p.sendMessage(Text.literal(level + 1 <= SIDE_LEVELS
                ? "Rucksack ausgebaut: jetzt " + (9 + COLS_PER_LEVEL * (level + 1)) + " Plätze pro Reihe!"
                : "Rucksack ausgebaut: neue Reihe unten!"), true);
        p.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        return true;
    }
}
