package rucksack;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Kampfrang: Jeder Kill eines Monsters zaehlt. Mit den Kills waechst die Startruestung (Diamant, dann Schutz,
 * Netherit, weitere Verzauberungen) und die Herzen (am Ende doppelt so viele, auch als Kaefer).
 * Kills koennen auch an Spawnern abgeholt werden (Shift + Rechtsklick auf den Spawner).
 */
public final class Rank {
    /** Eine Stufe: ab so vielen Kills gilt sie, mit allem, was dazu gehoert. */
    public record Stage(long kills, String reward, int protection, boolean netherite, int unbreaking, boolean mending,
            int thorns, boolean extras, double hearts, boolean unbreakable, boolean glider) {
    }

    /** Die Leiter. Die Herzen sind ein Zuschlag auf alle Herzen: 1.0 = doppelt so viele. */
    public static final Stage[] STAGES = {
        new Stage(500, "Schutz I auf der ganzen Rüstung", 1, false, 0, false, 0, false, 0.10, false, false),
        new Stage(1_500, "Schutz II, mehr Herzen", 2, false, 0, false, 0, false, 0.20, false, false),
        new Stage(3_000, "Schutz III, mehr Herzen", 3, false, 0, false, 0, false, 0.30, false, false),
        new Stage(5_000, "Netherit-Rüstung, mehr Herzen", 3, true, 0, false, 0, false, 0.40, false, false),
        new Stage(8_000, "Schutz IV, mehr Herzen", 4, true, 0, false, 0, false, 0.50, false, false),
        new Stage(12_000, "Haltbarkeit III, mehr Herzen", 4, true, 3, false, 0, false, 0.60, false, false),
        new Stage(17_000, "Reparatur (Mending), mehr Herzen", 4, true, 3, true, 0, false, 0.70, false, false),
        new Stage(24_000, "Dornen III, mehr Herzen", 4, true, 3, true, 3, false, 0.80, false, false),
        new Stage(32_000, "Federfall, Wasseratmung, Tiefenläufer, mehr Herzen", 4, true, 3, true, 3, true, 0.90, false, false),
        new Stage(40_000, "DOPPELTE HERZEN (20, als Käfer 100)", 4, true, 3, true, 3, true, 1.00, false, false),
        new Stage(50_000, "Rüstung geht nie mehr kaputt, die Netherit-Brustplatte fliegt wie eine Elytra", 4, true, 3, true, 3, true, 1.00, true, true),
    };

    public static AttachmentType<Long> KILLS;
    public static AttachmentType<Boolean> MARKED;
    public static AttachmentType<Boolean> TOOL_MARKED;
    static final Identifier HEARTS = Identifier.fromNamespaceAndPath("rucksackplus", "rank_hearts");
    static final String MARK = "rucksack_rank_armor";
    private static boolean inited;

    private Rank() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        KILLS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "rank_kills"),
                b -> b.persistent(Codec.LONG).copyOnDeath());
        MARKED = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "rank_marked"),
                b -> b.persistent(Codec.BOOL).copyOnDeath());
        ToolRank.init();
        TOOL_MARKED = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "rank_tool_marked"),
                b -> b.persistent(Codec.BOOL).copyOnDeath());
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getEntity() instanceof ServerPlayer sp) {
                int w = weight(entity.getType());
                if (w > 0) {
                    addKills(sp, w);
                }
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> joinFix(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 100 == 7) {
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    apply(p);
                }
            }
        });
    }

    /** Beim Betreten: Rüstung und Multitool, die schon da sind, gehören jetzt zum Rang; dann alles auf den Stand der Kills bringen. */
    static void joinFix(ServerPlayer p) {
        if (!Boolean.TRUE.equals(p.getAttached(MARKED)) && Boolean.TRUE.equals(p.getAttached(StarterKit.GIVEN))) {
            markWorn(p);
        }
        if (!Boolean.TRUE.equals(p.getAttached(TOOL_MARKED)) && Boolean.TRUE.equals(p.getAttached(StarterKit.GIVEN))) {
            ToolRank.markInventory(p);
            p.setAttached(TOOL_MARKED, true);
        }
        apply(p);
    }

    /** Was ein Kill zaehlt: normale Monster 1, Bosse viel mehr, alles andere 0. */
    public static int weight(EntityType<?> type) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
        return switch (id) {
            case "ender_dragon" -> 1000;
            case "wither", "warden" -> 500;
            case "elder_guardian" -> 200;
            default -> isMonster(type) ? 1 : 0;
        };
    }

    public static boolean isMonster(EntityType<?> type) {
        return type.getCategory() == net.minecraft.world.entity.MobCategory.MONSTER;
    }

    public static long kills(ServerPlayer p) {
        Long k = p.getAttached(KILLS);
        return k == null ? 0 : k;
    }

    /** Wie viele Stufen schon geschafft sind (0 bis 11). */
    public static int stage(long kills) {
        int s = 0;
        for (Stage st : STAGES) {
            if (kills >= st.kills()) {
                s++;
            }
        }
        return s;
    }

    public static void addKills(ServerPlayer p, long n) {
        if (n <= 0) {
            return;
        }
        long before = kills(p);
        long after = before + n;
        p.setAttached(KILLS, after);
        int sb = stage(before);
        int sa = stage(after);
        if (sa > sb) {
            apply(p);
            p.setHealth(p.getMaxHealth());
            for (int i = sb; i < sa; i++) {
                announce(p, i, after);
            }
        }
    }

    static String fmtNum(long n) {
        return String.format(java.util.Locale.GERMANY, "%,d", n);
    }

    private static void announce(ServerPlayer p, int index, long kills) {
        Stage st = STAGES[index];
        try {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 80, 20));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                    Component.literal(st.reward()).withStyle(ChatFormatting.AQUA)));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                    Component.literal("Rang " + (index + 1) + " von " + STAGES.length + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        } catch (RuntimeException e) {
            // ohne Verbindung (Test) gibt es keinen Bildschirm
        }
        p.sendSystemMessage(Component.literal("Kampfrang " + (index + 1) + " von " + STAGES.length + " erreicht (" + fmtNum(st.kills()) + " Kills): " + st.reward()
                + ". Du wurdest voll geheilt.").withStyle(ChatFormatting.GOLD));
        p.sendSystemMessage(Component.literal("Dein Multitool wächst mit: " + ToolRank.STAGES[index].reward() + ".").withStyle(ChatFormatting.AQUA));
    }

    /** Die Chat-Uebersicht fuer /rang. */
    public static void show(ServerPlayer p) {
        long k = kills(p);
        int s = stage(k);
        p.sendSystemMessage(Component.literal("Kampfrang: " + s + " von " + STAGES.length + " – " + fmtNum(k) + " Kills").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (int i = 0; i < STAGES.length; i++) {
            Stage st = STAGES[i];
            boolean done = k >= st.kills();
            p.sendSystemMessage(Component.literal((done ? "✔ " : "✘ ") + fmtNum(st.kills()) + " Kills: " + st.reward() + " | Multitool: " + ToolRank.STAGES[i].reward())
                    .withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        if (s < STAGES.length) {
            p.sendSystemMessage(Component.literal("Noch " + fmtNum(STAGES[s].kills() - k) + " Kills bis zur nächsten Stufe.").withStyle(ChatFormatting.YELLOW));
        } else {
            p.sendSystemMessage(Component.literal("Du hast den höchsten Rang!").withStyle(ChatFormatting.AQUA));
        }
        p.sendSystemMessage(Component.literal("Tipp: Kills von Spawnern holst du mit Shift + Rechtsklick (leere Hand) auf den Spawner ab.").withStyle(ChatFormatting.GRAY));
    }

    // ---------------------------------------------------------------- Ruestung und Herzen

    private static boolean isStartArmor(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d != null && d.copyTag().getBooleanOr(MARK, false);
    }

    private static void mark(ItemStack s) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putBoolean(MARK, true));
    }

    private static boolean isDiamondOrNetherite(ItemStack s) {
        return s.is(Items.DIAMOND_HELMET) || s.is(Items.DIAMOND_CHESTPLATE) || s.is(Items.DIAMOND_LEGGINGS) || s.is(Items.DIAMOND_BOOTS)
                || s.is(Items.NETHERITE_HELMET) || s.is(Items.NETHERITE_CHESTPLATE) || s.is(Items.NETHERITE_LEGGINGS) || s.is(Items.NETHERITE_BOOTS);
    }

    /** Die getragene Diamant-/Netherit-Ruestung gehoert ab jetzt zum Rang (waechst mit). */
    public static void markWorn(ServerPlayer p) {
        for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
            ItemStack s = p.getItemBySlot(slot);
            if (isDiamondOrNetherite(s)) {
                mark(s);
            }
        }
        p.setAttached(MARKED, true);
    }

    private static Item netheriteOf(Item i) {
        if (i == Items.DIAMOND_HELMET) return Items.NETHERITE_HELMET;
        if (i == Items.DIAMOND_CHESTPLATE) return Items.NETHERITE_CHESTPLATE;
        if (i == Items.DIAMOND_LEGGINGS) return Items.NETHERITE_LEGGINGS;
        if (i == Items.DIAMOND_BOOTS) return Items.NETHERITE_BOOTS;
        return i;
    }

    static int levelOf(ItemStack s, ServerPlayer p, ResourceKey<Enchantment> key) {
        return level(s, p, key);
    }

    private static int level(ItemStack s, ServerPlayer p, ResourceKey<Enchantment> key) {
        var h = p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        return s.getEnchantments().getLevel(h);
    }

    static void ensure(ItemStack s, ServerPlayer p, ResourceKey<Enchantment> key, int lvl) {
        if (lvl > 0 && level(s, p, key) < lvl) {
            s.enchant(p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), lvl);
        }
    }

    /** Bringt ein markiertes Ruestungsteil auf den Stand der Stufe. Gibt das (evtl. neue) Teil zurueck. */
    static ItemStack level(ItemStack s, ServerPlayer p, int stage) {
        if (!isStartArmor(s) || stage <= 0) {
            return s;
        }
        Stage st = STAGES[stage - 1];
        ItemStack out = s;
        if (st.netherite() && netheriteOf(s.getItem()) != s.getItem()) {
            out = new ItemStack(netheriteOf(s.getItem()));
            out.applyComponents(s.getComponentsPatch());
        }
        ensure(out, p, Enchantments.PROTECTION, st.protection());
        ensure(out, p, Enchantments.UNBREAKING, st.unbreaking());
        if (st.mending()) {
            ensure(out, p, Enchantments.MENDING, 1);
        }
        ensure(out, p, Enchantments.THORNS, st.thorns());
        if (st.extras()) {
            if (out.is(Items.NETHERITE_BOOTS) || out.is(Items.DIAMOND_BOOTS)) {
                ensure(out, p, Enchantments.FEATHER_FALLING, 4);
                ensure(out, p, Enchantments.DEPTH_STRIDER, 3);
            } else if (out.is(Items.NETHERITE_HELMET) || out.is(Items.DIAMOND_HELMET)) {
                ensure(out, p, Enchantments.RESPIRATION, 3);
                ensure(out, p, Enchantments.AQUA_AFFINITY, 1);
            } else if (out.is(Items.NETHERITE_LEGGINGS) || out.is(Items.DIAMOND_LEGGINGS)) {
                ensure(out, p, Enchantments.SWIFT_SNEAK, 3);
            }
        }
        if (st.unbreakable()) {
            out.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        }
        if (st.glider() && (out.is(Items.NETHERITE_CHESTPLATE) || out.is(Items.DIAMOND_CHESTPLATE))) {
            out.set(DataComponents.GLIDER, net.minecraft.util.Unit.INSTANCE);
        }
        return out;
    }

    /** Setzt Ruestung und Herzen passend zu den Kills. Billig, darf oft laufen. */
    public static void apply(ServerPlayer p) {
        int stage = stage(kills(p));
        if (stage > 0) {
            for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
                ItemStack s = p.getItemBySlot(slot);
                ItemStack n = level(s, p, stage);
                if (n != s) {
                    p.setItemSlot(slot, n);
                }
            }
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (isStartArmor(s)) {
                    ItemStack n = level(s, p, stage);
                    if (n != s) {
                        p.getInventory().setItem(i, n);
                    }
                }
            }
        }
        ToolRank.apply(p, stage);
        AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            double want = stage > 0 ? STAGES[stage - 1].hearts() : 0.0;
            AttributeModifier cur = hp.getModifier(HEARTS);
            if (want <= 0) {
                if (cur != null) {
                    hp.removeModifier(HEARTS);
                }
            } else if (cur == null || Math.abs(cur.amount() - want) > 1e-9) {
                hp.addOrReplacePermanentModifier(new AttributeModifier(HEARTS, want, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }
}
