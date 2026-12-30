package rucksack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;

/** Hardcore-Start: Anfangsschutz, Tage-Zaehler und vorbereitetes Dorf (Haendler, Eisengolem, Bett). */
public final class HardcoreStart {
    /** Dauer des Anfangsschutzes: 10 Minuten. */
    public static final long PROTECT_TICKS = 12000;
    public static final int PROTECT_RADIUS = 96;
    /** [bis Spielzeit, x, z] auf der Oberwelt. */
    public static AttachmentType<List<Long>> PROTECT;
    public static AttachmentType<Integer> LAST_DAY;
    private static boolean inited;

    private HardcoreStart() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        PROTECT = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "start_protection"),
                b -> b.persistent(Codec.LONG.listOf()));
        LAST_DAY = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "last_day"),
                b -> b.persistent(Codec.INT).initializer(() -> 0));
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Enemy && active(world) && near(world, entity.getX(), entity.getZ())) {
                entity.discard();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) {
                return;
            }
            ServerLevel ow = server.overworld();
            if (active(ow)) {
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    if (p.level() == ow && near(ow, p.getX(), p.getZ())) {
                        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, false));
                        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 0, true, false));
                    }
                }
            } else {
                List<Long> pr = ow.getAttached(PROTECT);
                if (pr != null && pr.size() == 3 && pr.get(0) > 0) {
                    ow.setAttached(PROTECT, List.of(0L, pr.get(1), pr.get(2)));
                    for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                        p.sendSystemMessage(Component.literal("Der Anfangsschutz ist vorbei. Ab jetzt zählt jeder Fehler.").withStyle(ChatFormatting.YELLOW));
                    }
                }
            }
            if (server.isHardcore()) {
                int day = day(server);
                Integer last = ow.getAttached(LAST_DAY);
                if (last == null || day > last) {
                    ow.setAttached(LAST_DAY, day);
                    for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Tag " + day).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
                        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(day == 1 ? "Viel Erfolg in Hardcore!" : "Du lebst noch.").withStyle(ChatFormatting.GRAY)));
                    }
                }
            }
        });
    }

    /** Nummer des aktuellen Tages (1, 2, ...): alle 20 Minuten Spielzeit ein neuer Tag. */
    public static int day(MinecraftServer server) {
        return (int) (server.overworld().getGameTime() / 24000L) + 1;
    }

    public static boolean active(ServerLevel w) {
        ServerLevel ow = w.getServer().overworld();
        List<Long> pr = ow.getAttached(PROTECT);
        return pr != null && pr.size() == 3 && ow.getGameTime() < pr.get(0);
    }

    private static boolean near(ServerLevel w, double x, double z) {
        List<Long> pr = w.getServer().overworld().getAttached(PROTECT);
        if (pr == null || pr.size() != 3 || w.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return false;
        }
        double dx = x - pr.get(1);
        double dz = z - pr.get(2);
        return dx * dx + dz * dz <= (double) PROTECT_RADIUS * PROTECT_RADIUS;
    }

    /** Startet den Anfangsschutz rund um das Dorf. */
    public static void protect(ServerLevel ow, int cx, int cz) {
        ow.setAttached(PROTECT, List.of(ow.getGameTime() + PROTECT_TICKS, (long) cx, (long) cz));
    }

    // ------------------------------------------------------------------ vorbereitetes Dorf

    /** Stellt Bibliothekar, Schmied, Eisengolem und ein Bett neben den Startpunkt. Gibt die Anzahl der Dinge zurueck. */
    public static int populate(ServerLevel w, int cx, int cz, BlockPos shaft) {
        List<BlockPos> used = new ArrayList<>();
        used.add(shaft);
        int made = 0;
        BlockPos a = spot(w, cx, cz, used, 5);
        if (a != null) {
            made += villager(w, a, VillagerProfession.LIBRARIAN, "Bibliothekar", librarian(w)) ? 1 : 0;
        }
        BlockPos b = spot(w, cx, cz, used, 5);
        if (b != null) {
            made += villager(w, b, VillagerProfession.ARMORER, "Schmied", smith()) ? 1 : 0;
        }
        BlockPos g = spot(w, cx, cz, used, 7);
        if (g != null) {
            IronGolem golem = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND);
            if (golem != null) {
                golem.snapTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 0f, 0f);
                golem.setPlayerCreated(true);
                golem.setPersistenceRequired();
                w.addFreshEntity(golem);
                made++;
            }
        }
        made += bed(w, cx, cz, used) ? 1 : 0;
        return made;
    }

    private static boolean ground(ServerLevel w, BlockPos feet) {
        net.minecraft.world.level.block.state.BlockState g = w.getBlockState(feet.below());
        return Rtp.safe(w, feet) && (g.is(Blocks.GRASS_BLOCK) || g.is(Blocks.DIRT) || g.is(Blocks.DIRT_PATH) || g.is(Blocks.SAND)
                || g.is(Blocks.COARSE_DIRT) || g.is(Blocks.PODZOL) || g.is(Blocks.SNOW_BLOCK) || g.is(Blocks.RED_SAND));
    }

    /** Freier Bodenplatz ab etwa min. Abstand r zum Startpunkt, nicht naeher als 2 Bloecke an schon benutzten Plaetzen. */
    private static BlockPos spot(ServerLevel w, int cx, int cz, List<BlockPos> used, int minR) {
        for (int r = minR; r <= minR + 12; r++) {
            for (int k = 0; k < 16; k++) {
                double ang = (k * 22.5 + r * 37) * Math.PI / 180.0;
                int x = cx + (int) Math.round(Math.cos(ang) * r);
                int z = cz + (int) Math.round(Math.sin(ang) * r);
                w.getChunk(x >> 4, z >> 4);
                BlockPos p = new BlockPos(x, w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (!ground(w, p)) {
                    continue;
                }
                boolean free = true;
                for (BlockPos u : used) {
                    if (Math.abs(u.getX() - x) < 3 && Math.abs(u.getZ() - z) < 3) {
                        free = false;
                    }
                }
                if (free) {
                    used.add(p);
                    return p;
                }
            }
        }
        return null;
    }

    private static boolean bed(ServerLevel w, int cx, int cz, List<BlockPos> used) {
        for (int r = 3; r <= 14; r++) {
            for (int k = 0; k < 16; k++) {
                double ang = (k * 22.5 + 11) * Math.PI / 180.0;
                int x = cx + (int) Math.round(Math.cos(ang) * r);
                int z = cz + (int) Math.round(Math.sin(ang) * r);
                w.getChunk(x >> 4, z >> 4);
                BlockPos foot = new BlockPos(x, w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos head = foot.relative(d);
                    if (head.getY() != w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, head.getX(), head.getZ()) || !ground(w, foot) || !ground(w, head)) {
                        continue;
                    }
                    boolean free = true;
                    for (BlockPos u : used) {
                        if (Math.abs(u.getX() - x) < 3 && Math.abs(u.getZ() - z) < 3) {
                            free = false;
                        }
                    }
                    if (!free) {
                        continue;
                    }
                    var base = Blocks.BED.red().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d);
                    w.setBlock(foot, base.setValue(BedBlock.PART, BedPart.FOOT), 3);
                    w.setBlock(head, base.setValue(BedBlock.PART, BedPart.HEAD), 3);
                    used.add(foot);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean villager(ServerLevel w, BlockPos at, ResourceKey<VillagerProfession> prof, String name, MerchantOffers offers) {
        Villager v = EntityTypes.VILLAGER.create(w, EntitySpawnReason.COMMAND);
        if (v == null) {
            return false;
        }
        Holder<VillagerProfession> h = w.registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION).getOrThrow(prof);
        v.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0f, 0f);
        v.setVillagerData(new VillagerData(v.getVillagerData().type(), h, 5));
        v.setVillagerXp(10);
        v.setOffers(offers);
        v.setVillagerDataFinalized(true);
        v.setCustomName(Component.literal(name));
        v.setPersistenceRequired();
        w.addFreshEntity(v);
        return true;
    }

    private static ItemStack book(ServerLevel w, ResourceKey<Enchantment> key, int level) {
        ItemStack s = new ItemStack(Items.ENCHANTED_BOOK);
        Holder<Enchantment> e = w.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        s.enchant(e, level);
        return s;
    }

    private static MerchantOffer offer(ItemCost a, ItemStack result) {
        return new MerchantOffer(a, result, 99, 0, 0.0f);
    }

    private static MerchantOffer offer(ItemCost a, ItemCost b, ItemStack result) {
        return new MerchantOffer(a, Optional.of(b), result, 99, 0, 0.0f);
    }

    static MerchantOffers librarian(ServerLevel w) {
        MerchantOffers o = new MerchantOffers();
        o.add(offer(new ItemCost(Items.PAPER, 24), new ItemStack(Items.EMERALD)));
        o.add(offer(new ItemCost(Items.EMERALD, 8), new ItemCost(Items.BOOK, 1), book(w, Enchantments.MENDING, 1)));
        o.add(offer(new ItemCost(Items.EMERALD, 5), new ItemCost(Items.BOOK, 1), book(w, Enchantments.UNBREAKING, 3)));
        o.add(offer(new ItemCost(Items.EMERALD, 8), new ItemCost(Items.BOOK, 1), book(w, Enchantments.SHARPNESS, 5)));
        o.add(offer(new ItemCost(Items.EMERALD, 8), new ItemCost(Items.BOOK, 1), book(w, Enchantments.PROTECTION, 4)));
        o.add(offer(new ItemCost(Items.EMERALD, 8), new ItemCost(Items.BOOK, 1), book(w, Enchantments.EFFICIENCY, 5)));
        o.add(offer(new ItemCost(Items.EMERALD, 8), new ItemCost(Items.BOOK, 1), book(w, Enchantments.FORTUNE, 3)));
        o.add(offer(new ItemCost(Items.EMERALD, 8), new ItemCost(Items.BOOK, 1), book(w, Enchantments.LOOTING, 3)));
        o.add(offer(new ItemCost(Items.EMERALD, 5), new ItemCost(Items.BOOK, 1), book(w, Enchantments.FEATHER_FALLING, 4)));
        return o;
    }

    static MerchantOffers smith() {
        MerchantOffers o = new MerchantOffers();
        o.add(offer(new ItemCost(Items.IRON_INGOT, 5), new ItemStack(Items.EMERALD)));
        o.add(offer(new ItemCost(Items.EMERALD, 5), new ItemStack(Items.DIAMOND_HELMET)));
        o.add(offer(new ItemCost(Items.EMERALD, 8), new ItemStack(Items.DIAMOND_CHESTPLATE)));
        o.add(offer(new ItemCost(Items.EMERALD, 7), new ItemStack(Items.DIAMOND_LEGGINGS)));
        o.add(offer(new ItemCost(Items.EMERALD, 4), new ItemStack(Items.DIAMOND_BOOTS)));
        o.add(offer(new ItemCost(Items.EMERALD, 6), new ItemStack(Items.DIAMOND_SWORD)));
        o.add(offer(new ItemCost(Items.EMERALD, 6), new ItemStack(Items.DIAMOND_PICKAXE)));
        o.add(offer(new ItemCost(Items.EMERALD, 3), new ItemStack(Items.SHIELD)));
        o.add(offer(new ItemCost(Items.EMERALD, 2), new ItemStack(Items.GOLDEN_CARROT, 8)));
        return o;
    }
}
