package rucksack.launcher;

import java.util.ArrayList;
import java.util.List;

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
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.world.rule.GameRules;

/** Rucksack: das Inventar (E) wird breiter, pro Ausbau kommen 3 Spalten dazu (3 Reihen x 3 Spalten = 9 Plaetze). */
public final class Backpack {
    /** Anzahl Ausbaustufen. */
    public static final int EXTRA_ROWS = 2;
    public static final int COLS_PER_LEVEL = 3;
    public static final int ROWS = 3;
    public static final int COST_LEVELS = 10;
    public static final int COLS = EXTRA_ROWS * COLS_PER_LEVEL;
    public static final int SLOTS = ROWS * COLS;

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

    /** Anzahl freigeschalteter Zusatz-Reihen (0 bis 2); auch auf dem Client lesbar. */
    public static int level(PlayerEntity p) {
        Integer v = p.getAttached(LEVEL);
        return v == null ? 0 : Math.max(0, Math.min(EXTRA_ROWS, v));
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

    /** Schaltet die naechste Reihe frei, wenn genug Level da sind. */
    public static boolean tryUpgrade(ServerPlayerEntity p) {
        int level = level(p);
        if (level >= EXTRA_ROWS) {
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
        p.sendMessage(Text.literal("Rucksack ausgebaut: jetzt " + (9 + COLS_PER_LEVEL * (level + 1)) + " Plätze pro Reihe!"), true);
        p.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        return true;
    }
}
