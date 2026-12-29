package rucksack;

import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Die Verwandlung: 0 = normaler Spieler, 1 = grosser Kaefer (5x5 Hitbox, 3 hoch, 50 Herzen), 2 = Kaefer mit Fluegeln (Flug).
 * Aus dem grossen Zustand kommt man in die Basis (100x100x100 in einer eigenen Dimension). Dort ist man wieder normal gross,
 * der grosse Koerper bleibt draussen stehen. Zurueck geht es nur ueber das Fuehrerhaus (Cockpit) in der Basis.
 */
public final class Aircraft {
    public static final Identifier GIANT_FLAG = Identifier.of("rucksackplus", "giant_flag");
    public static final Identifier WINGS_FLAG = Identifier.of("rucksackplus", "wings_flag");
    public static final Identifier GIANT_HEALTH = Identifier.of("rucksackplus", "giant_health");
    public static final RegistryKey<World> POCKET = RegistryKey.of(RegistryKeys.WORLD, Identifier.of("rucksackplus", "pocket"));
    /**
     * Baubereich der Basis: 100 x 100 x 100 (x 0..99, z 0..99, y 140..239), ganz oben in der Dimension.
     * Drumherum steht ein Bedrock-Kasten (Boden y=139, Decke y=240, Waende bei -1 und 100). Sonst ist die Dimension leer (Void-Biom).
     */
    public static final int B_MIN = 0;
    public static final int B_MAX = 99;
    public static final int Y_MIN = 140;
    public static final int Y_MAX = 239;
    public static final BlockPos COCKPIT_POS = new BlockPos(50, 141, 48);
    public static final Vec3d ENTRY = new Vec3d(50.5, 140.0, 53.5);

    public static AttachmentType<Integer> FORM;
    public static AttachmentType<Boolean> IN_BASE;
    public static AttachmentType<String> BODY;
    public static AttachmentType<String> BODY_POS;
    private static boolean inited;

    private Aircraft() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        FORM = AttachmentRegistry.create(Identifier.of("rucksackplus", "form"), b -> b.persistent(Codec.INT).initializer(() -> 0));
        IN_BASE = AttachmentRegistry.create(Identifier.of("rucksackplus", "in_base"), b -> b.persistent(Codec.BOOL).initializer(() -> false));
        BODY = AttachmentRegistry.create(Identifier.of("rucksackplus", "body"), b -> b.persistent(Codec.STRING).initializer(() -> ""));
        BODY_POS = AttachmentRegistry.create(Identifier.of("rucksackplus", "body_pos"), b -> b.persistent(Codec.STRING).initializer(() -> ""));
        PayloadTypeRegistry.playC2S().register(FormActionPayload.ID, FormActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FormActionPayload.ID, (payload, ctx) -> action(ctx.player(), payload.action()));
        ServerTickEvents.END_SERVER_TICK.register(Aircraft::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Aircraft::keepLoaded);
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
            if (!alive) {
                discardBody(old.getEntityWorld().getServer(), bodyUuid(old));
                reset(now);
            }
        });
        // In der Basis darf nur im 100x100x100-Bereich gebaut werden
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> !(world.getRegistryKey().equals(POCKET) && !inside(pos)));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.getRegistryKey().equals(POCKET) && !inside(hit.getBlockPos().offset(hit.getSide())) && !player.getStackInHand(hand).isEmpty()
                    && player.getStackInHand(hand).getItem() instanceof net.minecraft.item.BlockItem) {
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
    }

    public static boolean inside(BlockPos p) {
        return p.getX() >= B_MIN && p.getX() <= B_MAX && p.getZ() >= B_MIN && p.getZ() <= B_MAX && p.getY() >= Y_MIN && p.getY() <= Y_MAX;
    }

    public static int form(PlayerEntity p) {
        Integer f = p.getAttached(FORM);
        return f == null ? 0 : f;
    }

    public static boolean inBase(PlayerEntity p) {
        return Boolean.TRUE.equals(p.getAttached(IN_BASE));
    }

    public static UUID bodyUuid(PlayerEntity p) {
        String s = p.getAttached(BODY);
        if (s == null || s.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void msg(ServerPlayerEntity p, String text, Formatting f) {
        p.sendMessage(Text.literal(text).formatted(f), true);
    }

    public static void action(ServerPlayerEntity p, int a) {
        if (!Upgrade.unlocked(p)) {
            msg(p, "Dafür brauchst du erst das Labor-Upgrade.", Formatting.RED);
            return;
        }
        switch (a) {
            case 0 -> {
                if (inBase(p)) {
                    msg(p, "Du bist in der Basis. Geh zum Führerhaus, um zurückzukehren.", Formatting.YELLOW);
                } else if (form(p) == 0) {
                    toGiant(p);
                } else {
                    toNormal(p);
                }
            }
            case 1 -> {
                if (inBase(p) || form(p) == 0) {
                    msg(p, "Flügel gehen nur im großen Zustand.", Formatting.YELLOW);
                } else {
                    setWings(p, form(p) != 2);
                }
            }
            case 2 -> enterBase(p);
            default -> {
            }
        }
    }

    /** Knopf im Upgrade-Menue: wieder ganz normaler Spieler (aus jedem grossen Zustand ausser in der Basis). */
    public static void backToNormal(ServerPlayerEntity p) {
        if (inBase(p)) {
            msg(p, "Du bist in der Basis. Geh zum Führerhaus, um zurückzukehren.", Formatting.YELLOW);
        } else if (form(p) == 0) {
            msg(p, "Du bist schon ein normaler Spieler.", Formatting.YELLOW);
        } else {
            toNormal(p);
        }
    }

    // ---------------------------------------------------------------- Groesse und Herzen

    /** Passt der grosse Koerper (5x5, 3 hoch) an die Stelle des Spielers? */
    public static boolean hasRoom(ServerPlayerEntity p) {
        Box box = new Box(p.getX() - 2.5, p.getY(), p.getZ() - 2.5, p.getX() + 2.5, p.getY() + 3.0, p.getZ() + 2.5);
        return !p.getEntityWorld().getBlockCollisions(p, box).iterator().hasNext();
    }

    private static void addFlags(ServerPlayerEntity p) {
        EntityAttributeInstance scale = p.getAttributeInstance(EntityAttributes.SCALE);
        if (scale != null) {
            // Betrag 0: aendert nichts an der Groesse, ist nur das (zum Client synchronisierte) Zeichen fuer die grosse Hitbox
            scale.overwritePersistentModifier(new EntityAttributeModifier(GIANT_FLAG, 0.0, EntityAttributeModifier.Operation.ADD_VALUE));
        }
        EntityAttributeInstance hp = p.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (hp != null) {
            hp.overwritePersistentModifier(new EntityAttributeModifier(GIANT_HEALTH, 80.0, EntityAttributeModifier.Operation.ADD_VALUE));
        }
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, StatusEffectInstance.INFINITE, 0, false, false, false));
        p.calculateDimensions();
    }

    private static void removeBodyFlag(ServerPlayerEntity p) {
        EntityAttributeInstance scale = p.getAttributeInstance(EntityAttributes.SCALE);
        if (scale != null) {
            scale.removeModifier(GIANT_FLAG);
        }
        p.removeStatusEffect(StatusEffects.INVISIBILITY);
        p.calculateDimensions();
    }

    private static void removeHealth(ServerPlayerEntity p) {
        EntityAttributeInstance hp = p.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (hp != null) {
            hp.removeModifier(GIANT_HEALTH);
        }
    }

    public static void toGiant(ServerPlayerEntity p) {
        if (!hasRoom(p)) {
            msg(p, "Hier ist nicht genug Platz (5 Blöcke breit, 3 hoch).", Formatting.RED);
            return;
        }
        float hearts = p.getHealth() / 2.0f;
        float before = p.getHealth();
        addFlags(p);
        // 50 Herzen sofort voll; wer weniger als 5 Herzen hat, bekommt seine Herzen mal 5
        p.setHealth(hearts < 5.0f ? Math.min(before * 5.0f, p.getMaxHealth()) : p.getMaxHealth());
        p.setAttached(FORM, 1);
        p.setAttached(IN_BASE, false);
        FluggeraetEntity body = spawnBody(p);
        if (body != null) {
            p.setAttached(BODY, body.getUuid().toString());
        }
        p.getEntityWorld().playSound(null, p.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_IRON_GOLEM_REPAIR, net.minecraft.sound.SoundCategory.PLAYERS, 1.0f, 0.5f);
        msg(p, "Du bist jetzt groß.", Formatting.GOLD);
    }

    public static void toNormal(ServerPlayerEntity p) {
        float newHealth = Math.max(1.0f, Math.min(20.0f, p.getHealth() / 5.0f));
        setWingsInternal(p, false);
        removeBodyFlag(p);
        removeHealth(p);
        p.setHealth(newHealth);
        p.setAttached(FORM, 0);
        discardBody(p.getEntityWorld().getServer(), bodyUuid(p));
        p.setAttached(BODY, "");
        msg(p, "Du bist wieder normal.", Formatting.GOLD);
    }

    /** Fluegel auspacken (Flug) oder einpacken. */
    public static void setWings(ServerPlayerEntity p, boolean on) {
        setWingsInternal(p, on);
        p.setAttached(FORM, on ? 2 : 1);
        if (on && !p.isOnGround()) {
            p.startGliding();
        }
        msg(p, on ? "Flügel ausgeklappt: In der Luft Leertaste drücken, dann mit Raketen in der Hand fliegen." : "Flügel eingeklappt.", Formatting.AQUA);
    }

    /**
     * Fluegel: man fliegt wie mit einer Elytra (in der Luft Leertaste, dann Raketen in der Hand benutzen).
     * Das Zeichen dafuer ist ein Eintrag mit Betrag 0 am Groessen-Attribut (wird zum Client uebertragen, der Mixin erlaubt dann das Gleiten).
     */
    private static void setWingsInternal(ServerPlayerEntity p, boolean on) {
        EntityAttributeInstance scale = p.getAttributeInstance(EntityAttributes.SCALE);
        if (scale != null) {
            if (on) {
                scale.overwritePersistentModifier(new EntityAttributeModifier(WINGS_FLAG, 0.0, EntityAttributeModifier.Operation.ADD_VALUE));
            } else {
                scale.removeModifier(WINGS_FLAG);
            }
        }
        if (!on && p.isGliding()) {
            p.stopGliding();
        }
        setFlightOff(p);
    }

    // ---------------------------------------------------------------- Koerper

    private static FluggeraetEntity spawnBody(ServerPlayerEntity p) {
        ServerWorld w = p.getEntityWorld();
        FluggeraetEntity e = ModEntities.FLUGGERAET.create(w, SpawnReason.TRIGGERED);
        if (e == null) {
            return null;
        }
        e.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), p.getYaw(), 0.0f);
        e.setOwner(p.getUuid());
        e.setWings(form(p) == 2);
        w.spawnEntity(e);
        return e;
    }

    public static FluggeraetEntity findBody(MinecraftServer server, UUID id) {
        if (id == null) {
            return null;
        }
        for (ServerWorld w : server.getWorlds()) {
            Entity e = w.getEntity(id);
            if (e instanceof FluggeraetEntity f) {
                return f;
            }
        }
        return null;
    }

    public static void discardBody(MinecraftServer server, UUID id) {
        FluggeraetEntity f = findBody(server, id);
        if (f != null) {
            f.discard();
        }
    }

    private static void reset(ServerPlayerEntity p) {
        p.setAttached(FORM, 0);
        p.setAttached(IN_BASE, false);
        p.setAttached(BODY, "");
        p.setAttached(BODY_POS, "");
    }

    /** Jeden Tick: Koerper folgt dem Spieler, kein Fallschaden, Spieler in der Basis bleibt im Baubereich. */
    private static void tick(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            int f = form(p);
            if (f <= 0) {
                continue;
            }
            p.fallDistance = 0.0;
            if (inBase(p)) {
                ServerWorld pw = server.getWorld(POCKET);
                if (pw != null && p.getEntityWorld() == pw) {
                    ensureBox(pw);
                }
                clampToBase(p);
                continue;
            }
            FluggeraetEntity body = findBody(server, bodyUuid(p));
            if (body == null && p.age % 20 == 0) {
                body = spawnBody(p);
                if (body != null) {
                    p.setAttached(BODY, body.getUuid().toString());
                }
            }
            if (body != null) {
                body.setInBase(false);
                body.setWings(f == 2);
                if (body.getEntityWorld() != p.getEntityWorld()) {
                    continue;
                }
                body.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), p.getYaw(), 0.0f);
            }
        }
    }

    private static void clampToBase(ServerPlayerEntity p) {
        if (!p.getEntityWorld().getRegistryKey().equals(POCKET)) {
            return;
        }
        double x = Math.max(B_MIN + 0.5, Math.min(B_MAX + 0.5, p.getX()));
        double z = Math.max(B_MIN + 0.5, Math.min(B_MAX + 0.5, p.getZ()));
        double y = Math.max(Y_MIN + 0.0, Math.min(Y_MAX - 2.0, p.getY()));
        if (x != p.getX() || z != p.getZ() || y != p.getY()) {
            p.teleport(p.getEntityWorld(), x, y, z, java.util.Set.of(), p.getYaw(), p.getPitch(), false);
            msg(p, "Das ist die Grenze deiner Basis (100 x 100 x 100).", Formatting.YELLOW);
        }
    }

    // ---------------------------------------------------------------- Basis

    public static void enterBase(ServerPlayerEntity p) {
        if (form(p) == 0 || inBase(p)) {
            msg(p, "In die Basis geht es nur im großen Zustand.", Formatting.YELLOW);
            return;
        }
        MinecraftServer server = p.getEntityWorld().getServer();
        ServerWorld pocket = server.getWorld(POCKET);
        if (pocket == null) {
            msg(p, "Die Basis-Dimension ist nicht geladen.", Formatting.RED);
            return;
        }
        FluggeraetEntity body = findBody(server, bodyUuid(p));
        if (body == null) {
            body = spawnBody(p);
            if (body != null) {
                p.setAttached(BODY, body.getUuid().toString());
            }
        }
        if (body != null) {
            body.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), p.getYaw(), 0.0f);
            body.setInBase(true);
            body.setWings(form(p) == 2);
        }
        p.setAttached(BODY_POS, p.getEntityWorld().getRegistryKey().getValue() + ";" + p.getX() + ";" + p.getY() + ";" + p.getZ() + ";" + p.getYaw());
        keepLoaded(server);
        ensureBox(pocket);
        ensureCockpit(pocket);
        removeBodyFlag(p); // innen wieder normale Hitbox, die 50 Herzen bleiben
        EntityAttributeInstance sc = p.getAttributeInstance(EntityAttributes.SCALE);
        if (sc != null) {
            sc.removeModifier(WINGS_FLAG);
        }
        if (p.isGliding()) {
            p.stopGliding();
        }
        setFlightOff(p);
        p.setAttached(IN_BASE, true);
        p.teleport(pocket, ENTRY.x, ENTRY.y, ENTRY.z, java.util.Set.of(), 180.0f, 0.0f, true);
        msg(p, "Du bist in deiner Basis. Zurück geht es über das Führerhaus.", Formatting.GOLD);
    }

    private static void setFlightOff(ServerPlayerEntity p) {
        PlayerAbilities ab = p.getAbilities();
        if (!p.isCreative() && !p.isSpectator()) {
            ab.allowFlying = false;
            ab.flying = false;
            ab.setFlySpeed(0.05f);
            p.sendAbilitiesUpdate();
        }
    }

    public static void leaveBase(ServerPlayerEntity p) {
        if (!inBase(p)) {
            return;
        }
        MinecraftServer server = p.getEntityWorld().getServer();
        String s = p.getAttached(BODY_POS);
        if (s == null || s.isEmpty()) {
            msg(p, "Der Körper wurde nicht gefunden.", Formatting.RED);
            return;
        }
        String[] a = s.split(";");
        ServerWorld w = null;
        for (ServerWorld sw : server.getWorlds()) {
            if (sw.getRegistryKey().getValue().toString().equals(a[0])) {
                w = sw;
            }
        }
        if (w == null) {
            msg(p, "Die Welt des Körpers wurde nicht gefunden.", Formatting.RED);
            return;
        }
        double x = Double.parseDouble(a[1]);
        double y = Double.parseDouble(a[2]);
        double z = Double.parseDouble(a[3]);
        float yaw = Float.parseFloat(a[4]);
        p.setAttached(IN_BASE, false);
        p.teleport(w, x, y, z, java.util.Set.of(), yaw, 0.0f, true);
        addFlags(p);
        FluggeraetEntity body = findBody(server, bodyUuid(p));
        if (body == null) {
            body = spawnBody(p);
            if (body != null) {
                p.setAttached(BODY, body.getUuid().toString());
            }
        }
        if (body != null) {
            body.setInBase(false);
        }
        if (form(p) == 2) {
            setWingsInternal(p, true);
        }
        msg(p, "Du steuerst wieder deinen großen Körper.", Formatting.GOLD);
    }

    /** Haelt den ganzen Bedrock-Kasten (Chunks -1..6) dauerhaft geladen, auch wenn niemand dort ist. */
    public static void keepLoaded(MinecraftServer server) {
        ServerWorld pocket = server.getWorld(POCKET);
        if (pocket == null) {
            return;
        }
        for (int cx = -1; cx <= 6; cx++) {
            for (int cz = -1; cz <= 6; cz++) {
                pocket.setChunkForced(cx, cz, true);
            }
        }
    }

    /** Baut den Bedrock-Kasten um den Baubereich, falls er noch fehlt (innen bleibt alles frei). */
    public static void ensureBox(ServerWorld w) {
        BlockPos a = new BlockPos(B_MIN - 1, Y_MIN - 1, B_MIN - 1);
        BlockPos b = new BlockPos(B_MAX + 1, Y_MAX + 1, B_MAX + 1);
        if (w.getBlockState(a).isOf(Blocks.BEDROCK) && w.getBlockState(b).isOf(Blocks.BEDROCK)
                && w.getBlockState(new BlockPos(B_MIN - 1, (Y_MIN + Y_MAX) / 2, 50)).isOf(Blocks.BEDROCK)) {
            return;
        }
        net.minecraft.block.BlockState bed = Blocks.BEDROCK.getDefaultState();
        int flags = net.minecraft.block.Block.NOTIFY_LISTENERS;
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int x = a.getX(); x <= b.getX(); x++) {
            for (int z = a.getZ(); z <= b.getZ(); z++) {
                w.setBlockState(m.set(x, a.getY(), z), bed, flags);
                w.setBlockState(m.set(x, b.getY(), z), bed, flags);
            }
        }
        for (int y = a.getY() + 1; y < b.getY(); y++) {
            for (int t = a.getX(); t <= b.getX(); t++) {
                w.setBlockState(m.set(t, y, a.getZ()), bed, flags);
                w.setBlockState(m.set(t, y, b.getZ()), bed, flags);
                w.setBlockState(m.set(a.getX(), y, t), bed, flags);
                w.setBlockState(m.set(b.getX(), y, t), bed, flags);
            }
        }
    }

    /** Baut beim ersten Betreten das Fuehrerhaus: kleine Plattform mit dem Cockpit-Block, den man nicht abbauen kann. */
    public static void ensureCockpit(ServerWorld w) {
        if (w.getBlockState(COCKPIT_POS).isOf(ModBlocks.COCKPIT)) {
            return;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                w.setBlockState(COCKPIT_POS.add(dx, -1, dz), Blocks.QUARTZ_BLOCK.getDefaultState());
            }
        }
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx += 4) {
                for (int dz = -2; dz <= 2; dz += 4) {
                    w.setBlockState(COCKPIT_POS.add(dx, dy, dz), Blocks.QUARTZ_PILLAR.getDefaultState());
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                w.setBlockState(COCKPIT_POS.add(dx, 3, dz), Blocks.SMOOTH_QUARTZ.getDefaultState());
            }
        }
        w.setBlockState(COCKPIT_POS.add(0, 3, 0), Blocks.SEA_LANTERN.getDefaultState());
        for (int dx = -2; dx <= 2; dx += 4) {
            for (int dz = -2; dz <= 2; dz += 4) {
                w.setBlockState(COCKPIT_POS.add(dx, -1, dz), Blocks.SEA_LANTERN.getDefaultState());
            }
        }
        w.setBlockState(COCKPIT_POS, ModBlocks.COCKPIT.getDefaultState());
    }
}
