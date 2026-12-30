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
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Die Verwandlung: 0 = normaler Spieler, 1 = grosser Kaefer (5x5 Hitbox, 3 hoch, 50 Herzen), 2 = Kaefer mit Fluegeln (Flug).
 * Aus dem grossen Zustand kommt man in die Basis (100x100x100 in einer eigenen Dimension). Dort ist man wieder normal gross,
 * der grosse Koerper bleibt draussen stehen. Zurueck geht es nur ueber das Fuehrerhaus (Cockpit) in der Basis.
 */
public final class Aircraft {
    public static final Identifier GIANT_FLAG = Identifier.fromNamespaceAndPath("rucksackplus", "giant_flag");
    public static final Identifier WINGS_FLAG = Identifier.fromNamespaceAndPath("rucksackplus", "wings_flag");
    public static final Identifier GIANT_HEALTH = Identifier.fromNamespaceAndPath("rucksackplus", "giant_health");
    public static final ResourceKey<Level> POCKET = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("rucksackplus", "pocket"));
    /**
     * Baubereich der Basis: 100 x 100 x 100 (x 0..99, z 0..99, y 140..239), ganz oben in der Dimension.
     * Drumherum steht ein Bedrock-Kasten (Boden y=139, Decke y=240, Waende bei -1 und 100). Sonst ist die Dimension leer (Void-Biom).
     */
    public static final int B_MIN = 0;
    public static final int B_MAX = 99;
    public static final int Y_MIN = 140;
    public static final int Y_MAX = 239;
    public static final BlockPos COCKPIT_POS = new BlockPos(50, 141, 48);
    public static final Vec3 ENTRY = new Vec3(50.5, 140.0, 53.5);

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
        FORM = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "form"), b -> b.persistent(Codec.INT).initializer(() -> 0));
        IN_BASE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "in_base"), b -> b.persistent(Codec.BOOL).initializer(() -> false));
        BODY = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "body"), b -> b.persistent(Codec.STRING).initializer(() -> ""));
        BODY_POS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "body_pos"), b -> b.persistent(Codec.STRING).initializer(() -> ""));
        PayloadTypeRegistry.serverboundPlay().register(FormActionPayload.ID, FormActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FormActionPayload.ID, (payload, ctx) -> action(ctx.player(), payload.action()));
        ServerTickEvents.END_SERVER_TICK.register(Aircraft::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Aircraft::keepLoaded);
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
            if (!alive) {
                discardBody(old.level().getServer(), bodyUuid(old));
                reset(now);
            }
        });
        // In der Basis darf nur im 100x100x100-Bereich gebaut werden
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> !(world.dimension().equals(POCKET) && !inside(pos)));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.dimension().equals(POCKET) && !inside(hit.getBlockPos().relative(hit.getDirection())) && !player.getItemInHand(hand).isEmpty()
                    && player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.BlockItem) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }

    public static boolean inside(BlockPos p) {
        return p.getX() >= B_MIN && p.getX() <= B_MAX && p.getZ() >= B_MIN && p.getZ() <= B_MAX && p.getY() >= Y_MIN && p.getY() <= Y_MAX;
    }

    public static int form(Player p) {
        Integer f = p.getAttached(FORM);
        return f == null ? 0 : f;
    }

    /** In der Basis ist, wer es gespeichert hat oder wer sich in der Basis-Dimension befindet (auch wenn die Merker verloren gingen). */
    public static boolean inBase(Player p) {
        return Boolean.TRUE.equals(p.getAttached(IN_BASE)) || p.level().dimension().equals(POCKET);
    }

    public static UUID bodyUuid(Player p) {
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

    private static void msg(ServerPlayer p, String text, ChatFormatting f) {
        p.sendOverlayMessage(Component.literal(text).withStyle(f));
    }

    public static void action(ServerPlayer p, int a) {
        repairOutside(p);
        if (!Upgrade.unlocked(p)) {
            msg(p, "Dafür brauchst du erst das Labor-Upgrade.", ChatFormatting.RED);
            return;
        }
        switch (a) {
            case 0 -> {
                if (inBase(p)) {
                    msg(p, "Du bist in der Basis. Geh zum Führerhaus, um zurückzukehren.", ChatFormatting.YELLOW);
                } else if (form(p) == 0) {
                    toGiant(p);
                } else {
                    toNormal(p);
                }
            }
            case 1 -> {
                if (inBase(p) || form(p) == 0) {
                    msg(p, "Flügel gehen nur im großen Zustand.", ChatFormatting.YELLOW);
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
    public static void backToNormal(ServerPlayer p) {
        repairOutside(p);
        if (inBase(p)) {
            msg(p, "Du bist in der Basis. Geh zum Führerhaus, um zurückzukehren.", ChatFormatting.YELLOW);
        } else if (form(p) == 0) {
            msg(p, "Du bist schon ein normaler Spieler.", ChatFormatting.YELLOW);
        } else {
            toNormal(p);
        }
    }

    // ---------------------------------------------------------------- Groesse und Herzen

    /** Passt der grosse Koerper (5x5, 3 hoch) an die Stelle des Spielers? */
    public static boolean hasRoom(ServerPlayer p) {
        AABB box = new AABB(p.getX() - 2.5, p.getY(), p.getZ() - 2.5, p.getX() + 2.5, p.getY() + 3.0, p.getZ() + 2.5);
        return !p.level().getBlockCollisions(p, box).iterator().hasNext();
    }

    private static void addFlags(ServerPlayer p) {
        AttributeInstance scale = p.getAttribute(Attributes.SCALE);
        if (scale != null) {
            // Betrag 0: aendert nichts an der Groesse, ist nur das (zum Client synchronisierte) Zeichen fuer die grosse Hitbox
            scale.addOrReplacePermanentModifier(new AttributeModifier(GIANT_FLAG, 0.0, AttributeModifier.Operation.ADD_VALUE));
        }
        AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.addOrReplacePermanentModifier(new AttributeModifier(GIANT_HEALTH, 80.0, AttributeModifier.Operation.ADD_VALUE));
        }
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
        p.refreshDimensions();
    }

    private static void removeBodyFlag(ServerPlayer p) {
        AttributeInstance scale = p.getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.removeModifier(GIANT_FLAG);
        }
        p.removeEffect(MobEffects.INVISIBILITY);
        p.refreshDimensions();
    }

    private static void removeHealth(ServerPlayer p) {
        AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.removeModifier(GIANT_HEALTH);
        }
    }

    public static void toGiant(ServerPlayer p) {
        if (p.level().dimension().equals(POCKET)) {
            msg(p, "In der Basis kannst du dich nicht verwandeln. Geh zum Führerhaus oder gib /raus ein.", ChatFormatting.YELLOW);
            return;
        }
        if (!hasRoom(p)) {
            msg(p, "Hier ist nicht genug Platz (5 Blöcke breit, 3 hoch).", ChatFormatting.RED);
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
            p.setAttached(BODY, body.getUUID().toString());
        }
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.IRON_GOLEM_REPAIR, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 0.5f);
        msg(p, "Du bist jetzt groß.", ChatFormatting.GOLD);
    }

    public static void toNormal(ServerPlayer p) {
        float giantMax = p.getMaxHealth();
        float giantHealth = p.getHealth();
        setWingsInternal(p, false);
        removeBodyFlag(p);
        removeHealth(p);
        // Anteil an den Herzen bleibt gleich (volle Herzen gross = volle Herzen normal), egal wie viele Extra-Herzen (Skill, Rang) man hat
        float normalMax = p.getMaxHealth();
        float newHealth = giantMax > 0.0f ? giantHealth * normalMax / giantMax : normalMax;
        p.setHealth(Math.max(1.0f, Math.min(normalMax, newHealth)));
        p.setAttached(FORM, 0);
        discardBody(p.level().getServer(), bodyUuid(p));
        p.setAttached(BODY, "");
        msg(p, "Du bist wieder normal.", ChatFormatting.GOLD);
    }

    /** Fluegel auspacken (Flug) oder einpacken. */
    public static void setWings(ServerPlayer p, boolean on) {
        setWingsInternal(p, on);
        p.setAttached(FORM, on ? 2 : 1);
        if (on && !p.onGround()) {
            p.startFallFlying();
        }
        msg(p, on ? "Flügel ausgeklappt: In der Luft Leertaste drücken, dann mit Raketen in der Hand fliegen." : "Flügel eingeklappt.", ChatFormatting.AQUA);
    }

    /**
     * Fluegel: man fliegt wie mit einer Elytra (in der Luft Leertaste, dann Raketen in der Hand benutzen).
     * Das Zeichen dafuer ist ein Eintrag mit Betrag 0 am Groessen-Attribut (wird zum Client uebertragen, der Mixin erlaubt dann das Gleiten).
     */
    private static void setWingsInternal(ServerPlayer p, boolean on) {
        AttributeInstance scale = p.getAttribute(Attributes.SCALE);
        if (scale != null) {
            if (on) {
                scale.addOrReplacePermanentModifier(new AttributeModifier(WINGS_FLAG, 0.0, AttributeModifier.Operation.ADD_VALUE));
            } else {
                scale.removeModifier(WINGS_FLAG);
            }
        }
        if (!on && p.isFallFlying()) {
            p.stopFallFlying();
        }
        setFlightOff(p);
    }

    // ---------------------------------------------------------------- Koerper

    private static FluggeraetEntity spawnBody(ServerPlayer p) {
        ServerLevel w = p.level();
        FluggeraetEntity e = ModEntities.FLUGGERAET.create(w, EntitySpawnReason.TRIGGERED);
        if (e == null) {
            return null;
        }
        e.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0f);
        e.setOwner(p.getUUID());
        e.setWings(form(p) == 2);
        w.addFreshEntity(e);
        return e;
    }

    public static FluggeraetEntity findBody(MinecraftServer server, UUID id) {
        if (id == null) {
            return null;
        }
        for (ServerLevel w : server.getAllLevels()) {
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

    private static void reset(ServerPlayer p) {
        p.setAttached(FORM, 0);
        p.setAttached(IN_BASE, false);
        p.setAttached(BODY, "");
        p.setAttached(BODY_POS, "");
    }

    /** In der Basis gibt es Regeneration 5, solange man nicht angegriffen wird (nach einem Treffer ca. 5 Sekunden Pause). */
    static boolean underAttack(ServerPlayer p) {
        if (p.getLastDamageSource() != null) {
            return true;
        }
        int t = p.getLastHurtByMobTimestamp();
        return t > 0 && p.tickCount - t < 100 && p.tickCount >= t;
    }

    static void baseRegenForTest(ServerPlayer p) {
        baseRegen(p);
    }

    private static void baseRegen(ServerPlayer p) {
        if (!inBase(p)) {
            return;
        }
        if (underAttack(p)) {
            MobEffectInstance cur = p.getEffect(MobEffects.REGENERATION);
            if (cur != null && cur.getAmplifier() == 4 && cur.getDuration() <= 40) {
                p.removeEffect(MobEffects.REGENERATION);
            }
            return;
        }
        if (p.getHealth() < p.getMaxHealth() && p.tickCount % 10 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 30, 4, true, false, true));
        }
    }

    /** Jeden Tick: Koerper folgt dem Spieler, kein Fallschaden, Spieler in der Basis bleibt im Baubereich. */
    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            repairOutside(p);
            baseRegen(p);
            int f = form(p);
            if (f <= 0) {
                continue;
            }
            p.fallDistance = 0.0;
            if (inBase(p)) {
                ServerLevel pw = server.getLevel(POCKET);
                if (pw != null && p.level() == pw) {
                    ensureBox(pw);
                }
                clampToBase(p);
                continue;
            }
            FluggeraetEntity body = findBody(server, bodyUuid(p));
            if (body == null && p.tickCount % 20 == 0) {
                body = spawnBody(p);
                if (body != null) {
                    p.setAttached(BODY, body.getUUID().toString());
                }
            }
            if (body != null) {
                body.setInBase(false);
                body.setWings(f == 2);
                if (body.level() != p.level()) {
                    continue;
                }
                body.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0f);
            }
        }
    }

    private static void clampToBase(ServerPlayer p) {
        if (!p.level().dimension().equals(POCKET)) {
            return;
        }
        double x = Math.max(B_MIN + 0.5, Math.min(B_MAX + 0.5, p.getX()));
        double z = Math.max(B_MIN + 0.5, Math.min(B_MAX + 0.5, p.getZ()));
        double y = Math.max(Y_MIN + 0.0, Math.min(Y_MAX - 2.0, p.getY()));
        if (x != p.getX() || z != p.getZ() || y != p.getY()) {
            p.teleportTo(p.level(), x, y, z, java.util.Set.of(), p.getYRot(), p.getXRot(), false);
            msg(p, "Das ist die Grenze deiner Basis (100 x 100 x 100).", ChatFormatting.YELLOW);
        }
    }

    // ---------------------------------------------------------------- Basis

    public static void enterBase(ServerPlayer p) {
        if (form(p) == 0 || inBase(p)) {
            msg(p, "In die Basis geht es nur im großen Zustand.", ChatFormatting.YELLOW);
            return;
        }
        MinecraftServer server = p.level().getServer();
        ServerLevel pocket = server.getLevel(POCKET);
        if (pocket == null) {
            msg(p, "Die Basis-Dimension ist nicht geladen.", ChatFormatting.RED);
            return;
        }
        FluggeraetEntity body = findBody(server, bodyUuid(p));
        if (body == null) {
            body = spawnBody(p);
            if (body != null) {
                p.setAttached(BODY, body.getUUID().toString());
            }
        }
        if (body != null) {
            body.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0f);
            body.setInBase(true);
            body.setWings(form(p) == 2);
        }
        p.setAttached(BODY_POS, p.level().dimension().identifier() + ";" + p.getX() + ";" + p.getY() + ";" + p.getZ() + ";" + p.getYRot());
        keepLoaded(server);
        ensureBox(pocket);
        ensureCockpit(pocket);
        removeBodyFlag(p); // innen wieder normale Hitbox, die 50 Herzen bleiben
        AttributeInstance sc = p.getAttribute(Attributes.SCALE);
        if (sc != null) {
            sc.removeModifier(WINGS_FLAG);
        }
        if (p.isFallFlying()) {
            p.stopFallFlying();
        }
        setFlightOff(p);
        p.setAttached(IN_BASE, true);
        p.teleportTo(pocket, ENTRY.x, ENTRY.y, ENTRY.z, java.util.Set.of(), 180.0f, 0.0f, true);
        msg(p, "Du bist in deiner Basis. Zurück geht es über das Führerhaus.", ChatFormatting.GOLD);
    }

    private static void setFlightOff(ServerPlayer p) {
        Abilities ab = p.getAbilities();
        if (!p.isCreative() && !p.isSpectator()) {
            ab.mayfly = false;
            ab.flying = false;
            ab.setFlyingSpeed(0.05f);
            p.onUpdateAbilities();
        }
    }

    /**
     * Wer die Basis auf anderem Weg verlassen hat (/rtp, /home, /tpa, Befehle ...), steht draußen, gilt aber noch als "in der Basis".
     * Dann wird der Zustand sofort richtig gesetzt: wieder groß (neuer Körper hier) oder ganz normal.
     */
    public static boolean repairOutside(ServerPlayer p) {
        if (!Boolean.TRUE.equals(p.getAttached(IN_BASE)) || p.level().dimension().equals(POCKET)) {
            return false;
        }
        MinecraftServer server = p.level().getServer();
        p.setAttached(IN_BASE, false);
        discardBody(server, bodyUuid(p));
        p.setAttached(BODY, "");
        p.setAttached(BODY_POS, "");
        if (form(p) <= 0) {
            setWingsInternal(p, false);
            removeBodyFlag(p);
            removeHealth(p);
            msg(p, "Du hast die Basis verlassen.", ChatFormatting.GOLD);
            return true;
        }
        addFlags(p);
        FluggeraetEntity body = spawnBody(p);
        if (body != null) {
            p.setAttached(BODY, body.getUUID().toString());
            body.setInBase(false);
        }
        if (form(p) == 2) {
            setWingsInternal(p, true);
        }
        msg(p, "Du hast die Basis verlassen und bist wieder groß.", ChatFormatting.GOLD);
        return true;
    }

    /** Notausgang: wieder ganz normaler Spieler am Welt-Spawn der Oberwelt. Funktioniert immer, auch wenn Merker fehlen. */
    public static void emergencyExit(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        setWingsInternal(p, false);
        removeBodyFlag(p);
        removeHealth(p);
        discardBody(server, bodyUuid(p));
        reset(p);
        ServerLevel ow = server.overworld();
        BlockPos spawn = ow.getRespawnData().pos();
        ow.getChunk(spawn.getX() >> 4, spawn.getZ() >> 4);
        BlockPos top = ow.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
        p.teleportTo(ow, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0.0f, true);
        p.setHealth(Math.max(1.0f, Math.min(p.getHealth(), p.getMaxHealth())));
        msg(p, "Du bist wieder draußen (am Welt-Spawn) und ganz normal.", ChatFormatting.GOLD);
    }

    /** Befehl /raus: aus der Basis heraus. */
    public static boolean exitCommand(ServerPlayer p) {
        if (!inBase(p)) {
            msg(p, "Du bist nicht in der Basis.", ChatFormatting.YELLOW);
            return false;
        }
        leaveBase(p);
        return true;
    }

    public static void leaveBase(ServerPlayer p) {
        if (!inBase(p)) {
            return;
        }
        MinecraftServer server = p.level().getServer();
        String s = p.getAttached(BODY_POS);
        if (form(p) == 0 || s == null || s.isEmpty()) {
            // Der Körper ist weg (zum Beispiel weil Merker beim Speichern verloren gingen): sicher nach draußen
            emergencyExit(p);
            return;
        }
        String[] a = s.split(";");
        ServerLevel w = null;
        for (ServerLevel sw : server.getAllLevels()) {
            if (sw.dimension().identifier().toString().equals(a[0])) {
                w = sw;
            }
        }
        double x = 0;
        double y = 0;
        double z = 0;
        float yaw = 0;
        try {
            x = Double.parseDouble(a[1]);
            y = Double.parseDouble(a[2]);
            z = Double.parseDouble(a[3]);
            yaw = Float.parseFloat(a[4]);
        } catch (RuntimeException e) {
            w = null;
        }
        if (w == null) {
            emergencyExit(p);
            return;
        }
        p.setAttached(IN_BASE, false);
        p.teleportTo(w, x, y, z, java.util.Set.of(), yaw, 0.0f, true);
        addFlags(p);
        FluggeraetEntity body = findBody(server, bodyUuid(p));
        if (body == null) {
            body = spawnBody(p);
            if (body != null) {
                p.setAttached(BODY, body.getUUID().toString());
            }
        }
        if (body != null) {
            body.setInBase(false);
        }
        if (form(p) == 2) {
            setWingsInternal(p, true);
        }
        msg(p, "Du steuerst wieder deinen großen Körper.", ChatFormatting.GOLD);
    }

    /** Haelt den ganzen Bedrock-Kasten (Chunks -1..6) dauerhaft geladen, auch wenn niemand dort ist. */
    public static void keepLoaded(MinecraftServer server) {
        ServerLevel pocket = server.getLevel(POCKET);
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
    public static void ensureBox(ServerLevel w) {
        BlockPos a = new BlockPos(B_MIN - 1, Y_MIN - 1, B_MIN - 1);
        BlockPos b = new BlockPos(B_MAX + 1, Y_MAX + 1, B_MAX + 1);
        if (w.getBlockState(a).is(Blocks.BEDROCK) && w.getBlockState(b).is(Blocks.BEDROCK)
                && w.getBlockState(new BlockPos(B_MIN - 1, (Y_MIN + Y_MAX) / 2, 50)).is(Blocks.BEDROCK)) {
            return;
        }
        net.minecraft.world.level.block.state.BlockState bed = Blocks.BEDROCK.defaultBlockState();
        int flags = net.minecraft.world.level.block.Block.UPDATE_CLIENTS;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = a.getX(); x <= b.getX(); x++) {
            for (int z = a.getZ(); z <= b.getZ(); z++) {
                w.setBlock(m.set(x, a.getY(), z), bed, flags);
                w.setBlock(m.set(x, b.getY(), z), bed, flags);
            }
        }
        for (int y = a.getY() + 1; y < b.getY(); y++) {
            for (int t = a.getX(); t <= b.getX(); t++) {
                w.setBlock(m.set(t, y, a.getZ()), bed, flags);
                w.setBlock(m.set(t, y, b.getZ()), bed, flags);
                w.setBlock(m.set(a.getX(), y, t), bed, flags);
                w.setBlock(m.set(b.getX(), y, t), bed, flags);
            }
        }
    }

    /** Baut beim ersten Betreten das Fuehrerhaus: kleine Plattform mit dem Cockpit-Block, den man nicht abbauen kann. */
    public static void ensureCockpit(ServerLevel w) {
        if (w.getBlockState(COCKPIT_POS).is(ModBlocks.COCKPIT)) {
            return;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                w.setBlockAndUpdate(COCKPIT_POS.offset(dx, -1, dz), Blocks.QUARTZ_BLOCK.defaultBlockState());
            }
        }
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx += 4) {
                for (int dz = -2; dz <= 2; dz += 4) {
                    w.setBlockAndUpdate(COCKPIT_POS.offset(dx, dy, dz), Blocks.QUARTZ_PILLAR.defaultBlockState());
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                w.setBlockAndUpdate(COCKPIT_POS.offset(dx, 3, dz), Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
        }
        w.setBlockAndUpdate(COCKPIT_POS.offset(0, 3, 0), Blocks.SEA_LANTERN.defaultBlockState());
        for (int dx = -2; dx <= 2; dx += 4) {
            for (int dz = -2; dz <= 2; dz += 4) {
                w.setBlockAndUpdate(COCKPIT_POS.offset(dx, -1, dz), Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
        w.setBlockAndUpdate(COCKPIT_POS, ModBlocks.COCKPIT.defaultBlockState());
    }
}
