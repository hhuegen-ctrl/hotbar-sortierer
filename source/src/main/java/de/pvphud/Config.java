package de.pvphud;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
public class Config {
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("pvp-mod");
    public boolean hud = true, fps = true, coords = true, armor = true, hands = true, effects = true, friendApples = true, friendFx = true, friendMarks = true;
    public boolean ping = false, facing = false, clock = false, warn = true, hideParticles = true;
    public boolean totemWarn = true, cooldowns = true, effectSound = true, deathPoint = true, pings = true, helpAlarm = true, friendWaypoints = true, shareNew = true, autoUpdate = true;
    /** Herzen als Zahl über der Hotbar: 0 aus, 1 klein, 2 groß */
    public int hearts = 2;
    /** Roter Bildschirm unter so vielen Herzen, 0 = aus. */
    public int redBelow = 4;
    /** Farbe der Mod und zugeklappte Untergruppen im Menü. */
    public int theme = 0, color = -1, design = 1, music = 1, volume = 40; public boolean anim = true, musicGame = false; public int gameVolume = 20, breakMin = 0; public int camSpeed = 1; public boolean trades = true, map = true, mapTurn = false, combo = true, cape = false, friendCapes = true, hotbar = true, camNight = false; public int mapZoom = 2, comboBest = 0, rank = 0; public float cpsBest = 0; public Layout mapPos = mapDefault(); static Layout mapDefault() { return new Layout(0, 0); }
    public boolean killFx = true, titleLook = true, chestGlow = true, goTimer = true; public int[] tones = {0, 0, 0, 5}, hand = {100, 100, 100, 100}; public int toneVolume = 60, invWarn = 2, goSec = 5; public boolean clicks = true, chests = true, duelAuto = true, structFind = false, cross = false; public String crossPix = Cross.preset(1, '0'); public int crossSize = 2, ownFx = 5, ownTrack = 4; public int[] own = {165, 75, 265, 60, 250, 70}; public Set<String> structs = new TreeSet<>(Set.of("VILLAGE")); public boolean duck = true, media = false, playtime = false, friendChat = true; public Set<String> closed = new TreeSet<>();
    public Layout hudPos = new Layout(0, 0), fxPos = new Layout(1, 0), friendPos = friendDefault();
    static Layout friendDefault() { Layout l = new Layout(0, .72f); l.scale = .7f; return l; }
    public boolean friends = true, shareCoords = true;
    /** Kampf und Training. */
    public boolean foeNotes = true, fightReport = true, armorHint = true; public int weekGoal = 0, arenaKit = Loadout.OWN, arenaMap = 0, arenaSize = 2, arenaSky = 0; public boolean arenaFans = true;
    /** Warnungen, Kampf-Modus, eigenes SMP und Minimap. */
    public Map<String, Integer> warnTones = new TreeMap<>(); public boolean warnBlink = false, deathTimer = true, mapRound = true; public int focus = 0; public String mySmp = "Mein SMP", myIp = ""; public List<String> checks = new ArrayList<>();
    /** Aussehen der Menüs. */
    public boolean byTime, byServer, light, blind, square, mouseStars, backImage, loadTips = true, slides, invLook; public int fall = 0, menuSize = 1, cursor = 0; public String titleText = ""; public Map<String, Integer> serverLook = new TreeMap<>(), serverBoost = new TreeMap<>();
    /** Figur. */
    public Deco.Set deco = new Deco.Set(); public boolean friendDeco = true, secret;
    /** Aufnahme und Baupläne. */
    public int recFps = 60, recSize = 1; public boolean recHud = true, recMask = true, recChat = true; public Set<String> planServers = new TreeSet<>(), planFav = new TreeSet<>();
    /** Praktisches. */
    public int[] wheel = {0, 1, 2, 3, 4, 5, 6, 7}; public boolean pad, english, robot = true, introSeen, daily = true;
    /** Leistung und Bedienung. */
    public boolean mem, fewMobs, idleFps, modWarn = true, perServerBoost, simple, heat = true; public int fewBoom = 0; public long crashSeen = 0; public List<String> recent = new ArrayList<>(), favs = new ArrayList<>();
    /** Musik und Ton: Playlist 0 alle, 1 Kampf, 2 Bauen, 3 Farmen; Regen in %; Lautstärke-Profil 0 eigene, 1 PvP, 2 Farmen, 3 Nacht. */
    public int playlist = 0, rain = 0, profile = 0, drumBest = 0; public boolean songTitle = true, fade = true, waves = true; public Map<String, Double> volumes = new TreeMap<>();
    public boolean mcClock = true; public String seenNews = ""; public long dayLimit = 0;
    /** Reichweite in Blöcken für Base, Struktur, Trap. 0 = immer sichtbar. */
    public int[] ranges = {0, 0, 150};
    public int lastCat = 0;
    public boolean waypoints = true, throughWalls = true, labels = true;
    /** 0 aus, 1 normal, 2 max */
    public int boost = 1;
    /** Eigene Knöpfe für DonutSMP und HugoSMP. */
    public Map<String, Smp.Knobs> smp = new TreeMap<>();
    public Set<String> droneServers = new TreeSet<>(), camServers = new TreeSet<>();
    /** Kamera-Fenster: x, y, Breite, Höhe. */
    public int[] camBox = {Integer.MIN_VALUE, 0, 960, 600};
    private static Config inst;
    public static Config get() {
        if (inst == null) { inst = read(DIR.resolve("einstellungen.json"), Config.class); if (inst == null) inst = new Config(); if (inst.droneServers == null) inst.droneServers = new TreeSet<>(); if (inst.camServers == null) inst.camServers = new TreeSet<>(); }
        if (inst.hudPos == null) inst.hudPos = new Layout(0, 0); if (inst.fxPos == null) inst.fxPos = new Layout(1, 0);
        if (inst.friendPos == null) inst.friendPos = friendDefault(); if (inst.ranges == null || inst.ranges.length != 3) inst.ranges = new int[]{0, 0, 150}; inst.lastCat = Math.max(0, Math.min(2, inst.lastCat));
        if (inst.smp == null) inst.smp = new TreeMap<>(); inst.smp.values().removeIf(Objects::isNull); for (Smp.Knobs k : inst.smp.values()) { if (k.homes == null) k.homes = new ArrayList<>(); if (k.own == null) k.own = new ArrayList<>(); if (k.notes == null) k.notes = new TreeMap<>(); k.notes.values().removeIf(x -> x == null); for (Smp.Note x : k.notes.values()) x.text = FriendEvent.text(x.text, 60); k.homes.removeIf(x -> x == null || !x.matches("[A-Za-z0-9_-]{1,20}")); k.own.removeIf(x -> x == null || Smp.check(x) != null); }
        inst.fall = Math.max(0, Math.min(2, inst.fall)); inst.menuSize = Math.max(0, Math.min(2, inst.menuSize)); inst.cursor = Math.max(0, Math.min(3, inst.cursor)); inst.fewBoom = Math.max(0, Math.min(2, inst.fewBoom)); inst.titleText = FriendEvent.text(inst.titleText, 40); if (inst.serverLook == null) inst.serverLook = new TreeMap<>(); inst.serverLook.values().removeIf(x -> x == null || x < 0 || x >= Look.ALL.length); if (inst.serverBoost == null) inst.serverBoost = new TreeMap<>(); inst.serverBoost.values().removeIf(x -> x == null || x < 0 || x > 3); if (inst.recent == null) inst.recent = new ArrayList<>(); if (inst.favs == null) inst.favs = new ArrayList<>();
        if (inst.recFps != 30) inst.recFps = 60; inst.recSize = Math.max(0, Math.min(2, inst.recSize)); if (inst.planServers == null) inst.planServers = new TreeSet<>(); if (inst.planFav == null) inst.planFav = new TreeSet<>();
        if (!Cross.valid(inst.crossPix)) inst.crossPix = Cross.preset(1, '0'); inst.crossSize = Math.max(0, Math.min(Cross.SIZES.length - 1, inst.crossSize)); inst.ownFx = Math.max(0, Math.min(OwnScreen.FX.length - 1, inst.ownFx)); inst.ownTrack = Math.max(0, Math.min(Music.TRACKS.length - 1, inst.ownTrack)); if (inst.own == null || inst.own.length != 6) inst.own = new Config().own; for (int i = 0; i < 6; i++) inst.own[i] = Math.max(0, Math.min(i % 2 == 0 ? 359 : 100, inst.own[i])); Look.rebuild(inst);
        if (inst.tones == null) inst.tones = new int[]{0, 0, 0, 5}; if (inst.tones.length != 4) { int[] q = {0, 0, 0, 5}; System.arraycopy(inst.tones, 0, q, 0, Math.min(3, inst.tones.length)); inst.tones = q; } inst.arenaMap = Math.max(-1, Math.min(Maps.M.values().length - 1, inst.arenaMap)); inst.arenaSize = Math.max(0, Math.min(3, inst.arenaSize)); inst.arenaSky = Math.max(0, Math.min(3, inst.arenaSky)); if (inst.warnTones == null) inst.warnTones = new TreeMap<>(); inst.warnTones.values().removeIf(x -> x == null || x < -1 || x >= Warn.TONES.length); inst.focus = Math.max(0, Math.min(2, inst.focus)); if (inst.mySmp == null || inst.mySmp.isBlank()) inst.mySmp = "Mein SMP"; if (inst.myIp == null) inst.myIp = ""; if (inst.checks == null) inst.checks = new ArrayList<>(); inst.checks.removeIf(Objects::isNull); if (inst.volumes == null) inst.volumes = new TreeMap<>(); inst.playlist = Math.max(0, Math.min(3, inst.playlist)); inst.rain = Math.max(0, Math.min(100, inst.rain)); inst.profile = Math.max(0, Math.min(3, inst.profile)); inst.weekGoal = Math.max(0, inst.weekGoal); inst.dayLimit = Math.max(0, inst.dayLimit); if (inst.seenNews == null) inst.seenNews = ""; for (int i = 0; i < 4; i++) inst.tones[i] = Math.max(0, Math.min(Tones.OWN, inst.tones[i])); if (inst.hand == null || inst.hand.length != 4) inst.hand = new int[]{100, 100, 100, 100}; for (int i = 0; i < 4; i++) inst.hand[i] = Math.max(Hands.MIN, Math.min(Hands.MAX, inst.hand[i])); inst.toneVolume = Math.max(0, Math.min(100, inst.toneVolume)); inst.invWarn = Math.max(0, Math.min(9, inst.invWarn)); inst.goSec = Math.max(3, Math.min(10, inst.goSec));
        inst.camSpeed = Math.max(0, Math.min(2, inst.camSpeed)); if (inst.mapPos == null) inst.mapPos = mapDefault(); inst.mapZoom = Math.max(0, Math.min(MiniMap.ZOOM.length - 1, inst.mapZoom)); if (!(inst.cpsBest >= 0 && inst.cpsBest < 200)) inst.cpsBest = 0;
        if (inst.camBox == null || inst.camBox.length != 4) inst.camBox = new Config().camBox; inst.camBox[2] = Math.max(320, Math.min(8000, inst.camBox[2])); inst.camBox[3] = Math.max(200, Math.min(8000, inst.camBox[3]));
        if (inst.structs == null) inst.structs = new TreeSet<>();
        if (inst.closed == null) inst.closed = new TreeSet<>(); if (inst.theme > 0 && inst.color < 0) inst.color = inst.theme; inst.theme = 0; inst.color = Math.max(-1, Math.min(Draw.THEMES.length - 1, inst.color)); inst.design = Math.max(0, Math.min(Look.ALL.length - 1, inst.design)); inst.music = Math.max(0, Math.min(Music.NAMES.length - 1, inst.music)); inst.volume = Math.max(0, Math.min(100, inst.volume)); inst.gameVolume = Math.max(0, Math.min(100, inst.gameVolume));
        inst.redBelow = Math.max(0, Math.min(8, inst.redBelow));
        inst.hearts = Math.max(0, Math.min(2, inst.hearts)); inst.boost = Math.max(0, Math.min(3, inst.boost));
        return inst;
    }
    public static void save() { write(DIR.resolve("einstellungen.json"), get()); }
    static <T> T read(Path p, Class<T> c) {
        if (!Files.exists(p)) return null;
        try { return GSON.fromJson(Files.readString(p), c); }
        catch (IOException | JsonParseException e) {
            PvpMod.LOG.warn("Datei unlesbar, wird beiseitegelegt: {}", p, e);
            try { Files.move(p, p.resolveSibling(p.getFileName() + ".kaputt"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) {}
            return null;
        }
    }
    /** Nach dem Laden einer Sicherung nichts mehr überschreiben, bis Minecraft neu startet. */
    static boolean frozen;
    static void write(Path p, Object o) {
        if (frozen) return;
        try {
            Files.createDirectories(p.getParent());
            Path t = p.resolveSibling(p.getFileName() + ".tmp");
            Files.writeString(t, GSON.toJson(o));
            Files.move(t, p, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { PvpMod.LOG.error("Speichern fehlgeschlagen: {}", p, e); }
    }
}
