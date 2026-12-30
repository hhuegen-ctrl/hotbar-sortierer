package rucksack;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;

/**
 * Spawner wie auf DonutSMP: Sie lassen keine Mobs mehr erscheinen, sondern legen pro Minute einen festen Drop
 * in ihr eigenes Lager (Rechtsklick oeffnet es wie eine grosse Truhe). Gilt fuer alle Spawner.
 */
public final class Spawners {
    public static final int SLOTS = 54;
    public static AttachmentType<List<ItemStack>> STORE;
    public static AttachmentType<Long> LAST;
    /** Abholbereite Kills im Spawner und der Zeitpunkt, bis zu dem sie gezaehlt sind. */
    public static AttachmentType<Long> KILLS;
    public static AttachmentType<Long> KILLS_LAST;
    /** Kills pro Minute, die ein Spawner "schafft" (doppelt so viel wie die Rate der Gegenstaende voraussetzt). */
    static final double KILLS_PER_MINUTE = 12.0;
    static final long KILLS_MAX = 10_000_000L;

    /** Der Diamant-Spawner (Traeger-Mob): liefert Diamantbloecke, zaehlt keine Kills. */
    static final String DIAMOND_MOB = "minecraft:illusioner";

    /** Zeitpunkt (Spielzeit) je Erz-Block, bis zu dem dessen Ertrag schon gezaehlt ist. */
    public static AttachmentType<java.util.Map<String, Long>> MOD_LAST;

    /** Erz-Bloecke im Lager: liefern zusaetzlich langsam ihr Erz (viel weniger als die Mob-Drops). Pro Sorte zaehlen bis zu MODULE_MAX Bloecke. */
    record Module(net.minecraft.world.item.Item block, net.minecraft.world.item.Item result, double perMinute, String name) {
    }

    static final int MODULE_MAX = 8;
    static final List<Module> MODULES = List.of(
            new Module(net.minecraft.world.item.Items.COAL_BLOCK, net.minecraft.world.item.Items.COAL, 6.0, "Kohle"),
            new Module(net.minecraft.world.item.Items.REDSTONE_BLOCK, net.minecraft.world.item.Items.REDSTONE, 6.0, "Redstone"),
            new Module(net.minecraft.world.item.Items.COPPER_BLOCK.asList().get(0), net.minecraft.world.item.Items.COPPER_INGOT, 4.0, "Kupfer"),
            new Module(net.minecraft.world.item.Items.LAPIS_BLOCK, net.minecraft.world.item.Items.LAPIS_LAZULI, 4.0, "Lapislazuli"),
            new Module(net.minecraft.world.item.Items.IRON_BLOCK, net.minecraft.world.item.Items.IRON_INGOT, 3.0, "Eisen"),
            new Module(net.minecraft.world.item.Items.GOLD_BLOCK, net.minecraft.world.item.Items.GOLD_INGOT, 2.0, "Gold"),
            new Module(net.minecraft.world.item.Items.EMERALD_BLOCK, net.minecraft.world.item.Items.EMERALD, 1.0, "Smaragd"),
            new Module(net.minecraft.world.item.Items.DIAMOND_BLOCK, net.minecraft.world.item.Items.DIAMOND, 0.5, "Diamant"));

    /** Ein geladener Spawner mit seinem Lager. */
    static final class Entry {
        final SpawnerBlockEntity be;
        final SimpleContainer box = new SimpleContainer(SLOTS) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (ready) {
                    save(Entry.this);
                }
            }
        };
        boolean ready;
        SpawnerStorage.View view;
        String mob = "";
        long checked = -1000;

        Entry(SpawnerBlockEntity be) {
            this.be = be;
        }
    }

    static final Map<SpawnerBlockEntity, Entry> ENTRIES = new LinkedHashMap<>();

    /** Frisch gesetzter Spawner, dem noch sein Mob aus dem Gegenstand eingetragen werden muss. */
    record Pending(ServerLevel level, List<BlockPos> spots, String mob, long tick) {
    }

    static final List<Pending> PENDING = new ArrayList<>();
    private static Field rangeField;
    private static boolean inited;

    private Spawners() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        STORE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "spawner_store"),
                b -> b.persistent(ItemStack.OPTIONAL_CODEC.listOf()).initializer(ArrayList::new));
        LAST = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "spawner_last"),
                b -> b.persistent(Codec.LONG));
        KILLS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "spawner_kills"),
                b -> b.persistent(Codec.LONG));
        KILLS_LAST = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "spawner_kills_last"),
                b -> b.persistent(Codec.LONG));
        MOD_LAST = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "spawner_mod_last"),
                b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)));
        try {
            rangeField = BaseSpawner.class.getDeclaredField("requiredPlayerRange");
            rangeField.setAccessible(true);
        } catch (Exception e) {
            System.out.println("[Rucksack Plus] Spawner-Feld nicht gefunden: " + e);
        }

        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, level) -> {
            if (be instanceof SpawnerBlockEntity sb) {
                register(sb);
            }
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((be, level) -> {
            if (be instanceof SpawnerBlockEntity sb) {
                ENTRIES.remove(sb);
            }
        });
        SpawnerStorage.init();
        ServerTickEvents.END_LEVEL_TICK.register(Spawners::tick);

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            // Spawner-Gegenstand wird gesetzt: Mob merken (Minecraft uebernimmt die Daten sonst nur bei Operatoren)
            if (world instanceof ServerLevel sl && !player.isSpectator()) {
                ItemStack held = player.getItemInHand(hand);
                if (held.is(Items.SPAWNER)) {
                    String mob = itemMob(held);
                    if (!mob.isEmpty()) {
                        List<BlockPos> spots = new ArrayList<>();
                        for (BlockPos c : List.of(hit.getBlockPos(), hit.getBlockPos().relative(hit.getDirection()))) {
                            if (!sl.getBlockState(c).is(Blocks.SPAWNER)) {
                                spots.add(c);
                            }
                        }
                        PENDING.add(new Pending(sl, spots, mob, sl.getGameTime()));
                    }
                }
            }
            if (hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown() && !player.isSpectator() && player.getMainHandItem().isEmpty()
                    && world.getBlockState(hit.getBlockPos()).is(Blocks.SPAWNER)) {
                // Shift + Rechtsklick mit leerer Hand: die angesammelten Kills abholen
                if (!world.isClientSide() && player instanceof ServerPlayer sp && world.getBlockEntity(hit.getBlockPos()) instanceof SpawnerBlockEntity sb) {
                    claimKills(sp, sb);
                }
                return InteractionResult.SUCCESS;
            }
            if (hand != InteractionHand.MAIN_HAND || player.isShiftKeyDown() || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            if (player.getMainHandItem().is(Items.SPAWNER)) {
                // Mit einem Spawner in der Hand wird gesetzt (auch direkt neben einen anderen Spawner), nicht das Menue geoeffnet
                return InteractionResult.PASS;
            }
            BlockPos pos = hit.getBlockPos();
            if (!world.getBlockState(pos).is(Blocks.SPAWNER)) {
                return InteractionResult.PASS;
            }
            if (!world.isClientSide() && player instanceof ServerPlayer sp
                    && world.getBlockEntity(pos) instanceof SpawnerBlockEntity sb) {
                open(sp, sb);
            }
            return InteractionResult.SUCCESS;
        });

        // Abbauen: Spawner bleibt als Gegenstand erhalten, samt Inhalt
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world.isClientSide() || !(be instanceof SpawnerBlockEntity sb)) {
                return;
            }
            Entry e = ENTRIES.remove(sb);
            if (player.isCreative()) {
                return;
            }
            if (player instanceof ServerPlayer breaker) {
                if (e != null) {
                    accrueKills(e, world.getGameTime());
                }
                claimKills(breaker, sb);   // ungeholte Kills gehen nicht verloren
            }
            String mob = e != null && !e.mob.isEmpty() ? e.mob : mobId(sb);
            if (mob == null || mob.isEmpty()) {
                mob = "minecraft:pig";   // leerer Spawner (zum Beispiel von frueher): wenigstens ein Spawner kommt zurueck
            }
            Block.popResource(world, pos, spawnerItem(mob));
            List<ItemStack> inv = sb.getAttached(STORE);
            if (inv != null) {
                for (ItemStack s : inv) {
                    if (!s.isEmpty()) {
                        Block.popResource(world, pos, s.copy());
                    }
                }
            }
        });
    }

    /** Spawner-Gegenstand fuer einen Mob (zum Beispiel "minecraft:creeper"). */
    public static ItemStack spawnerItem(String mobId) {
        ItemStack s = new ItemStack(Items.SPAWNER);
        CompoundTag entity = new CompoundTag();
        entity.putString("id", mobId);
        CompoundTag data = new CompoundTag();
        data.put("entity", entity);
        CompoundTag tag = new CompoundTag();
        tag.put("SpawnData", data);
        s.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(BlockEntityTypes.MOB_SPAWNER, tag));
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(mobId));
        s.set(DataComponents.ITEM_NAME, Component.empty().append(type.getDescription()).append(Component.literal("-Spawner")));
        return s;
    }

    /** Mob-Kennung des Spawners, gelesen aus seinen gespeicherten Daten. */
    static String mobId(SpawnerBlockEntity be) {
        if (be.getLevel() == null) {
            return "";
        }
        try {
            CompoundTag t = be.saveWithoutMetadata(be.getLevel().registryAccess());
            CompoundTag sd = t.getCompound("SpawnData").orElse(null);
            if (sd == null) {
                return "";
            }
            CompoundTag ent = sd.getCompound("entity").orElse(null);
            if (ent == null) {
                return "";
            }
            return ent.getString("id").orElse("");
        } catch (Throwable ex) {
            return "";
        }
    }

    /** Macht den Spawner fuer Mobs "taub": Mindestabstand 0 heisst, er ist nie aktiv. */
    static void silence(SpawnerBlockEntity be) {
        try {
            if (rangeField != null && rangeField.getInt(be.getSpawner()) != 0) {
                rangeField.setInt(be.getSpawner(), 0);
            }
        } catch (Exception ignored) {
            // egal
        }
    }

    static Entry register(SpawnerBlockEntity be) {
        Entry e = ENTRIES.get(be);
        if (e != null) {
            return e;
        }
        e = new Entry(be);
        List<ItemStack> inv = be.getAttached(STORE);
        if (inv != null) {
            for (int i = 0; i < inv.size() && i < SLOTS; i++) {
                e.box.setItem(i, inv.get(i).copy());
            }
        }
        e.ready = true;
        ENTRIES.put(be, e);
        silence(be);
        return e;
    }

    static void save(Entry e) {
        List<ItemStack> out = new ArrayList<>(SLOTS);
        for (int i = 0; i < SLOTS; i++) {
            out.add(e.box.getItem(i).copy());
        }
        e.be.setAttached(STORE, out);
        e.be.setChanged();
    }

    /** Mob-Kennung eines Spawner-Gegenstands (aus seinen Daten). */
    public static String itemMob(ItemStack s) {
        TypedEntityData<?> d = s.get(DataComponents.BLOCK_ENTITY_DATA);
        if (d == null) {
            return "";
        }
        CompoundTag sd = d.copyTagWithoutId().getCompoundOrEmpty("SpawnData");
        return sd.getCompoundOrEmpty("entity").getStringOr("id", "");
    }

    static void settle(ServerLevel world, long now) {
        Iterator<Pending> pi = PENDING.iterator();
        while (pi.hasNext()) {
            Pending p = pi.next();
            if (p.level() != world) {
                continue;
            }
            boolean done = false;
            for (BlockPos c : p.spots()) {
                if (world.getBlockState(c).is(Blocks.SPAWNER) && world.getBlockEntity(c) instanceof SpawnerBlockEntity sb) {
                    if (!p.mob().equals(mobId(sb))) {
                        sb.setEntityId(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(p.mob())), world.getRandom());
                        sb.setChanged();
                        Entry e = ENTRIES.get(sb);
                        if (e != null) {
                            e.checked = -1000;
                        }
                    }
                    done = true;
                    break;
                }
            }
            if (done || now - p.tick() > 5) {
                pi.remove();
            }
        }
    }

    static void tick(ServerLevel world) {
        long now = world.getGameTime();
        if (!PENDING.isEmpty()) {
            settle(world, now);
        }
        if (now % 20 != 0) {
            return;
        }
        Iterator<Entry> it = ENTRIES.values().iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            if (e.be.isRemoved()) {
                it.remove();
                continue;
            }
            if (e.be.getLevel() != world) {
                continue;
            }
            silence(e.be);
            if (now - e.checked >= 100) {
                e.mob = mobId(e.be);
                e.checked = now;
            }
            produce(e, now);
        }
    }

    /** Zaehlt die Kills fuer die vergangene Zeit dazu (unabhaengig davon, ob das Lager voll ist). */
    static long accrueKills(Entry e, long now) {
        if (e.mob == null || e.mob.isEmpty()) {
            return 0;
        }
        Long last = e.be.getAttached(KILLS_LAST);
        if (last == null || last > now) {
            e.be.setAttached(KILLS_LAST, now);
            return 0;
        }
        long k = (long) Math.floor((now - last) * KILLS_PER_MINUTE / 1200.0);
        if (k <= 0) {
            return 0;
        }
        Long old = e.be.getAttached(KILLS);
        long total = Math.min(KILLS_MAX, (old == null ? 0 : old) + k);
        e.be.setAttached(KILLS, total);
        e.be.setAttached(KILLS_LAST, Math.min(now, last + (long) Math.ceil(k * 1200.0 / KILLS_PER_MINUTE)));
        e.be.setChanged();
        return k;
    }

    /** Holt die angesammelten Kills dieses Spawners ab. Nur Monster zaehlen fuer den Kampfrang. */
    public static long claimKills(ServerPlayer sp, SpawnerBlockEntity sb) {
        Entry e = register(sb);
        e.mob = mobId(sb);
        accrueKills(e, sb.getLevel().getGameTime());
        Long stored = sb.getAttached(KILLS);
        long n = stored == null ? 0 : stored;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(e.mob.isEmpty() ? "minecraft:pig" : e.mob));
        Component name = type.getDescription();
        if (n <= 0) {
            sp.sendSystemMessage(Component.literal("Hier sind noch keine Kills zum Abholen.").withStyle(net.minecraft.ChatFormatting.YELLOW));
            return 0;
        }
        if (!Rank.isMonster(type) || DIAMOND_MOB.equals(e.mob)) {
            sp.sendSystemMessage(Component.empty().append(name).append(Component.literal(" ist kein Monster, hier gibt es keine Kills für den Kampfrang."))
                    .withStyle(net.minecraft.ChatFormatting.YELLOW));
            return 0;
        }
        sb.setAttached(KILLS, 0L);
        sb.setChanged();
        Rank.addKills(sp, n);
        sp.sendSystemMessage(Component.literal("Du hast " + Rank.fmtNum(n) + " ").append(name).append(Component.literal("-Kills abgeholt. Dein Rang: "
                + Rank.fmtNum(Rank.kills(sp)) + " Kills (/rang).")).withStyle(net.minecraft.ChatFormatting.GREEN));
        return n;
    }

    /** Legt fuer die vergangene Zeit die faelligen Gegenstaende ins Lager. */
    static int produce(Entry e, long now) {
        accrueKills(e, now);
        produceModules(e, now);
        SpawnerMobs.Prod p = SpawnerMobs.TABLE.get(e.mob);
        if (p == null) {
            return 0;
        }
        Long last = e.be.getAttached(LAST);
        if (last == null || last > now) {
            e.be.setAttached(LAST, now);
            return 0;
        }
        long dt = now - last;
        long n = (long) Math.floor(dt * p.perMinute() / 1200.0);
        if (n <= 0) {
            return 0;
        }
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(p.item()));
        int want = (int) Math.min(n, 100000);
        int max = Math.max(1, new ItemStack(item).getMaxStackSize());
        int left = want;
        while (left > 0) {
            ItemStack rest = e.box.addItem(new ItemStack(item, Math.min(left, max)));
            if (!rest.isEmpty()) {
                left -= Math.min(left, max) - rest.getCount();
                break;
            }
            left -= Math.min(left, max);
        }
        int added = want - left;
        long used = left == 0 ? (long) Math.ceil(want * 1200.0 / p.perMinute()) : dt;
        e.be.setAttached(LAST, Math.min(now, last + used));
        e.be.setChanged();
        return added;
    }

    /** Wie viele Bloecke dieser Sorte im Lager liegen (hoechstens MODULE_MAX zaehlen). */
    static int moduleCount(Entry e, Module m) {
        int n = 0;
        for (int i = 0; i < e.box.getContainerSize(); i++) {
            ItemStack st = e.box.getItem(i);
            if (st.is(m.block())) {
                n += st.getCount();
            }
        }
        return Math.min(n, MODULE_MAX);
    }

    /** Erz-Bloecke im Lager lassen langsam ihr Erz entstehen. Fehlt der Block, steht die Uhr (nachtraeglich gibt es nichts). */
    static int produceModules(Entry e, long now) {
        java.util.Map<String, Long> last = new java.util.HashMap<>();
        java.util.Map<String, Long> old = e.be.getAttached(MOD_LAST);
        if (old != null) {
            last.putAll(old);
        }
        java.util.Map<String, Long> before = new java.util.HashMap<>(last);
        int total = 0;
        for (Module m : MODULES) {
            String id = BuiltInRegistries.ITEM.getKey(m.block()).toString();
            int c = moduleCount(e, m);
            if (c == 0) {
                last.remove(id);
                continue;
            }
            Long l = last.get(id);
            if (l == null || l > now) {
                last.put(id, now);
                continue;
            }
            double rate = m.perMinute() * c;
            long dt = now - l;
            long n = (long) Math.floor(dt * rate / 1200.0);
            if (n <= 0) {
                continue;
            }
            int want = (int) Math.min(n, 100000);
            int max = Math.max(1, new ItemStack(m.result()).getMaxStackSize());
            int left = want;
            while (left > 0) {
                ItemStack rest = e.box.addItem(new ItemStack(m.result(), Math.min(left, max)));
                if (!rest.isEmpty()) {
                    left -= Math.min(left, max) - rest.getCount();
                    break;
                }
                left -= Math.min(left, max);
            }
            int added = want - left;
            total += added;
            long used = left == 0 ? (long) Math.ceil(want * 1200.0 / rate) : dt;
            last.put(id, Math.min(now, l + used));
        }
        if (!last.equals(before)) {
            e.be.setAttached(MOD_LAST, last);
            e.be.setChanged();
        }
        return total;
    }

    /** Kurzer Text: was die Bloecke im Lager gerade zusaetzlich liefern (leer, wenn keine drin liegen). */
    static String moduleText(Entry e) {
        StringBuilder sb = new StringBuilder();
        for (Module m : MODULES) {
            int c = moduleCount(e, m);
            if (c > 0) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(m.name()).append(" ").append(fmt(m.perMinute() * c)).append("/Min");
            }
        }
        return sb.toString();
    }

    static String fmt(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.format(java.util.Locale.GERMANY, "%.1f", d);
    }

    static void open(ServerPlayer sp, SpawnerBlockEntity sb) {
        Entry e = register(sb);
        e.mob = mobId(sb);
        e.checked = sb.getLevel().getGameTime();
        SpawnerMobs.Prod p = SpawnerMobs.TABLE.get(e.mob);
        Component title;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(e.mob.isEmpty() ? "minecraft:pig" : e.mob));
        if (p != null) {
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(p.item()));
            title = Component.empty().append(DIAMOND_MOB.equals(e.mob) ? Component.literal("Diamant") : type.getDescription()).append(Component.literal("-Spawner: " + fmt(p.perMinute()) + " "))
                    .append(new ItemStack(item).getHoverName()).append(Component.literal(" pro Minute"));
        } else {
            title = Component.empty().append(type.getDescription()).append(Component.literal("-Spawner (produziert nichts)"));
        }
        Component hint = killHint(e, sb);
        String mods = moduleText(e);
        if (!mods.isEmpty()) {
            Component extra = Component.literal("Erz-Blöcke liefern: " + mods).withStyle(net.minecraft.ChatFormatting.AQUA);
            hint = hint == null ? extra : Component.empty().append(hint).append(Component.literal("  |  ")).append(extra);
        } else if (hint == null) {
            hint = Component.literal("Tipp: Eisen-, Gold-, Kupfer-, Kohle-, Redstone-, Lapis-, Smaragd- oder Diamantblöcke ins Lager legen, dann liefert der Spawner zusätzlich langsam Erze (bis zu 8 pro Sorte).")
                    .withStyle(net.minecraft.ChatFormatting.GRAY);
        }
        sp.sendOverlayMessage(hint);
        sp.openMenu(new SimpleMenuProvider((id, inv, pl) -> ChestMenu.sixRows(id, inv, e.box), title));
    }

    /** Hinweis fuer die Anzeige ueber der Leiste: wie viele Kills bereitliegen und wie man sie abholt (nur bei Monster-Spawnern). */
    static Component killHint(Entry e, SpawnerBlockEntity sb) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(e.mob.isEmpty() ? "minecraft:pig" : e.mob));
        if (!Rank.isMonster(type) || DIAMOND_MOB.equals(e.mob)) {
            return null;
        }
        accrueKills(e, sb.getLevel().getGameTime());
        Long k = sb.getAttached(KILLS);
        long n = k == null ? 0 : k;
        return Component.literal(Rank.fmtNum(n) + " Kills zum Abholen: Shift + Rechtsklick mit leerer Hand auf den Spawner")
                .withStyle(n > 0 ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GRAY);
    }
}
