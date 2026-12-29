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
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;

/** Charakter-Upgrade: Kosten, Fortschritt (wird "gefressen"), Freischalten fuer 1000 Level. */
public final class Upgrade {
    public record Req(String key, String label, int count, Predicate<ItemStack> match) {
    }

    public static final int LEVELS = 1000;

    public static final List<Req> REQS = List.of(
            new Req("netherite_block", "Netherit-Blöcke", 9, s -> s.is(Items.NETHERITE_BLOCK)),
            new Req("diamond_block", "Diamantblöcke", 300, s -> s.is(Items.DIAMOND_BLOCK)),
            new Req("mace", "Streitkolben", 4, s -> s.is(Items.MACE)),
            new Req("n_helmet", "Netherit-Helme", 4, s -> s.is(Items.NETHERITE_HELMET)),
            new Req("n_chest", "Netherit-Brustpanzer", 4, s -> s.is(Items.NETHERITE_CHESTPLATE)),
            new Req("n_legs", "Netherit-Hosen", 4, s -> s.is(Items.NETHERITE_LEGGINGS)),
            new Req("n_boots", "Netherit-Stiefel", 4, s -> s.is(Items.NETHERITE_BOOTS)),
            new Req("d_helmet", "Diamant-Helme", 10, s -> s.is(Items.DIAMOND_HELMET)),
            new Req("d_chest", "Diamant-Brustpanzer", 10, s -> s.is(Items.DIAMOND_CHESTPLATE)),
            new Req("d_legs", "Diamant-Hosen", 10, s -> s.is(Items.DIAMOND_LEGGINGS)),
            new Req("d_boots", "Diamant-Stiefel", 10, s -> s.is(Items.DIAMOND_BOOTS)),
            new Req("multitool", "Netherit-Multitools", 4, s -> s.is(ModItems.MULTITOOL_NETHERITE)),
            new Req("book", "Verzauberte Bücher", 100, s -> s.is(Items.ENCHANTED_BOOK)),
            new Req("elytra", "Elytren", 10, s -> s.is(Items.ELYTRA)),
            new Req("rocket", "Raketen (Flugdauer 3)", 500, s -> {
                Fireworks f = s.get(DataComponents.FIREWORKS);
                return s.is(Items.FIREWORK_ROCKET) && f != null && f.flightDuration() == 3;
            }),
            new Req("tnt", "TNT", 200, s -> s.is(Items.TNT)));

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
        PROGRESS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "upgrade_progress"),
                b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).initializer(HashMap::new).copyOnDeath());
        UNLOCKED = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "upgrade_unlocked"),
                b -> b.persistent(Codec.BOOL).initializer(() -> false).copyOnDeath());
        PayloadTypeRegistry.clientboundPlay().register(OpenUpgradePayload.ID, OpenUpgradePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(UpgradeActionPayload.ID, UpgradeActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(UpgradeActionPayload.ID, (payload, ctx) -> {
            ServerPlayer p = ctx.player();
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
    public static void creativeFill(ServerPlayer p) {
        if (!p.isCreative()) {
            return;
        }
        Map<String, Integer> full = new HashMap<>();
        for (Req r : REQS) {
            full.put(r.key(), r.count());
        }
        p.setAttached(PROGRESS, full);
        if (!unlocked(p)) {
            p.sendOverlayMessage(Component.literal("Alles abgegeben! Jetzt im Menü „Freischalten“ drücken (1000 Level).").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        }
    }

    public static boolean unlocked(Player p) {
        return Boolean.TRUE.equals(p.getAttached(UNLOCKED));
    }

    public static int progress(Player p, Req r) {
        Map<String, Integer> m = p.getAttached(PROGRESS);
        return m == null ? 0 : m.getOrDefault(r.key(), 0);
    }

    public static boolean allItemsDone(Player p) {
        for (Req r : REQS) {
            if (progress(p, r) < r.count()) {
                return false;
            }
        }
        return true;
    }

    public static void sendList(ServerPlayer p) {
        List<Integer> counts = new ArrayList<>();
        for (Req r : REQS) {
            counts.add(Math.min(progress(p, r), r.count()));
        }
        ServerPlayNetworking.send(p, new OpenUpgradePayload(counts, unlocked(p)));
    }

    /** Frisst alles, was noch gebraucht wird, aus dem Behaelter. Der Rest bleibt liegen. */
    public static int absorb(ServerPlayer p, SimpleContainer inv) {
        Map<String, Integer> m = new HashMap<>();
        Map<String, Integer> old = p.getAttached(PROGRESS);
        if (old != null) {
            m.putAll(old);
        }
        int eaten = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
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
                    s.shrink(n);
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
                p.sendOverlayMessage(Component.literal("Alles abgegeben! Jetzt im Menü „Freischalten“ drücken (1000 Level).").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            } else {
                p.sendOverlayMessage(Component.literal("Die Labor-Truhe hat " + eaten + " Gegenstände verschluckt.").withStyle(ChatFormatting.AQUA));
            }
        }
        return eaten;
    }

    /** Behaelter, der alle gebrauchten Gegenstaende sofort verschluckt. */
    static final class EatInv extends SimpleContainer {
        private final ServerPlayer player;
        private boolean busy;

        EatInv(ServerPlayer p) {
            super(27);
            this.player = p;
        }

        @Override
        public void setChanged() {
            super.setChanged();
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

    static final class Handler extends ChestMenu {
        private final EatInv inv;

        Handler(int syncId, Inventory pInv, EatInv inv) {
            super(MenuType.GENERIC_9x3, syncId, pInv, inv, 3);
            this.inv = inv;
        }

        @Override
        public void removed(Player player) {
            super.removed(player);
            this.clearContainer(player, this.inv); // was nicht gebraucht wird, bekommt man zurueck
            if (player instanceof ServerPlayer sp) {
                sendList(sp);
            }
        }
    }

    public static void openChest(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider(
                (syncId, pInv, pl) -> new Handler(syncId, pInv, new EatInv(p)),
                Component.translatable("rucksackplus.upgrade.chest")));
    }

    /** Schaltet das Upgrade frei: alle Gegenstaende abgegeben und mindestens 1000 Level auf einmal. */
    public static boolean tryUnlock(ServerPlayer p) {
        if (unlocked(p)) {
            p.sendOverlayMessage(Component.literal("Du hast das Upgrade schon.").withStyle(ChatFormatting.GREEN));
            return false;
        }
        if (!allItemsDone(p)) {
            p.sendOverlayMessage(Component.literal("Es fehlen noch Gegenstände (siehe Liste).").withStyle(ChatFormatting.RED));
            return false;
        }
        if (p.experienceLevel < LEVELS) {
            p.sendOverlayMessage(Component.literal("Du brauchst " + LEVELS + " Level, du hast " + p.experienceLevel + ".").withStyle(ChatFormatting.RED));
            return false;
        }
        p.giveExperienceLevels(-LEVELS);
        p.setAttached(UNLOCKED, true);
        announce(p);
        return true;
    }

    /** Grosse Meldung auf dem Bildschirm plus die Tasten (zeigt die Tasten so, wie sie beim Spieler belegt sind). */
    public static void announce(ServerPlayer p) {
        try {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 80, 20));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                    Component.literal("Du kannst dich jetzt in den Käfer verwandeln").withStyle(ChatFormatting.AQUA)));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                    Component.literal("Verwandlung freigeschaltet!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        } catch (RuntimeException e) {
            // ohne Verbindung (Test) gibt es keinen Bildschirm
        }
        p.sendSystemMessage(Component.literal("Verwandlung freigeschaltet! Deine Tasten:").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        p.sendSystemMessage(Component.keybind("key.rucksackplus.transform").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" = normal ⇄ großer Käfer (5x5x3, 50 Herzen)").withStyle(ChatFormatting.WHITE)));
        p.sendSystemMessage(Component.keybind("key.rucksackplus.wings").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" = Flügel aus-/einklappen (Käfer mit Flügeln, fliegen mit Raketen)").withStyle(ChatFormatting.WHITE)));
        p.sendSystemMessage(Component.keybind("key.rucksackplus.base").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" = in die Basis (nur als großer Käfer); zurück über das Führerhaus").withStyle(ChatFormatting.WHITE)));
    }
}
