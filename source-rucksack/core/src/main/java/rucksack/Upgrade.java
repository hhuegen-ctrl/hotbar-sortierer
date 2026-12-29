package rucksack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** Charakter-Upgrade: Kosten, Fortschritt (wird "gefressen"), Freischalten fuer 1000 Level. */
public final class Upgrade {
    public record Req(String key, String label, int count, Predicate<ItemStack> match) {
    }

    public static final int LEVELS = 1000;

    public static final List<Req> REQS = List.of(
            new Req("netherite_block", "Netherit-Blöcke", 9, s -> s.isOf(Items.NETHERITE_BLOCK)),
            new Req("diamond_block", "Diamantblöcke", 300, s -> s.isOf(Items.DIAMOND_BLOCK)),
            new Req("mace", "Streitkolben", 4, s -> s.isOf(Items.MACE)),
            new Req("n_helmet", "Netherit-Helme", 4, s -> s.isOf(Items.NETHERITE_HELMET)),
            new Req("n_chest", "Netherit-Brustpanzer", 4, s -> s.isOf(Items.NETHERITE_CHESTPLATE)),
            new Req("n_legs", "Netherit-Hosen", 4, s -> s.isOf(Items.NETHERITE_LEGGINGS)),
            new Req("n_boots", "Netherit-Stiefel", 4, s -> s.isOf(Items.NETHERITE_BOOTS)),
            new Req("d_helmet", "Diamant-Helme", 10, s -> s.isOf(Items.DIAMOND_HELMET)),
            new Req("d_chest", "Diamant-Brustpanzer", 10, s -> s.isOf(Items.DIAMOND_CHESTPLATE)),
            new Req("d_legs", "Diamant-Hosen", 10, s -> s.isOf(Items.DIAMOND_LEGGINGS)),
            new Req("d_boots", "Diamant-Stiefel", 10, s -> s.isOf(Items.DIAMOND_BOOTS)),
            new Req("multitool", "Netherit-Multitools", 4, s -> s.isOf(ModItems.MULTITOOL_NETHERITE)),
            new Req("book", "Verzauberte Bücher", 100, s -> s.isOf(Items.ENCHANTED_BOOK)),
            new Req("elytra", "Elytren", 10, s -> s.isOf(Items.ELYTRA)),
            new Req("rocket", "Raketen (Flugdauer 3)", 500, s -> {
                FireworksComponent f = s.get(DataComponentTypes.FIREWORKS);
                return s.isOf(Items.FIREWORK_ROCKET) && f != null && f.flightDuration() == 3;
            }),
            new Req("tnt", "TNT", 200, s -> s.isOf(Items.TNT)));

    public static AttachmentType<Map<String, Integer>> PROGRESS;
    public static AttachmentType<Boolean> UNLOCKED;
    private static boolean inited;

    private Upgrade() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        PROGRESS = AttachmentRegistry.create(Identifier.of("rucksackplus", "upgrade_progress"),
                b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).initializer(HashMap::new).copyOnDeath());
        UNLOCKED = AttachmentRegistry.create(Identifier.of("rucksackplus", "upgrade_unlocked"),
                b -> b.persistent(Codec.BOOL).initializer(() -> false).copyOnDeath());
        PayloadTypeRegistry.playS2C().register(OpenUpgradePayload.ID, OpenUpgradePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(UpgradeActionPayload.ID, UpgradeActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(UpgradeActionPayload.ID, (payload, ctx) -> {
            ServerPlayerEntity p = ctx.player();
            if (payload.action() == 0) {
                openChest(p);
            } else if (payload.action() == 1) {
                tryUnlock(p);
                sendList(p);
            } else if (payload.action() == 2) {
                creativeFill(p);
                sendList(p);
            } else if (payload.action() == 3) {
                Aircraft.backToNormal(p);
            }
        });
    }

    /** Kreativmodus: alles auf einmal abgeben. Im Survival passiert nichts. */
    public static void creativeFill(ServerPlayerEntity p) {
        if (!p.isCreative()) {
            return;
        }
        Map<String, Integer> full = new HashMap<>();
        for (Req r : REQS) {
            full.put(r.key(), r.count());
        }
        p.setAttached(PROGRESS, full);
        if (!unlocked(p)) {
            p.sendMessage(Text.literal("Alles abgegeben! Jetzt im Menü „Freischalten“ drücken (1000 Level).").formatted(Formatting.GREEN, Formatting.BOLD), true);
        }
    }

    public static boolean unlocked(PlayerEntity p) {
        return Boolean.TRUE.equals(p.getAttached(UNLOCKED));
    }

    public static int progress(PlayerEntity p, Req r) {
        Map<String, Integer> m = p.getAttached(PROGRESS);
        return m == null ? 0 : m.getOrDefault(r.key(), 0);
    }

    public static boolean allItemsDone(PlayerEntity p) {
        for (Req r : REQS) {
            if (progress(p, r) < r.count()) {
                return false;
            }
        }
        return true;
    }

    public static void sendList(ServerPlayerEntity p) {
        List<Integer> counts = new ArrayList<>();
        for (Req r : REQS) {
            counts.add(Math.min(progress(p, r), r.count()));
        }
        ServerPlayNetworking.send(p, new OpenUpgradePayload(counts, unlocked(p)));
    }

    /** Frisst alles, was noch gebraucht wird, aus dem Behaelter. Der Rest bleibt liegen. */
    public static int absorb(ServerPlayerEntity p, SimpleInventory inv) {
        Map<String, Integer> m = new HashMap<>();
        Map<String, Integer> old = p.getAttached(PROGRESS);
        if (old != null) {
            m.putAll(old);
        }
        int eaten = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty()) {
                continue;
            }
            for (Req r : REQS) {
                if (!r.match().test(s)) {
                    continue;
                }
                int need = r.count() - m.getOrDefault(r.key(), 0);
                if (need > 0) {
                    int n = Math.min(need, s.getCount());
                    s.decrement(n);
                    m.put(r.key(), m.getOrDefault(r.key(), 0) + n);
                    eaten += n;
                }
                break;
            }
        }
        if (eaten > 0) {
            boolean was = allItemsDone(p);
            p.setAttached(PROGRESS, m);
            if (!was && allItemsDone(p) && !unlocked(p)) {
                p.sendMessage(Text.literal("Alles abgegeben! Jetzt im Menü „Freischalten“ drücken (1000 Level).").formatted(Formatting.GREEN, Formatting.BOLD), true);
            } else {
                p.sendMessage(Text.literal("Die Labor-Truhe hat " + eaten + " Gegenstände verschluckt.").formatted(Formatting.AQUA), true);
            }
        }
        return eaten;
    }

    /** Behaelter, der alle gebrauchten Gegenstaende sofort verschluckt. */
    static final class EatInv extends SimpleInventory {
        private final ServerPlayerEntity player;
        private boolean busy;

        EatInv(ServerPlayerEntity p) {
            super(27);
            this.player = p;
        }

        @Override
        public void markDirty() {
            super.markDirty();
            if (busy) {
                return;
            }
            busy = true;
            try {
                absorb(player, this);
            } finally {
                busy = false;
            }
        }
    }

    static final class Handler extends GenericContainerScreenHandler {
        private final EatInv inv;

        Handler(int syncId, PlayerInventory pInv, EatInv inv) {
            super(ScreenHandlerType.GENERIC_9X3, syncId, pInv, inv, 3);
            this.inv = inv;
        }

        @Override
        public void onClosed(PlayerEntity player) {
            super.onClosed(player);
            this.dropInventory(player, this.inv); // was nicht gebraucht wird, bekommt man zurueck
            if (player instanceof ServerPlayerEntity sp) {
                sendList(sp);
            }
        }
    }

    public static void openChest(ServerPlayerEntity p) {
        p.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, pInv, pl) -> new Handler(syncId, pInv, new EatInv(p)),
                Text.translatable("rucksackplus.upgrade.chest")));
    }

    /** Schaltet das Upgrade frei: alle Gegenstaende abgegeben und mindestens 1000 Level auf einmal. */
    public static boolean tryUnlock(ServerPlayerEntity p) {
        if (unlocked(p)) {
            p.sendMessage(Text.literal("Du hast das Upgrade schon.").formatted(Formatting.GREEN), true);
            return false;
        }
        if (!allItemsDone(p)) {
            p.sendMessage(Text.literal("Es fehlen noch Gegenstände (siehe Liste).").formatted(Formatting.RED), true);
            return false;
        }
        if (p.experienceLevel < LEVELS) {
            p.sendMessage(Text.literal("Du brauchst " + LEVELS + " Level, du hast " + p.experienceLevel + ".").formatted(Formatting.RED), true);
            return false;
        }
        p.addExperienceLevels(-LEVELS);
        p.setAttached(UNLOCKED, true);
        announce(p);
        return true;
    }

    /** Grosse Meldung auf dem Bildschirm plus die Tasten (zeigt die Tasten so, wie sie beim Spieler belegt sind). */
    public static void announce(ServerPlayerEntity p) {
        try {
            p.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket(10, 80, 20));
            p.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.SubtitleS2CPacket(
                    Text.literal("Du kannst dich jetzt in den Käfer verwandeln").formatted(Formatting.AQUA)));
            p.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.TitleS2CPacket(
                    Text.literal("Verwandlung freigeschaltet!").formatted(Formatting.GOLD, Formatting.BOLD)));
        } catch (RuntimeException e) {
            // ohne Verbindung (Test) gibt es keinen Bildschirm
        }
        p.sendMessage(Text.literal("Verwandlung freigeschaltet! Deine Tasten:").formatted(Formatting.GOLD, Formatting.BOLD), false);
        p.sendMessage(Text.keybind("key.rucksackplus.transform").formatted(Formatting.YELLOW)
                .append(Text.literal(" = normal ⇄ großer Käfer (5x5x3, 50 Herzen)").formatted(Formatting.WHITE)), false);
        p.sendMessage(Text.keybind("key.rucksackplus.wings").formatted(Formatting.YELLOW)
                .append(Text.literal(" = Flügel aus-/einklappen (Käfer mit Flügeln, fliegen mit Raketen)").formatted(Formatting.WHITE)), false);
        p.sendMessage(Text.keybind("key.rucksackplus.base").formatted(Formatting.YELLOW)
                .append(Text.literal(" = in die Basis (nur als großer Käfer); zurück über das Führerhaus").formatted(Formatting.WHITE)), false);
    }
}
