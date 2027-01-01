package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.*;
import java.util.*;
/** Trainings-Arena in einer eigenen Singleplayer-Welt. Läuft nur dort, nie auf Servern und nie in anderen Welten. */
final class Arena {
    static final String WORLD = "PvP-Mod Arena"; static final int FLOOR = -50, RADIUS = 48, LX = 0, LY = FLOOR + 15, LZ = -76; private static final double Y = FLOOR + 1;
    enum Mode { BOTS("Bots"), ARMEE("Armee"), WELLEN("Wellen"), ZIEL("Übungs-Gegner"), PERLEN("Perlen-Training"), BOGEN("Bogen-Schießstand"), SCHILD("Schild-Training"), CRYSTAL("Crystal-Training"), WARM("Aufwärmen"); final String title; Mode(String t) { title = t; } boolean fight() { return ordinal() < 3; } }
    static final String[] LEVEL = {"Leicht", "Mittel", "Schwer", "Profi"}, GEAR = {"Leder", "Eisen", "Diamant", "Netherite"};
    static final class Setup { Mode mode = Mode.BOTS; int count = 10, allies = 30, level = 1, gear = 2; Setup() {} Setup(Mode m) { mode = m; } Setup(Mode m, int c, int a, int l, int g) { mode = m; count = c; allies = a; level = l; gear = g; } }
    /** Was der Bildschirm zeigt. */
    record View(Mode mode, String title, int foes, int foesAll, int allies, int alliesAll, int score, int wave, long start, long end, String hint, boolean over, boolean win, int kills, int hits, int taken) {}
    static volatile View view; static volatile boolean running; static Setup last = new Setup(); private static Setup pending; private static int wait;

    // ---- Auf der Seite des Spielers ----
    static boolean here() { var s = Minecraft.getInstance().getSingleplayerServer(); return s != null && here(s); }
    private static boolean here(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString().equals(WORLD); }
    /** Startet sofort, wenn man schon in der Arena ist; sonst wird die Welt zuerst geöffnet oder neu gebaut. */
    static void play(Setup s) { Minecraft mc = Minecraft.getInstance(); last = s; if (here()) { mc.setScreen(null); var sv = mc.getSingleplayerServer(); sv.execute(() -> begin(sv, s)); return; } pending = s; if (mc.level != null) mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE); open(mc); }
    private static void open(Minecraft mc) {
        var title = new net.minecraft.client.gui.screens.TitleScreen(); wait = 0; var flow = mc.createWorldOpenFlows(); if (mc.getLevelSource().levelExists(WORLD)) { flow.openWorld(WORLD, () -> { pending = null; mc.setScreen(title); }); return; }
        var cfg = WorldDataConfiguration.DEFAULT; flow.createFreshLevel(WORLD, new LevelSettings(WORLD, GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(cfg.enabledFeatures()), cfg), new WorldOptions(1, false, false), WorldPresets::createFlatWorldDimensions, title);
    }
    private static boolean goLobby; static volatile boolean lobby, back;
    /** In die Trainingswelt teleportieren; dort steht man zuerst in der Lobby. */
    static void visit() { Minecraft mc = Minecraft.getInstance(); if (here()) { mc.setScreen(null); var sv = mc.getSingleplayerServer(); sv.execute(() -> lobby(sv)); return; } pending = null; goLobby = true; if (mc.level != null) mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE); open(mc); }
    static void leave() { var mc = Minecraft.getInstance(); view = null; running = false; mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE); mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); }
    static void stop() { var sv = Minecraft.getInstance().getSingleplayerServer(); if (sv != null && here(sv)) sv.execute(() -> { view = null; running = false; lobby(sv); }); else { view = null; running = false; } }
    static void clientTick(Minecraft mc) { if (mc.level == null) { if (pending == null) { view = null; running = false; } return; } if (goLobby && mc.player != null && here() && lobby) goLobby = false; if (pending == null || mc.player == null || !here()) return; if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)) return; if (++wait < 30) return; Setup s = pending; pending = null; play(s); }
    private static View told;
    /** Zeigt das Ergebnis, sobald eine Runde vorbei ist. */
    static void result(Minecraft mc) { View v = view; if (v != null && v.over && v != told && back && mc.player != null && (mc.screen == null || !(mc.screen instanceof Panel))) { told = v; Training.record(v); mc.setScreen(new ArenaEnd(v)); } }

    // ---- Auf der Seite der Welt ----
    private static final class Bot { Mannequin e; boolean ally, archer; LivingEntity goal; int cool, side = 1, turn, guard, eat, raise; }
    private static final List<Bot> bots = new ArrayList<>(); private static Mode mode; private static Setup set; private static long start, until; private static int kills, hits, taken, score, wave, goal, stage, next, foesAll, alliesAll, warm; private static BlockPos target; private static String hint = ""; private static final Set<Integer> crystals = new HashSet<>(); private static final Random rnd = new Random(); private static boolean done; private static long shieldUp; private static int load;
    /** Für den Test: wo stehen beide Seiten, und wie viele kommen überhaupt zum Zug? */
    static String stats(ServerLevel lv) { StringBuilder s = new StringBuilder(); for (boolean a : new boolean[]{true, false}) { double z = 0, hp = 0; int n = 0, tick = 0, arch = 0; for (Bot b : bots) if (b.ally == a && b.e.isAlive()) { n++; z += b.e.getZ(); hp += b.e.getHealth(); if (b.archer) arch++; if (lv.isPositionEntityTicking(b.e.blockPosition())) tick++; } s.append(a ? "Blau " : " | Rot ").append(n).append(" z=").append(Math.round(z / Math.max(1, n))).append(" hp=").append(Math.round(hp / Math.max(1, n))).append(" aktiv=").append(tick).append(" Bogen=").append(arch); } return s.toString(); }
    static int botCount() { return bots.size(); }
    static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> { if (!here(s)) return; if (mode == null) { rest(s); return; } try { tick(s); } catch (RuntimeException e) { PvpMod.LOG.error("Arena", e); mode = null; running = false; view = null; } });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(s -> { bots.clear(); mode = null; running = false; lobby = false; });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, d, n) -> { if (mode == null) return !lobby || !(e instanceof ServerPlayer || e instanceof Mannequin) || !here(e.level().getServer()); Entity a = d.getEntity(); Bot v = bot(e), w = bot(a); if (v != null && v.ally && (a instanceof ServerPlayer || w != null && w.ally)) return false; if (v != null && !v.ally && w != null && !w.ally && mode.fight()) return false; if (e instanceof ServerPlayer && w != null && w.ally) return false; return true; });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((e, d, n, t, b) -> { if (mode == null) return; if (d.getEntity() instanceof ServerPlayer && bot(e) != null && !b) hits++; if (e instanceof ServerPlayer && bot(d.getEntity()) != null) taken++; });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DEATH.register((e, d, n) -> { if (mode == null || !(e instanceof ServerPlayer p) || !here(p.level().getServer())) return true;
            // Diese Frage kommt vor dem Totem: hat man eins in der Hand, rettet es einen ganz normal und der Kampf geht weiter
            if (!d.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) for (InteractionHand h : InteractionHand.values()) if (p.getItemInHand(h).has(DataComponents.DEATH_PROTECTION)) return true; p.setHealth(p.getMaxHealth()); p.removeAllEffects(); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 4, false, false)); if (!done) finish(false, "Du bist gefallen"); return false; });
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((p, w, h) -> { if (!w.isClientSide() || !lobby || !here()) return InteractionResult.PASS; for (var s : Lobby.Spot.values()) if (p.getItemInHand(h).is(s.icon)) { Lobby.open(s); return InteractionResult.FAIL; } return InteractionResult.PASS; });
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((p, w, h, e, r) -> w.isClientSide() && npc(e) ? InteractionResult.FAIL : InteractionResult.PASS);
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((p, w, h, e, r) -> w.isClientSide() && npc(e) ? InteractionResult.FAIL : InteractionResult.PASS);
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((e, d) -> { if (mode != null && d.getEntity() instanceof ServerPlayer && bot(e) != null && !done) kills++; });
    }
    /** Figur in der Lobby angeklickt? */
    private static boolean npc(Entity e) { if (!lobby || !(e instanceof Mannequin) || e.getCustomName() == null || !here()) return false; var mc = Minecraft.getInstance(); for (var s : Lobby.Spot.values()) if (e.getCustomName().getString().equals(s.title)) { if (mc.screen == null) Lobby.open(s); return true; } return false; }
    private static void rules(MinecraftServer sv) { ServerLevel lv = sv.overworld(); GameRules r = lv.getGameRules(); r.set(GameRules.ADVANCE_TIME, false, sv); r.set(GameRules.ADVANCE_WEATHER, false, sv); r.set(GameRules.SPAWN_MOBS, false, sv); r.set(GameRules.KEEP_INVENTORY, true, sv); r.set(GameRules.IMMEDIATE_RESPAWN, true, sv); r.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, sv); lv.setDayTime(6000); lv.setWeatherParameters(100000, 0, false, false); if (!lv.getBlockState(new BlockPos(0, -63, 0)).is(Blocks.LODESTONE)) build(lv); }
    /** Lobby neben dem Stadion: vier Figuren und vier Sachen in der Hotbar, mit denen man alles auswählt. */
    private static void lobby(MinecraftServer sv) {
        if (sv.getPlayerList().getPlayers().isEmpty()) return; ServerLevel lv = sv.overworld(); ServerPlayer p = sv.getPlayerList().getPlayers().get(0); rules(sv); clean(lv); mode = null; running = false; lobby = true; for (int x = -1; x <= 0; x++) for (int z = -6; z <= -5; z++) lv.setChunkForced(x, z, true);
        p.stopRiding(); p.setGameMode(GameType.ADVENTURE); p.removeAllEffects(); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); p.clearFire(); p.teleportTo(lv, LX + .5, LY + 1, LZ - 4.5, Set.of(), 0, 0, true); p.setDeltaMovement(Vec3.ZERO); ItemStack[] a = Loadout.empty(); for (var s : Lobby.Spot.values()) { ItemStack i = new ItemStack(s.icon); i.set(DataComponents.CUSTOM_NAME, Component.literal(s.title + " (Rechtsklick)").withStyle(c -> c.withItalic(false).withColor(0x5CD6FF))); a[s.ordinal() == 3 ? 8 : s.ordinal()] = i; } Loadout.wear(p, a); p.getInventory().setSelectedSlot(0); p.inventoryMenu.broadcastChanges();
        Item[][] look = {{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_SWORD}, {Items.AIR, Items.DIAMOND_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.IRON_BOOTS, Items.MACE}, {Items.TURTLE_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS, Items.BOW}, {Items.AIR, Items.AIR, Items.AIR, Items.AIR, Items.OAK_DOOR}}; EquipmentSlot[] es = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        for (var s : Lobby.Spot.values()) { Mannequin e = (Mannequin) EntityType.MANNEQUIN.create(lv, EntitySpawnReason.COMMAND); double x = LX + .5 + (1.5 - s.ordinal()) * 3; e.snapTo(x, LY + 1, LZ + .5, 180, 0); e.setYHeadRot(180); e.setYBodyRot(180); e.setHideDescription(true); e.setImmovable(true); e.setCustomName(Component.literal(s.title)); e.setCustomNameVisible(true); for (int i = 0; i < 5; i++) e.setItemSlot(es[i], new ItemStack(look[s.ordinal()][i])); lv.addFreshEntity(e); }
    }
    /** Zwischen den Kämpfen: wer neu in die Welt kommt, landet in der Lobby; runterfallen geht nicht. */
    private static void rest(MinecraftServer s) { if (s.getPlayerList().getPlayers().isEmpty()) return; ServerPlayer p = s.getPlayerList().getPlayers().get(0); if (!lobby) { if (pending == null && ++calm > 10) { calm = 0; lobby(s); } return; } if (p.getY() < LY - 3 || Math.hypot(p.getX() - LX, p.getZ() - LZ) > 14) p.teleportTo(p.level(), LX + .5, LY + 1, LZ - 4.5, Set.of(), 0, 0, true); } private static int calm;
    private static Bot bot(Entity e) { if (e instanceof Mannequin) for (Bot b : bots) if (b.e == e) return b; return null; }

    private static void begin(MinecraftServer sv, Setup s) { long t0 = System.nanoTime(); begin2(sv, s); PvpMod.LOG.info("Runde vorbereitet in {} ms", (System.nanoTime() - t0) / 1000000); }
    private static void begin2(MinecraftServer sv, Setup s) {
        ServerLevel lv = sv.overworld(); ServerPlayer p = sv.getPlayerList().getPlayers().get(0); rules(sv); lobby = back = false;
        for (int x = -4; x < 4; x++) for (int z = -4; z < 4; z++) lv.setChunkForced(x, z, true); // sonst stehen Bots weit weg still
        clean(lv); set = s; mode = s.mode; kills = hits = taken = score = wave = stage = goal = 0; foesAll = alliesAll = 0; crystals.clear(); target = null; done = false; load = 300; until = 0; warm = 0; hint = ""; teams(sv); p.setGameMode(GameType.SURVIVAL); p.stopRiding(); p.removeAllEffects(); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); p.getFoodData().setSaturation(20); p.clearFire(); p.experienceLevel = 0;
        place(p, 0, -24, 0); stage(lv, p, s.mode); running = true; start = System.currentTimeMillis(); String h = hint; hint = "Arena wird geladen …"; show(false, false); hint = h;
    }
    /** Stellt die Runde auf: Ausrüstung und Gegner. */
    private static void stage(ServerLevel lv, ServerPlayer p, Mode m) {
        mode = m; p.getInventory().clearContent(); next = 60; for (Bot b : bots) b.e.discard(); bots.clear(); target = null; long now = System.currentTimeMillis();
        switch (m) {
            case BOTS -> { kit(p); group(lv, set.count, false, 14); hint = "Besiege alle Bots"; }
            case ARMEE -> { kit(p); place(p, 0, -34, 0); group(lv, set.allies, true, -28); group(lv, set.count, false, 28); hint = "Blau gehört zu dir, Rot ist der Feind"; }
            case WELLEN -> { kit(p); wave(lv, p); }
            case ZIEL -> { kit(p); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, -1, 4, false, false)); Bot b = spawn(lv, 0, -14, false, false, set.gear); b.e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, -1, 20, false, false)); until = now + 60_000; hint = "Triff ihn so oft du kannst"; }
            case PERLEN -> { safe(p); give(p, new ItemStack(Items.ENDER_PEARL, 16)); goal = 10; next = 5; platform(lv, p); hint = "Lande mit einer Perle auf dem Goldfeld"; }
            case BOGEN -> { safe(p); ItemStack b = new ItemStack(Items.BOW); ench(lv, b, Enchantments.INFINITY, 1); give(p, b); p.getInventory().setItem(9, new ItemStack(Items.ARROW, 64)); until = now + (warm > 0 ? 30_000 : 60_000); hint = "Mitte der Zielscheibe gibt am meisten Punkte"; scheibe(lv); }
            case SCHILD -> { safe(p); p.getInventory().setItem(0, new ItemStack(Items.WOODEN_SWORD)); p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD)); spawn(lv, 0, -21.5, false, false, set.gear); goal = warm > 0 ? 8 : 15; next = 60; hint = "Heb den Schild erst, wenn er ausholt"; }
            case CRYSTAL -> { safe(p); p.getInventory().setItem(0, new ItemStack(Items.NETHERITE_SWORD)); p.getInventory().setItem(1, new ItemStack(Items.OBSIDIAN, 64)); p.getInventory().setItem(2, new ItemStack(Items.END_CRYSTAL, 64)); { ItemStack[] q = Loadout.preset(Loadout.Kit.CRYSTAL, p.registryAccess()); for (int i = 36; i < 40; i++) p.getInventory().setItem(i, q[i]); } for (BlockPos q : BlockPos.betweenClosed(-3, FLOOR, -23, 3, FLOOR, -17)) lv.setBlock(q, Blocks.OBSIDIAN.defaultBlockState(), 2); Bot b = spawn(lv, 0, -19, false, false, 3); b.e.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, -1, 4, false, false)); goal = 10; hint = "Crystal auf den Obsidian setzen und zerschlagen"; }
            case WARM -> { warm = 1; stage(lv, p, Mode.BOGEN); return; }
        }
        p.inventoryMenu.broadcastChanges();
    }
    private static void safe(ServerPlayer p) { p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, -1, 4, false, false)); p.addEffect(new MobEffectInstance(MobEffects.SATURATION, -1, 0, false, false)); }
    private static void wave(ServerLevel lv, ServerPlayer p) { wave++; foesAll = 0; for (Bot b : bots) b.e.discard(); bots.clear(); if (wave > 1) { List<Entity> l = new ArrayList<>(); for (Entity e : lv.getAllEntities()) if (e instanceof AbstractArrow || e instanceof EndCrystal) l.add(e); l.forEach(Entity::discard); repair(lv, p); } int n = Math.min(100, 1 + wave * 2), g = Math.min(3, (wave - 1) / 3); set.gear = g; group(lv, n, false, 18); if (wave > 1) { p.heal(20); give(p, new ItemStack(Items.GOLDEN_APPLE, 3)); } hint = "Welle " + wave + ": " + n + " Gegner in " + GEAR[g]; lv.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.MASTER, 64, 1); }
    private static void finish(boolean win, String text) { if (done) return; done = true; hint = text; running = false; next = 45; String say = text; Minecraft.getInstance().execute(() -> Alerts.show(say, win ? 0x7BE38B : 0xFF6B6B, 2200)); long e = System.currentTimeMillis(); View v = new View(warm > 0 ? Mode.WARM : mode, text, foes(), foesAll, allies(), alliesAll, score, wave, start, e, text, true, win, kills, hits, taken); view = v; }
    private static int foes() { int n = 0; for (Bot b : bots) if (!b.ally && b.e.isAlive()) n++; return n; } private static int allies() { int n = 0; for (Bot b : bots) if (b.ally && b.e.isAlive()) n++; return n; }
    private static void show(boolean over, boolean win) { if (!done) view = new View(warm > 0 ? Mode.WARM : mode, set.mode.title, foes(), foesAll, allies(), alliesAll, score, wave, start, until, hint, over, win, kills, hits, taken); }

    private static void tick(MinecraftServer sv) {
        ServerLevel lv = sv.overworld(); if (sv.getPlayerList().getPlayers().isEmpty()) return; ServerPlayer p = sv.getPlayerList().getPlayers().get(0); long t = sv.getTickCount(); if (done) { if (next-- == 0) { for (Bot b : bots) b.e.discard(); bots.clear(); mode = null; p.removeAllEffects(); lobby(sv); back = true; } else for (Bot b : bots) { b.e.zza = b.e.xxa = 0; } return; }
        // Erst loslegen, wenn die ganze Arena wach ist, sonst stehen weit entfernte Bots still
        if (load > 0) { load--; boolean ready = true; for (int x = -20; x <= 20 && ready; x += 20) for (int z = -40; z <= 40; z += 20) if (!lv.isPositionEntityTicking(new BlockPos(x, FLOOR + 1, z))) { ready = false; break; } if (!ready && load > 0) { long q = System.currentTimeMillis(); if (until > 0) until += q - start; start = q; if (t % 5 == 0) { String h = hint; hint = "Arena wird geladen …"; show(false, false); hint = h; } return; } load = 0; }
        if (t % 20 == 0) { List<Entity> old = new ArrayList<>(); for (Entity e : lv.getAllEntities()) if (e instanceof Mannequin && bot(e) == null) old.add(e); old.forEach(Entity::discard); } // Übrige aus einer alten Runde
        bots.removeIf(b -> b.e.isRemoved()); if (mode.fight() || mode == Mode.ZIEL) for (int i = 0, n = bots.size(); i < n; i++) { Bot b = bots.get(t % 2 == 0 ? i : n - 1 - i); if (b.e.isAlive()) think(lv, p, b, t); } /* abwechselnd, damit kein Team immer zuerst schlägt */ long now = System.currentTimeMillis();
        switch (mode) {
            case BOTS, ARMEE -> { if (foes() == 0) finish(true, mode == Mode.BOTS ? "Alle Bots besiegt!" : "Deine Armee hat gewonnen!"); }
            case WELLEN -> { if (foes() == 0) { if (next > 100) next = 100; if (next-- == 100) { hint = "Geschafft! Gleich wird repariert, komm nach oben"; lv.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, .6f, 1); } if (next <= 0) { next = 100; score = wave; wave(lv, p); } } else next = 100; }
            case ZIEL -> { score = hits; if (now > until) { if (warm > 0) { finish(true, "Aufwärmen fertig, viel Erfolg!"); return; } finish(true, hits + " Treffer in 60 Sekunden"); } }
            case PERLEN -> perle(lv, p); case BOGEN -> bogen(lv, p, now); case SCHILD -> schild(lv, p); case CRYSTAL -> crystal(lv, p, now); default -> {} }
        if (t % 5 == 0) show(false, false); if (p.getY() < -70 || Math.hypot(p.getX(), p.getZ()) > RADIUS + 1) place(p, 0, -24, 0); if (p.getFoodData().getFoodLevel() < 18 && !mode.fight()) p.getFoodData().setFoodLevel(20);
    }
    /** Ein Bot: Gegner suchen, hinlaufen, seitlich ausweichen und im richtigen Abstand schlagen. */
    private static void think(ServerLevel lv, ServerPlayer p, Bot b, long t) {
        var e = b.e; if (b.goal == null || !b.goal.isAlive() || (t + e.getId()) % 15 == 0) { LivingEntity best = null; double d = 1e9; if (!b.ally && (mode != Mode.ARMEE || e.distanceToSqr(p) < 600) && p.isAlive()) { best = p; d = e.distanceToSqr(p) * (mode == Mode.ARMEE ? 1.5 : 1); } if (mode == Mode.ARMEE) for (Bot o : bots) if (o.ally != b.ally && o.e.isAlive()) { double q = e.distanceToSqr(o.e); if (q < d) { d = q; best = o.e; } } b.goal = best; }
        LivingEntity g = b.goal; if (b.cool > 0) b.cool--; if (g == null) { e.zza = e.xxa = 0; return; } double dx = g.getX() - e.getX(), dz = g.getZ() - e.getZ(), dist = Math.sqrt(dx * dx + dz * dz); float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(g.getEyeY() - .3 - e.getEyeY(), Math.max(.5, dist))); e.setYRot(yaw); e.setYHeadRot(yaw); e.setYBodyRot(yaw); e.setXRot(pitch);
        int l = set.level; if (--b.turn < 0) { b.turn = 10 + rnd.nextInt(25); b.side = rnd.nextInt(3) - 1; } float speed = new float[]{.085f, .105f, .125f, .13f}[l];
        if (mode == Mode.ZIEL) { double out = Math.hypot(e.getX(), e.getZ()); e.setSpeed(.13f); e.xxa = b.side == 0 ? 1 : b.side; e.zza = out > 30 ? 1 : dist < 5 ? -1 : dist > 12 ? 1 : .2f; e.setJumping(rnd.nextInt(18) == 0); return; }
        boolean shield = e.getOffhandItem().is(Items.SHIELD) && l >= 2 && !b.archer; if (b.guard > 0) { b.guard--; if (b.guard == 0) { e.stopUsingItem(); b.cool = Math.max(b.cool, 6); } } else if (shield && dist < 4.5 && b.cool > 6 && rnd.nextInt(l == 3 ? 14 : 30) == 0) { b.guard = 10 + rnd.nextInt(14); e.startUsingItem(InteractionHand.OFF_HAND); }
        if (l >= 2 && mode != Mode.ARMEE && b.eat == 0 && e.getHealth() < 8) { b.eat = 32; } if (b.eat > 0 && --b.eat == 1) { e.heal(8); e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 0)); lv.playSound(null, e.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.HOSTILE, 1, 1); b.eat = -200; } if (b.eat < 0) b.eat++;
        if (b.archer) { e.setSpeed(speed * .8f); e.zza = dist > 26 ? 1 : dist < 9 ? -1 : 0; e.xxa = b.side * .6f; if (dist < 34 && b.cool <= 0 && e.hasLineOfSight(g)) { Arrow a = new Arrow(lv, e, new ItemStack(Items.ARROW), e.getMainHandItem()); double up = g.getY(.5) - a.getY(); a.shoot(dx, up + dist * .17, dz, 1.9f, new float[]{14, 9, 5, 2.5f}[l]); a.pickup = AbstractArrow.Pickup.DISALLOWED; lv.addFreshEntity(a); lv.playSound(null, e.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, .8f, 1); e.swing(InteractionHand.MAIN_HAND, true); b.cool = new int[]{70, 50, 38, 30}[l] + rnd.nextInt(15); } return; }
        double reach = 2.2 + .25 * l; e.setSpeed(b.guard > 0 || b.eat > 0 ? speed * .35f : speed); e.zza = dist > reach ? 1 : dist < 1.4 ? -.6f : .1f; e.xxa = dist < 7 ? b.side * (l == 0 ? .3f : .8f) : 0; e.setJumping(e.horizontalCollision || l >= 2 && dist < reach + .8 && b.cool < 4 && rnd.nextInt(4) == 0);
        if (dist <= reach + .4 && Math.abs(g.getY() - e.getY()) < 2.2 && b.cool <= 0 && b.guard <= 0 && b.eat <= 0) { b.cool = new int[]{28, 19, 14, 12}[l] + rnd.nextInt(l == 3 ? 3 : 8); e.swing(InteractionHand.MAIN_HAND, true); if (rnd.nextInt(100) < new int[]{55, 75, 90, 97}[l]) { float dmg = new float[]{5, 7, 9, 11}[set.gear] * new float[]{.6f, .85f, 1.05f, 1.2f}[l]; boolean crit = !e.onGround() && e.getDeltaMovement().y < 0 && l >= 2; if (crit) dmg *= 1.5f; if (g.hurtServer(lv, lv.damageSources().mobAttack(e), dmg)) { g.knockback(.25 + .1 * l, -dx, -dz); lv.playSound(null, g.blockPosition(), crit ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, .7f, 1); } } }
    }

    // ---- Übungen ----
    private static void platform(ServerLevel lv, ServerPlayer p) { wipe(lv); double a = Math.toRadians(-50 + rnd.nextInt(101)), d = 14 + stage * 2.4; int y = FLOOR + 4 + rnd.nextInt(4 + stage), x = (int) Math.round(Math.sin(a) * d), z = -24 + (int) Math.round(Math.cos(a) * d); target = new BlockPos(x, y, z); int r = stage < 4 ? 2 : 1; for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k++) lv.setBlock(target.offset(i, 0, k), (i == 0 && k == 0 ? Blocks.EMERALD_BLOCK : Blocks.GOLD_BLOCK).defaultBlockState(), 2); }
    private static void perle(ServerLevel lv, ServerPlayer p) { BlockState on = lv.getBlockState(p.getOnPos()); if (next > 0) { next--; return; } if (p.onGround() && (on.is(Blocks.GOLD_BLOCK) || on.is(Blocks.EMERALD_BLOCK))) { score++; stage++; lv.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, .7f, 1.3f); p.getInventory().setItem(0, new ItemStack(Items.ENDER_PEARL, 16)); if (score >= goal) { wipe(lv); place(p, 0, -24, 0); finish(true, "10 Felder in " + sec() + " Sekunden"); return; } place(p, 0, -24, 0); next = 10; platform(lv, p); } else if (p.getInventory().countItem(Items.ENDER_PEARL) < 4) p.getInventory().setItem(0, new ItemStack(Items.ENDER_PEARL, 16)); }
    private static void scheibe(ServerLevel lv) { wipe(lv); double a = Math.toRadians(-45 + rnd.nextInt(91)), d = 14 + rnd.nextInt(26); target = new BlockPos((int) Math.round(Math.sin(a) * d), FLOOR + 2 + rnd.nextInt(8), -24 + (int) Math.round(Math.cos(a) * d)); lv.setBlock(target, Blocks.TARGET.defaultBlockState(), 2); }
    private static void bogen(ServerLevel lv, ServerPlayer p, long now) {
        if (target != null) { BlockState s = lv.getBlockState(target); if (s.is(Blocks.TARGET) && s.getValue(BlockStateProperties.POWER) > 0) { score += s.getValue(BlockStateProperties.POWER); hits++; lv.playSound(null, p.blockPosition(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.MASTER, 1, 1); for (AbstractArrow a : lv.getEntitiesOfClass(AbstractArrow.class, new AABB(target).inflate(2))) a.discard(); scheibe(lv); } } if (now > until) { wipe(lv); if (warm > 0) { warm = 2; stage(lv, p, Mode.SCHILD); return; } finish(true, hits + " Treffer, " + score + " Punkte"); }
    }
    private static void schild(ServerLevel lv, ServerPlayer p) {
        if (p.isBlocking() && shieldUp == 0) shieldUp = lv.getGameTime(); if (!p.isBlocking()) shieldUp = 0; if (bots.isEmpty()) return; var e = bots.get(0).e; place(e, 0, -21.5, 180); if (Math.abs(p.getX()) > 1.5 || Math.abs(p.getZ() + 24) > 1.5) place(p, 0, -24, 0); next--; if (next == 10) { e.setPose(Pose.CROUCHING); lv.playSound(null, e.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, .6f, .6f); }
        if (next > 0) return; e.setPose(Pose.STANDING); e.swing(InteractionHand.MAIN_HAND, true); stage++; boolean good = p.isBlocking() && shieldUp > 0 && lv.getGameTime() - shieldUp <= 22; if (good) { score++; hint = "Perfekt geblockt!"; lv.playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.MASTER, 1, 1); } else if (p.isBlocking()) { hint = "Zu früh oben. Erst wenn er ausholt!"; lv.playSound(null, p.blockPosition(), SoundEvents.SHIELD_BREAK.value(), SoundSource.MASTER, .7f, 1); } else { hint = "Getroffen! Schneller hoch mit dem Schild"; taken++; lv.playSound(null, p.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.MASTER, 1, 1); }
        next = 35 + rnd.nextInt(45); if (stage >= goal) { if (warm > 0) { warm = 3; hits = 0; stage(lv, p, Mode.ZIEL); until = System.currentTimeMillis() + 30_000; return; } finish(true, score + " von " + goal + " perfekt geblockt"); }
    }
    private static void crystal(ServerLevel lv, ServerPlayer p, long now) {
        Set<Integer> cur = new HashSet<>(); for (EndCrystal c : lv.getEntitiesOfClass(EndCrystal.class, new AABB(-RADIUS, FLOOR - 2, -RADIUS, RADIUS, FLOOR + 40, RADIUS))) cur.add(c.getId()); if (stage == 0 && !cur.isEmpty()) { stage = 1; start = now; } for (int i : crystals) if (!cur.contains(i) && score < goal) score++; crystals.clear(); crystals.addAll(cur); if (p.getInventory().countItem(Items.END_CRYSTAL) < 32) p.getInventory().setItem(2, new ItemStack(Items.END_CRYSTAL, 64)); if (score >= goal) { for (Entity c : lv.getEntitiesOfClass(EndCrystal.class, new AABB(p.blockPosition()).inflate(60))) c.discard(); finish(true, "10 Crystals in " + sec() + " Sekunden"); }
    }
    private static String sec() { return String.format(Locale.GERMANY, "%.1f", (System.currentTimeMillis() - start) / 1000f); }

    // ---- Figuren und Ausrüstung ----
    private static void teams(MinecraftServer sv) { var sb = sv.getScoreboard(); for (String n : List.of("pvpmod_blau", "pvpmod_rot")) { var t = sb.getPlayerTeam(n); if (t == null) t = sb.addPlayerTeam(n); t.setColor(n.endsWith("blau") ? net.minecraft.ChatFormatting.AQUA : net.minecraft.ChatFormatting.RED); t.setCollisionRule(net.minecraft.world.scores.Team.CollisionRule.ALWAYS); } }
    private static void group(ServerLevel lv, int n, boolean ally, double z) { int w = Math.max(1, Math.min(20, (int) Math.ceil(Math.sqrt(n * 2.5)))); for (int i = 0; i < n; i++) { int c = i % w, r = i / w, in = Math.min(w, n - r * w); double x = (c - (in - 1) / 2.0) * 1.9, q = z + (ally ? -1 : 1) * r * 1.9; if (Math.hypot(x, q) > RADIUS - 4) q = z - (ally ? -1 : 1) * (r + 1) * 1.1; spawn(lv, x, q, ally, set.mode == Mode.ARMEE && i % 5 == 4, Math.max(ally ? 2 : 0, set.gear)); } if (ally) alliesAll += n; else foesAll += n; }
    private static Bot spawn(ServerLevel lv, double x, double z, boolean ally, boolean archer, int gear) {
        Mannequin e = (Mannequin) EntityType.MANNEQUIN.create(lv, EntitySpawnReason.COMMAND); place(e, x, z, ally ? 0 : 180); e.setHideDescription(true); Item[][] a = {{Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS, Items.STONE_SWORD}, {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_SWORD}, {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD}, {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_SWORD}}; EquipmentSlot[] s = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        for (int i = 0; i < 5; i++) e.setItemSlot(s[i], new ItemStack(a[gear][i])); if (set.mode == Mode.ARMEE) { ItemStack h = new ItemStack(Items.LEATHER_HELMET); h.set(DataComponents.DYED_COLOR, new DyedItemColor(ally ? 0x2F6BFF : 0xE02A2A)); e.setItemSlot(EquipmentSlot.HEAD, h); } if (archer) e.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW)); else if (gear >= 1) e.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        lv.addFreshEntity(e); lv.getServer().getScoreboard().addPlayerToTeam(e.getScoreboardName(), lv.getServer().getScoreboard().getPlayerTeam(ally ? "pvpmod_blau" : "pvpmod_rot")); Bot b = new Bot(); b.e = e; b.ally = ally; b.archer = archer; b.cool = 20 + rnd.nextInt(30); bots.add(b); return b;
    }
    private static void place(Entity e, double x, double z, float yaw) { if (e instanceof ServerPlayer p) { p.teleportTo(p.level(), x + .5, Y, z + .5, Set.of(), yaw, 0, true); p.setDeltaMovement(Vec3.ZERO); return; } e.snapTo(x + .5, Y, z + .5, yaw, 0); e.setYHeadRot(yaw); e.setYBodyRot(yaw); }
    private static void give(ServerPlayer p, ItemStack s) { p.getInventory().add(s); }
    private static void ench(ServerLevel lv, ItemStack s, ResourceKey<Enchantment> k, int l) { s.enchant(lv.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(k), l); }
    private static void kit(ServerPlayer p) { Loadout.wear(p, Loadout.get(Loadout.pick(), p.registryAccess())); p.getInventory().setSelectedSlot(0); ItemStack[] e = Loadout.ender(Loadout.pick(), p.registryAccess()); for (int i = 0; i < 27; i++) p.getEnderChestInventory().setItem(i, e[i + 9].copy()); }

    // ---- Bauen ----
    private static void wipe(ServerLevel lv) { if (target == null) return; for (BlockPos q : BlockPos.betweenClosed(target.offset(-2, 0, -2), target.offset(2, 0, 2))) { var s = lv.getBlockState(q); if (s.is(Blocks.GOLD_BLOCK) || s.is(Blocks.EMERALD_BLOCK) || s.is(Blocks.TARGET)) lv.setBlock(q, Blocks.AIR.defaultBlockState(), 2); } target = null; }
    /** Räumt Figuren, Pfeile, Crystals und gesetzte Blöcke weg. */
    private static void clean(ServerLevel lv) { wipe(lv); for (Bot b : bots) b.e.discard(); bots.clear(); List<Entity> l = new ArrayList<>(); for (Entity e : lv.getAllEntities()) if (e instanceof Mannequin || e instanceof AbstractArrow || e instanceof EndCrystal || e instanceof ItemEntity || e instanceof ExperienceOrb) l.add(e); l.forEach(Entity::discard); repair(lv, null); }
    /** Oben Gras, darunter Erde, dann Stein. Löcher werden vor jeder Runde geflickt. */
    private static BlockState ground(int y) { return (y == FLOOR ? Blocks.GRASS_BLOCK : y > FLOOR - 5 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(); }
    private static final int R = RADIUS + 9, LOW = -63, TOP = FLOOR + 34; static int fixed;
    /** So soll jeder Block im Stadion aussehen. */
    private static BlockState plan(int x, int y, int z, double d) {
        if (y == LOW) return (x == 0 && z == 0 ? Blocks.LODESTONE : Blocks.DIRT).defaultBlockState(); int k = y - FLOOR; if (d < RADIUS - .5) return k > 0 ? Blocks.AIR.defaultBlockState() : ground(y); boolean ring = d < RADIUS + .5; int h = ring ? 5 : Math.min(12, 5 + (int) ((d - RADIUS) * .9));
        return (k < h ? ring ? Blocks.OBSIDIAN : k < 0 ? Blocks.STONE : Blocks.CRYING_OBSIDIAN : k == h ? !ring && (x + z & 7) == 0 ? Blocks.SEA_LANTERN : Blocks.REINFORCED_DEEPSLATE : ring ? Blocks.BARRIER : Blocks.AIR).defaultBlockState();
    }
    /** Repariert das ganze Stadion. Hingestellte Shulker und Ender-Truhen kommen mit Inhalt zurück zum Spieler. */
    private static void repair(ServerLevel lv, ServerPlayer p) {
        var m = new BlockPos.MutableBlockPos(); fixed = 0; List<ItemStack> back = new ArrayList<>(); for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) { double d = Math.hypot(x, z); if (d > R) continue; for (int y = LOW; y <= TOP; y++) { BlockState want = plan(x, y, z, d), is = lv.getBlockState(m.set(x, y, z)); if (is == want || want.isAir() && is.isAir()) continue; if (p != null && is.is(net.minecraft.tags.BlockTags.SHULKER_BOXES)) back.addAll(Block.getDrops(is, lv, m.immutable(), lv.getBlockEntity(m))); else if (p != null && is.is(Blocks.ENDER_CHEST)) back.add(new ItemStack(Items.ENDER_CHEST)); lv.setBlock(m, want, 2 | 256); fixed++; } }
        if (p == null) return; for (ItemStack q : back) if (!p.getInventory().add(q)) p.drop(q, false); if (p.getY() < FLOOR + 1) p.teleportTo(lv, p.getX(), FLOOR + 1, p.getZ(), Set.of(), p.getYRot(), p.getXRot(), true);
    }
    /** Rundes Stadion mit Wiese; die Ränge halten auch Crystals aus. Baut die alte Arena aus Obsidian um. */
    private static void build(ServerLevel lv) {
        repair(lv, null); var wall = Blocks.BARRIER.defaultBlockState(); var m = new BlockPos.MutableBlockPos();
        // Lobby: kleine Wiese mit Blick ins Stadion
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) { double d = Math.hypot(x, z); if (d > 10) continue; int dep = 1 + (int) ((10 - d) * .7); for (int k = 0; k <= dep; k++) lv.setBlock(m.set(LX + x, LY - k, LZ + z), (k == 0 ? x == 0 && z < 0 || Math.abs(z) < 1 && Math.abs(x) < 7 ? Blocks.POLISHED_ANDESITE : Blocks.GRASS_BLOCK : k < 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), 2); if (d > 9) for (int k = 1; k < 5; k++) lv.setBlock(m.set(LX + x, LY + k, LZ + z), k == 1 ? Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true) : wall, 2); }
        for (int[] q : new int[][]{{-6, -5}, {6, -5}, {-6, 5}, {6, 5}}) { for (int k = 1; k < 4; k++) lv.setBlock(m.set(LX + q[0], LY + k, LZ + q[1]), Blocks.OAK_FENCE.defaultBlockState(), 2); lv.setBlock(m.set(LX + q[0], LY + 4, LZ + q[1]), Blocks.LANTERN.defaultBlockState(), 2); }
        lv.setBlock(new BlockPos(0, -63, 0), Blocks.LODESTONE.defaultBlockState(), 2);
    }
}
