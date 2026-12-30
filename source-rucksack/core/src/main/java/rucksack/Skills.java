package rucksack;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Skillbaum: Fuer jedes erreichte Level gibt es 1 Skillpunkt (das hoechste je erreichte Level zaehlt, Einzahlen auf die
 * XP-Bank kostet also keine Punkte). Punkte werden gegen dauerhafte Verbesserungen getauscht.
 */
public final class Skills {
    public record Skill(String id, String name, Item icon, int max, int cost, Holder<Attribute> attr, double perStep,
            Operation op, Holder<Attribute> attr2, double perStep2, String effect) {
    }

    public static final List<Skill> ALL = List.of(
            new Skill("herz", "Mehr Leben", Items.GOLDEN_APPLE, 10, 2, Attributes.MAX_HEALTH, 2.0, Operation.ADD_VALUE, null, 0, "+1 Herz"),
            new Skill("angriff", "Angriffsschaden", Items.DIAMOND_SWORD, 10, 2, Attributes.ATTACK_DAMAGE, 0.05, Operation.ADD_MULTIPLIED_TOTAL, null, 0, "+5 % Angriffsschaden"),
            new Skill("mining", "Abbau-Tempo", Items.DIAMOND_PICKAXE, 10, 1, Attributes.BLOCK_BREAK_SPEED, 0.05, Operation.ADD_MULTIPLIED_TOTAL, null, 0, "+5 % Abbau-Tempo"),
            new Skill("tempo", "Lauftempo", Items.SUGAR, 5, 1, Attributes.MOVEMENT_SPEED, 0.03, Operation.ADD_MULTIPLIED_TOTAL, null, 0, "+3 % Lauftempo"),
            new Skill("ruestung", "Zähe Haut", Items.IRON_CHESTPLATE, 10, 2, Attributes.ARMOR, 1.0, Operation.ADD_VALUE, null, 0, "+1 Rüstung"),
            new Skill("reichweite", "Lange Arme", Items.STICK, 4, 1, Attributes.BLOCK_INTERACTION_RANGE, 0.4, Operation.ADD_VALUE, Attributes.ENTITY_INTERACTION_RANGE, 0.4, "+0,4 Blöcke Reichweite"),
            new Skill("fall", "Katzenlandung", Items.FEATHER, 5, 1, Attributes.FALL_DAMAGE_MULTIPLIER, -0.1, Operation.ADD_VALUE, null, 0, "-10 % Fallschaden"),
            new Skill("glueck", "Glückspilz", Items.RABBIT_FOOT, 5, 1, Attributes.LUCK, 1.0, Operation.ADD_VALUE, null, 0, "+1 Glück (mehr Beute)"),
            new Skill("standfest", "Standfest", Items.SHIELD, 5, 1, Attributes.KNOCKBACK_RESISTANCE, 0.1, Operation.ADD_VALUE, null, 0, "+10 % Rückstoß-Schutz"),
            new Skill("sammler", "Sammler", Items.ENDER_EYE, 5, 1, null, 0, Operation.ADD_VALUE, null, 0, "+2 Blöcke Magnet-Reichweite (/magnet)"));

    private static final int[] SLOT = { 10, 11, 12, 13, 14, 15, 16, 19, 20, 21 };
    private static final int INFO = 4;
    private static final int RESET = 25;

    public static AttachmentType<List<Integer>> LEVELS;
    public static AttachmentType<Integer> BEST;
    /** Geschenkte Skillpunkte (zum Beispiel vom Hardcore-Start). */
    public static AttachmentType<Integer> BONUS;
    private static boolean inited;

    private Skills() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        LEVELS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "skill_levels"),
                b -> b.persistent(Codec.INT.listOf()).copyOnDeath().initializer(ArrayList::new));
        BEST = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "skill_best_level"),
                b -> b.persistent(Codec.INT).copyOnDeath().initializer(() -> 0));
        BONUS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "skill_bonus"),
                b -> b.persistent(Codec.INT).copyOnDeath().initializer(() -> 0));
        PayloadTypeRegistry.serverboundPlay().register(OpenSkillsPayload.ID, OpenSkillsPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OpenSkillsPayload.ID, (payload, ctx) -> open(ctx.player()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            track(handler.getPlayer());
            apply(handler.getPlayer(), false);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> apply(now, false));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 == 0) {
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    track(p);
                }
            }
        });
    }

    public static int level(ServerPlayer p, int index) {
        List<Integer> l = p.getAttached(LEVELS);
        return l == null || index >= l.size() ? 0 : l.get(index);
    }

    public static int level(ServerPlayer p, String id) {
        for (int i = 0; i < ALL.size(); i++) {
            if (ALL.get(i).id().equals(id)) {
                return level(p, i);
            }
        }
        return 0;
    }

    private static void setLevel(ServerPlayer p, int index, int value) {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < ALL.size(); i++) {
            l.add(level(p, i));
        }
        l.set(index, value);
        p.setAttached(LEVELS, l);
    }

    /** Merkt sich das hoechste je erreichte Level. */
    public static void track(ServerPlayer p) {
        Integer best = p.getAttached(BEST);
        if (best == null || p.experienceLevel > best) {
            p.setAttached(BEST, p.experienceLevel);
        }
    }

    public static int earned(ServerPlayer p) {
        track(p);
        Integer b = p.getAttached(BEST);
        Integer bonus = p.getAttached(BONUS);
        return (b == null ? 0 : b) + (bonus == null ? 0 : bonus);
    }

    public static int spent(ServerPlayer p) {
        int sum = 0;
        for (int i = 0; i < ALL.size(); i++) {
            sum += level(p, i) * ALL.get(i).cost();
        }
        return sum;
    }

    public static int free(ServerPlayer p) {
        return earned(p) - spent(p);
    }

    /** Legt die Werte als Eigenschaften auf den Spieler (nicht dauerhaft gespeichert, wird bei jedem Betreten neu gesetzt). */
    public static void apply(ServerPlayer p, boolean healGain) {
        for (int i = 0; i < ALL.size(); i++) {
            Skill s = ALL.get(i);
            int n = level(p, i);
            set(p, s.attr(), s.id(), n * s.perStep(), s.op(), n);
            set(p, s.attr2(), s.id() + "_2", n * s.perStep2(), s.op(), n);
        }
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
    }

    private static void set(ServerPlayer p, Holder<Attribute> attr, String id, double amount, Operation op, int n) {
        if (attr == null) {
            return;
        }
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) {
            return;
        }
        Identifier mid = Identifier.fromNamespaceAndPath("rucksackplus", "skill_" + id);
        if (n <= 0) {
            inst.removeModifier(mid);
        } else {
            inst.addOrUpdateTransientModifier(new AttributeModifier(mid, amount, op));
        }
    }

    /** Kauft eine Stufe. Gibt true zurueck, wenn es geklappt hat. */
    public static boolean buy(ServerPlayer p, int index) {
        Skill s = ALL.get(index);
        int n = level(p, index);
        if (n >= s.max()) {
            p.sendOverlayMessage(Component.literal(s.name() + " ist schon auf der höchsten Stufe.").withStyle(ChatFormatting.YELLOW));
            return false;
        }
        if (free(p) < s.cost()) {
            p.sendOverlayMessage(Component.literal("Zu wenig Skillpunkte: " + s.cost() + " nötig, du hast " + free(p) + ".").withStyle(ChatFormatting.RED));
            return false;
        }
        setLevel(p, index, n + 1);
        apply(p, true);
        if (s.id().equals("herz")) {
            p.heal(2.0f);
        }
        p.sendOverlayMessage(Component.literal(s.name() + " Stufe " + (n + 1) + ": " + s.effect()).withStyle(ChatFormatting.GREEN));
        return true;
    }

    public static void reset(ServerPlayer p) {
        p.setAttached(LEVELS, new ArrayList<>());
        apply(p, false);
        p.sendOverlayMessage(Component.literal("Alle Skills zurückgesetzt, du hast deine Punkte wieder.").withStyle(ChatFormatting.YELLOW));
    }

    // ----------------------------------------------------------- Menue

    public static void open(ServerPlayer p) {
        Gui.open(p, Component.literal("Skillbaum"), 3, Skills::fill, (pl, slot, gui) -> {
            for (int i = 0; i < SLOT.length; i++) {
                if (slot == SLOT[i]) {
                    buy(pl, i);
                    gui.refresh();
                    return;
                }
            }
            if (slot == RESET) {
                reset(pl);
                gui.refresh();
            }
        });
    }

    static void fill(ServerPlayer p, net.minecraft.world.SimpleContainer box) {
        box.setItem(INFO, Gui.item(Items.EXPERIENCE_BOTTLE, Component.literal("Skillpunkte: " + free(p)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Gui.grey("Für jedes erreichte Level gibt es 1 Punkt (plus Startgeschenk)."),
                Gui.grey("Erreicht: " + earned(p) + ", ausgegeben: " + spent(p))));
        for (int i = 0; i < ALL.size(); i++) {
            Skill s = ALL.get(i);
            int n = level(p, i);
            boolean full = n >= s.max();
            ItemStack st = Gui.item(s.icon(),
                    Component.literal(s.name() + "  " + n + "/" + s.max()).withStyle(full ? ChatFormatting.GOLD : ChatFormatting.GREEN, ChatFormatting.BOLD),
                    Gui.grey("Jede Stufe: " + s.effect()),
                    Gui.grey("Jetzt: " + (n == 0 ? "nichts" : total(s, n))),
                    full ? Component.literal("Höchste Stufe").withStyle(ChatFormatting.GOLD)
                            : Component.literal("Klick: Stufe kaufen (" + s.cost() + " Punkt" + (s.cost() > 1 ? "e" : "") + ")").withStyle(free(p) >= s.cost() ? ChatFormatting.YELLOW : ChatFormatting.RED));
            box.setItem(SLOT[i], st);
        }
        box.setItem(RESET, Gui.item(Items.BARRIER, Component.literal("Alles zurücksetzen").withStyle(ChatFormatting.RED),
                Gui.grey("Gibt alle ausgegebenen Punkte zurück.")));
    }

    private static String total(Skill s, int n) {
        return switch (s.id()) {
            case "herz" -> "+" + n + " Herz" + (n > 1 ? "en" : "");
            case "angriff", "mining" -> "+" + (n * 5) + " %";
            case "tempo" -> "+" + (n * 3) + " %";
            case "ruestung" -> "+" + n + " Rüstung";
            case "reichweite" -> "+" + String.format(java.util.Locale.GERMANY, "%.1f", n * 0.4) + " Blöcke";
            case "fall" -> "-" + (n * 10) + " % Fallschaden";
            case "glueck" -> "+" + n + " Glück";
            case "standfest" -> "+" + (n * 10) + " %";
            default -> "+" + (n * 2) + " Blöcke Magnet";
        };
    }
}
