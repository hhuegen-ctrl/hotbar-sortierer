package de.pvphud;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.function.*;
/** Hauptmenü: links Obergruppen und Suche, rechts aufklappbare Untergruppen mit ihren Fähigkeiten. */
public class MenuScreen extends Panel {
    private static final int SIDE = 112, CARD = 28, HEAD = 18;
    enum Kind { TOGGLE, BUTTON, RANGE, KEY, COLOR, DESIGN }
    private record Entry(Kind kind, Item icon, String title, String desc, BooleanSupplier get, Consumer<Boolean> set, Supplier<String> button, Runnable run, int cat, KeyMapping key, boolean on) { Entry right(Consumer<Boolean> r) { return new Entry(kind, icon, title, desc, get, r, button, run, cat, key, on); } }
    private record Sub(String name, List<Entry> list) {}
    private record Group(String name, Item icon, String desc, List<Sub> subs) { Stream2 count() { int on = 0, all = 0; if (!name.equals("Server") && icon != Items.CAMPFIRE && !name.equals("Musik")) for (Sub s : subs) for (Entry e : s.list) if (e.kind == Kind.TOGGLE) { all++; if (e.get.getAsBoolean()) on++; } return new Stream2(on, all); } }
    private record Stream2(int on, int all) {}
    private record Row(int y, int h, String id, Sub sub, Entry e) {}
    private static final String ALLSW = "Alle Schalter", RECENT = "Zuletzt geändert", SIMPLE = "Einfacher Modus", FAVS = "★ Favoriten"; private static final String[] HINTS = {FAVS, "Zuletzt geändert", "Kit", "Kamera", "Design", "Freunde"};
    /** Vorschläge, solange die Suche leer ist. */
    private boolean hints() { return search != null && search.isFocused() && query.isBlank(); } private int hintAt(double x, double y) { if (!hintsOpen || x < px + 6 || x >= px + SIDE - 2 || y < py + 44 || y >= py + 44 + HINTS.length * 15) return -1; return (int) ((y - py - 44) / 15); } private boolean hintsOpen; private static final Set<String> EASY = Set.of("PvP-Anzeige", "Herzen-Zahl", "Roter Bildschirm", "Trank-Effekte", "Minimap", "Waypoints", "FPS-Boost", "Koordinaten", "Totem-Anzeige", "Treffer-Töne", "Selbst-Update", "Einfacher Modus", "Trainingswelt", "Alle Warnungen", "Skin-Editor", "Freunde");
    private static boolean special() { return Set.of(ALLSW, RECENT, SIMPLE, FAVS).contains(query); }
    static String test = ""; void jump(int y) { query = ""; search.setValue(""); target = scroll = y; layout(); scroll = target; }
    private void find(String s) { query = s; if (search != null) search.setValue(s); target = scroll = 0; reload(); }
    private static boolean fits(Entry e, String q, String s, String g) { Config c = Config.get(); if (q.equals(ALLSW.toLowerCase(Locale.ROOT))) return e.kind == Kind.TOGGLE; if (q.equals(RECENT.toLowerCase(Locale.ROOT))) return c.recent.contains(e.title); if (q.equals(FAVS.toLowerCase(Locale.ROOT))) return c.favs.contains(e.title); if (q.equals(SIMPLE.toLowerCase(Locale.ROOT))) return EASY.contains(e.title); return (e.title + " " + Eng.t(e.title) + " " + e.desc + " " + s + " " + g).toLowerCase(Locale.ROOT).contains(q); }
    static int open; private static String query = ""; private static final Map<Item, ItemStack> STACKS = new HashMap<>(); private final Map<String, Float> anim = new HashMap<>();
    private List<Group> groups = List.of(); private List<Row> rows = new ArrayList<>(); private int total; private float scroll, target; private long last = Util.getMillis(); private float dt; private EditBox search; private KeyMapping waiting; private long shown = Util.getMillis(); private float tab = open; private static float side; private float sideTarget = side; private int drag; private double grab;
    MenuScreen() { super(null, "PvP-Mod", 420, 290); if (Config.get().simple && query.isBlank()) query = SIMPLE; if (!test.isEmpty()) query = test; }
    private static Entry toggle(Item i, String t, String d, BooleanSupplier g, Consumer<Boolean> s, boolean on) { return new Entry(Kind.TOGGLE, i, t, d, g, s, null, null, -1, null, on); }
    private static Entry button(Item i, String t, String d, Supplier<String> b, Runnable r, boolean on) { return new Entry(Kind.BUTTON, i, t, d, null, null, b, r, -1, null, on); }
    /** Nur für Tests: was in der offenen Kategorie steht, und ein Druck darauf. */
    List<String> names() { List<String> l = new ArrayList<>(); for (Sub q : groups.get(open).subs) for (Entry e : q.list) if (e.on) l.add(e.title); return l; } void press(String n) { for (Sub q : groups.get(open).subs) for (Entry e : q.list) if (e.title.equals(n)) { e.run.run(); return; } throw new IllegalStateException(n); }
    private static Entry range(int cat, Item i) { return new Entry(Kind.RANGE, i, Waypoint.CATS[cat], "Sichtbar bis", null, null, null, null, cat, null, true); }
    private static Entry key(Item i, String t, String d, KeyMapping k) { return new Entry(Kind.KEY, i, t, d, null, null, null, null, -1, k, true); }
    private static Sub sub(String n, Entry... e) { return new Sub(n, List.of(e)); }
    static ItemStack stack(Item i) { return STACKS.computeIfAbsent(i, ItemStack::new); }
    private List<Group> build() {
        Config c = Config.get(); var trash = Perf.old(); var saved = Perf.backups(); boolean own = minecraft.hasSingleplayerServer(); String ip = Waypoints.serverIp();
        return List.<Group>of(
            new Group("PvP-Anzeige", Items.DIAMOND_SWORD, "Alles Wichtige im Kampf auf einen Blick", List.of(
                sub("Leben",
                    toggle(Items.DIAMOND_SWORD, "PvP-Anzeige", "Oben links und das große Herz", () -> c.hud, v -> { c.hud = v; reload(); }, true),
                    button(Items.GOLDEN_APPLE, "Herzen-Zahl", "Deine Herzen über der Hotbar", () -> new String[]{"AUS", "KLEIN", "GROSS"}[c.hearts], () -> c.hearts = (c.hearts + 1) % 3, c.hud),
                    button(Items.REDSTONE_BLOCK, "Roter Bildschirm", "Warnt dich bei wenig Leben", () -> c.redBelow == 0 ? "AUS" : "unter " + c.redBelow, () -> c.redBelow = c.redBelow >= 8 ? 0 : c.redBelow + 1, true),
                    toggle(Items.POTION, "Trank-Effekte", "Deine Effekte mit Restzeit", () -> c.effects, v -> c.effects = v, c.hud),
                    toggle(Items.GLASS_BOTTLE, "Partikel ausblenden", "Keine Trank-Partikel an dir selbst", () -> c.hideParticles, v -> c.hideParticles = v, true)),
                sub("Kampf-Modus", button(Items.ENDER_EYE, "Kampf-Modus", "Blendet alles Unwichtige aus", () -> Focus.NAMES[c.focus], () -> c.focus = (c.focus + 1) % 3, true)),
                sub("Minimap",
                    toggle(Items.FILLED_MAP, "Minimap", "Oben links, Taste " + PvpMod.name(PvpMod.MAP), () -> c.map, v -> c.map = v, true),
                    button(Items.SPYGLASS, "Ausschnitt", "Wie viel du siehst", () -> MiniMap.ZOOM[c.mapZoom] * 2 + " Blöcke", () -> c.mapZoom = (c.mapZoom + 1) % MiniMap.ZOOM.length, c.map),
                    toggle(Items.CLOCK, "Runde Minimap", "Aus: wieder eckig", () -> c.mapRound, v -> c.mapRound = v, c.map),
                    toggle(Items.COMPASS, "Dreht sich mit", "Aus: Norden ist immer oben", () -> c.mapTurn, v -> c.mapTurn = v, c.map),
                    button(Items.ITEM_FRAME, "Verschieben und Größe", "Mit Maus und Mausrad", () -> "Öffnen", () -> minecraft.setScreen(new LayoutScreen(this)), c.map)),
                sub("Ausrüstung",
                    toggle(Items.DIAMOND_CHESTPLATE, "Rüstung", "Helm bis Schuhe mit Haltbarkeit", () -> c.armor, v -> c.armor = v, c.hud),
                    toggle(Items.TOTEM_OF_UNDYING, "Hände", "Beide Hände, Haltbarkeit und Anzahl", () -> c.hands, v -> c.hands = v, c.hud),
                    toggle(Items.ENDER_PEARL, "Abklingzeiten", "Perle, Windstoß, Schild unterm Fadenkreuz", () -> c.cooldowns, v -> c.cooldowns = v, true)),
                sub("Fadenkreuz",
                    toggle(Items.TARGET, "Eigenes Fadenkreuz", "Statt dem normalen Kreuz", () -> c.cross, v -> c.cross = v, true),
                    button(Items.BRUSH, "Fadenkreuz malen", "Farben, Vorlagen und Größe", () -> "Malen", () -> minecraft.setScreen(new CrossScreen(this)), true)),
                sub("Kill-Effekt und Töne",
                    toggle(Items.FIREWORK_ROCKET, "Kill-Effekt", "Kleines Feuerwerk, nur für dich", () -> c.killFx, v -> c.killFx = v, true),
                    tone(Items.IRON_SWORD, Tones.On.HIT), tone(Items.DIAMOND_SWORD, Tones.On.KILL), tone(Items.TOTEM_OF_UNDYING, Tones.On.TOTEM),
                    button(Items.JUKEBOX, "Lautstärke der Töne", "Nur für diese drei", () -> c.toneVolume + " %", () -> { c.toneVolume = c.toneVolume >= 100 ? 20 : c.toneVolume / 20 * 20 + 20; for (var o : Tones.On.values()) if (Tones.play(o)) break; }, true),
                    button(Items.CHEST, "Eigene Töne", "treffer, kill oder totem als MP3", () -> "Ordner", Tones::folder, true)),
                sub("Größe in der Hand", size(Items.NETHERITE_SWORD, 0), size(Items.SHIELD, 1), size(Items.TOTEM_OF_UNDYING, 2), size(Items.ENDER_PEARL, 3)),
                sub("Warnungen",
                    button(Items.BELL, "Alle Warnungen", "20 Stück, mit Ton und Verlauf", () -> "Öffnen", () -> minecraft.setScreen(new Warn(this)), true),
                    toggle(Items.TOTEM_OF_UNDYING, "Totem-Warnung", "Wenn Totems fehlen oder ausgehen", () -> c.totemWarn, v -> c.totemWarn = v, true),
                    toggle(Items.NETHERITE_CHESTPLATE, "Bessere Rüstung dabei", "Wenn sie nur im Inventar liegt", () -> c.armorHint, v -> c.armorHint = v, true),
                    toggle(Items.ANVIL, "Haltbarkeits-Warnung", "Meldet, wenn etwas unter 10 % fällt", () -> c.warn, v -> c.warn = v, true),
                    toggle(Items.BELL, "Effekt läuft ab", "Ton 10 Sekunden vorher", () -> c.effectSound, v -> c.effectSound = v, true)),
                sub("Infos",
                    toggle(Items.FILLED_MAP, "Koordinaten", "Deine Position X, Y, Z", () -> c.coords, v -> c.coords = v, c.hud),
                    toggle(Items.SPYGLASS, "FPS", "Bilder pro Sekunde", () -> c.fps, v -> c.fps = v, c.hud),
                    toggle(Items.ENDER_PEARL, "Ping", "Verbindung zum Server in ms", () -> c.ping, v -> c.ping = v, c.hud),
                    toggle(Items.ARROW, "Blickrichtung", "Norden, Osten, Süden oder Westen", () -> c.facing, v -> c.facing = v, c.hud),
                    toggle(Items.DAYLIGHT_DETECTOR, "Minecraft-Uhrzeit", "Und wie lange es noch hell ist", () -> c.mcClock, v -> c.mcClock = v, c.hud),
                    toggle(Items.CLOCK, "Uhrzeit", "Die echte Uhrzeit", () -> c.clock, v -> c.clock = v, c.hud)),
                sub("Spielzeit",
                    toggle(Items.CLOCK, "Spielzeit anzeigen", "Heute schon " + Playtime.nice(), () -> c.playtime, v -> c.playtime = v, c.hud),
                    button(Items.CAKE, "Pausen-Erinnerung", "Nie mitten im Kampf", () -> c.breakMin == 0 ? "AUS" : "alle " + c.breakMin + " Min", () -> { int[] m = {0, 30, 45, 60, 90, 120}; int n = 0; while (n < m.length - 1 && m[n] < c.breakMin) n++; c.breakMin = m[(n + 1) % m.length]; Playtime.data().since = 0; }, true)))),
            new Group("Kampf und Training", Items.NETHERITE_AXE, "Arena, Übungen und dein Tagebuch", List.of(
                sub("Trainingswelt",
                    button(Items.GRASS_BLOCK, "In die Trainingswelt", Arena.here() ? "Zurück in die Lobby" : "Dort wählst du Kit und Kampf", () -> "Teleport", () -> ArenaScreen.start(this, null), true),
                    button(Items.NETHERITE_CHESTPLATE, "Dein Kit", Loadout.name(Loadout.pick()), () -> "Wählen", () -> minecraft.setScreen(new KitPick(this)), minecraft.level != null),
                    button(Items.FILLED_MAP, "Arena", "16 Karten, Größe, Wetter, selbst bauen", () -> font.plainSubstrByWidth(MapPick.name(), 64), () -> minecraft.setScreen(new MapPick(this)), true),
                    button(Items.NETHERITE_SWORD, "Kampf aussuchen", "Bots, Armeen oder Wellen", () -> "Öffnen", () -> minecraft.setScreen(new ArenaScreen(this)), true),
                    play(Items.IRON_SWORD, "Gegen 10 Bots", "Du allein, sie in Diamant", new Arena.Setup(Arena.Mode.BOTS, 10, 0, 1, 2)), play(Items.DIAMOND_SWORD, "Gegen 100 Bots", "Schaffst du alle?", new Arena.Setup(Arena.Mode.BOTS, 100, 0, 0, 2)),
                    play(Items.NETHERITE_SWORD, "Gegen 1000 Bots", "Braucht einen starken PC", new Arena.Setup(Arena.Mode.BOTS, 1000, 0, 0, 1)),
                    play(Items.SHIELD, "Armee 50 gegen 50", "Blau ist dein Team", new Arena.Setup(Arena.Mode.ARMEE, 50, 50, 1, 2)), play(Items.GOAT_HORN, "Wellen", "Rekord: " + Training.best(Arena.Mode.WELLEN), new Arena.Setup(Arena.Mode.WELLEN, 0, 0, 1, 0)),
                    button(Items.OAK_DOOR, "Trainingswelt verlassen", "Zurück zum Startbildschirm", () -> "Verlassen", Arena::leave, Arena.here())),
                sub("Übungen", ex(Items.ARMOR_STAND, Arena.Mode.ZIEL), ex(Items.ENDER_PEARL, Arena.Mode.PERLEN), ex(Items.BOW, Arena.Mode.BOGEN), ex(Items.SHIELD, Arena.Mode.SCHILD), ex(Items.END_CRYSTAL, Arena.Mode.CRYSTAL), ex(Items.LIGHT_BLUE_CONCRETE, Arena.Mode.PARKOUR), ex(Items.WIND_CHARGE, Arena.Mode.WIND), ex(Items.SNOWBALL, Arena.Mode.GOLF), play(Items.BLAZE_POWDER, "Aufwärmen", "Bogen, Schild und Nahkampf am Stück", new Arena.Setup(Arena.Mode.WARM))),
                sub("Vor dem Duell",
                    button(Items.LIME_DYE, "Checkliste", "Hast du alles dabei?", () -> "Prüfen", () -> minecraft.setScreen(new Ready(this)), true),
                    button(Items.CHEST, "Kit-Bild", "So soll dein Inventar aussehen", () -> "Öffnen", () -> minecraft.setScreen(new Kits(this)), minecraft.player != null),
                    button(Items.WRITABLE_BOOK, "Lieblings-Taktiken", Tactics.data().list.isEmpty() ? "Aufschreiben, mit Bild" : Tactics.data().list.size() + " aufgeschrieben", () -> "Öffnen", () -> minecraft.setScreen(new Tactics(this)), true)),
                sub("Duelle", button(Items.WRITABLE_BOOK, "Duell-Tagebuch", Duels.list().isEmpty() ? "Siege und Niederlagen eintragen" : Duels.total().win() + " Siege, " + Duels.total().loss() + " verloren", () -> "Öffnen", () -> minecraft.setScreen(new DuelScreen(this)), true),
                    toggle(Items.PLAYER_HEAD, "Automatisch eintragen", "Wer noch steht, hat gewonnen", () -> c.duelAuto, v -> c.duelAuto = v, true),
                    button(Items.CLOCK, "Kampf-Berichte", "Dauer, Treffer und Äpfel", () -> "Ansehen", () -> minecraft.setScreen(new Report(this)), true),
                    button(Items.PLAYER_HEAD, "Notizen zu Gegnern", "Steht im Chat, wenn ihr kämpft", () -> "Öffnen", () -> minecraft.setScreen(new Foes(this, false)), true),
                    toggle(Items.PAPER, "Notiz beim Kampf zeigen", "Nur du siehst sie", () -> c.foeNotes, v -> c.foeNotes = v, true),
                    button(Items.CROSSBOW, "Revanche-Liste", Foes.revenge().isEmpty() ? "Keine offene Rechnung" : Foes.revenge().size() + " offen", () -> "Öffnen", () -> minecraft.setScreen(new Foes(this, true)), true),
                    button(Items.SPYGLASS, "Deine Kurve", "Wirst du jede Woche besser?", () -> "Ansehen", () -> minecraft.setScreen(new Curve(this)), true),
                    button(Items.TARGET, "Wochenziel", Duels.week(0)[0] + " Siege diese Woche", Curve::goalText, Curve::goal, true)),
                sub("Können",
                    button(Rank.now().icon, "Dein Rang: " + Rank.now().title, Rank.points() + " Punkte", () -> "Ansehen", () -> minecraft.setScreen(new Rank(this)), true),
                    toggle(Items.BLAZE_POWDER, "Combo-Zähler", c.comboBest > 1 ? "Beste Combo: " + c.comboBest : "Treffer hintereinander", () -> c.combo, v -> c.combo = v, true),
                    button(Items.STONE_BUTTON, "Klick-Test", c.cpsBest > 0 ? "Rekord: " + ClickTest.nice(c.cpsBest) + " pro Sekunde" : "Wie schnell klickst du?", () -> "Start", () -> minecraft.setScreen(new ClickTest(this)), true)))),
            new Group("Waypoints", Items.COMPASS, "Markierte Orte, Strukturen und Drohne", waySubs(
                sub("Allgemein",
                    button(Items.WRITABLE_BOOK, "Alle Waypoints", Waypoints.all().size() + " gespeichert, mit Ordnern", () -> "Öffnen", () -> minecraft.setScreen(new ListScreen(this)), true),
                    toggle(Items.COMPASS, "Waypoints", "Alle Markierungen ein oder aus", () -> c.waypoints, v -> { c.waypoints = v; reload(); }, true),
                    toggle(Items.NAME_TAG, "Namen anzeigen", "Name und Entfernung über dem Ort", () -> c.labels, v -> c.labels = v, c.waypoints),
                    toggle(Items.GLASS, "Durch Wände sichtbar", "Auch wenn Blöcke davor sind", () -> c.throughWalls, v -> c.throughWalls = v, c.waypoints),
                    button(Items.NETHER_STAR, "Favoriten", Waypoints.all().stream().filter(w -> w.fav).count() + " mit Stern", () -> "Öffnen", () -> { ListScreen.favorites(); minecraft.setScreen(new ListScreen(this)); }, true)),
                sub("Mit Freunden teilen",
                    button(Items.LEAD, "Alle Waypoints teilen", shared() + " von " + Waypoints.all().size() + " geteilt", () -> shared() > 0 && shared() == shareable() ? "Keinen" : "Alle", () -> { boolean on = shared() < shareable(); for (var w : Waypoints.all()) w.share = on && w.death == 0; Waypoints.save(); reload(); }, c.friends && shareable() > 0),
                    toggle(Items.LIME_DYE, "Neue gleich teilen", "Einzeln geht es beim Bearbeiten", () -> c.shareNew, v -> c.shareNew = v, c.friends),
                    toggle(Items.COMPASS, "Waypoints von Freunden", "Die sie mit dir teilen", () -> c.friendWaypoints, v -> c.friendWaypoints = v, c.friends)),
                sub("Drohne",
                    button(Items.ELYTRA, Marker.droneAllowed() ? "Drohne starten" : "Markieren starten", "Taste " + PvpMod.name(PvpMod.MARK), () -> "Start", () -> { minecraft.setScreen(null); Marker.start(); }, true),
                    toggle(Items.SHIELD, own ? "Drohne in deiner Welt" : "Drohne auf diesem Server", own ? "In eigenen Welten immer erlaubt" : Cams.locked() ? "HugoSMP: fest gesperrt" : "Nur, wenn die Regeln es erlauben", Marker::droneAllowed, v -> { if (ip == null) return; if (v) minecraft.setScreen(new DroneScreen(this, ip)); else c.droneServers.remove(ip); }, !own && ip != null && !Cams.locked())),
                sub("Automatisch", toggle(Items.SKELETON_SKULL, "Todespunkt", "Merkt sich, wo du stirbst, mit Uhr", () -> c.deathPoint, v -> c.deathPoint = v, true)),
                sub("Reichweite", range(0, Items.RED_BED), range(1, Items.BRICKS), range(2, Items.TNT)))),
            new Group("Kameras", Items.ENDER_EYE, "Aufstellen, ansehen und eigenes Fenster", camSubs(
                sub("Ansehen",
                    button(Items.ENDER_EYE, "Alle Kameras ansehen", Cams.locked() ? "Auf HugoSMP gesperrt" : minecraft.level == null ? "Bis zu 10 Stück" : Cams.list().size() + " von " + Cams.MAX + " aufgestellt, Taste " + PvpMod.name(PvpMod.CAM), () -> "Öffnen", () -> minecraft.setScreen(new CamScreen(this)), Cams.allowed()),
                    toggle(Items.PAINTING, "Eigenes Kamera-Fenster", "Für deinen zweiten Bildschirm", CamWindow::on, v -> { if (v) CamWindow.open(); else CamWindow.close(); }, Cams.allowed())),
                sub("Aufstellen",
                    button(Items.ARMOR_STAND, "Kamera hier aufstellen", "Wo du stehst und hinschaust", () -> "Aufstellen", () -> { String x = Cams.place(minecraft); PvpMod.msg(x == null ? "Kamera " + Cams.list().size() + " von " + Cams.MAX + " aufgestellt" : x); minecraft.setScreen(null); }, Cams.allowed() && Cams.list().size() < Cams.MAX),
                    button(Items.ELYTRA, "Mit der Drohne aufstellen", "Hinfliegen und Taste " + PvpMod.name(PvpMod.CAM) + " drücken", () -> "Start", () -> { minecraft.setScreen(null); CamScreen.drone(); }, Cams.allowed() && Marker.droneAllowed() && Cams.list().size() < Cams.MAX)),
                sub("Einstellungen",
                    button(Items.SUGAR, "Tempo im eigenen Fenster", new String[]{"Spart FPS", "Gute Mischung", "Braucht einen starken PC"}[c.camSpeed], () -> Cams.TEMPO[c.camSpeed], () -> c.camSpeed = (c.camSpeed + 1) % 3, true),
                    toggle(Items.GOLDEN_CARROT, "Nachtsicht", "Nur in deiner eigenen Welt", () -> c.camNight, v -> c.camNight = v, own),
                    toggle(Items.SHIELD, own ? "Kameras in deiner Welt" : "Kameras auf diesem Server", own ? "In eigenen Welten immer an" : Cams.locked() ? "HugoSMP: fest gesperrt" : Smp.DONUT.here() ? "Nur mit Erlaubnis vom Team" : "Nur, wenn die Regeln es erlauben", Cams::allowed, v -> { if (ip == null) return; if (v) minecraft.setScreen(new CamAllow(this, ip)); else { c.camServers.remove(ip); Cams.stop(); } }, !own && ip != null && !Cams.locked()),
                    key(Items.TRIPWIRE_HOOK, "Taste für Kameras", "Öffnen und mit der Drohne aufstellen", PvpMod.CAM)))),
            new Group("Freunde", Items.PLAYER_HEAD, "Werte, Chat und Komm her", friendSubs(
                sub("Verbindung",
                    button(Items.PLAYER_HEAD, "Freunde verwalten", Friends.data().list.size() + (Friends.data().list.size() == 1 ? " Freund" : " Freunde") + ", hinzufügen und auswählen", () -> "Öffnen", () -> minecraft.setScreen(new FriendsScreen(this)), true),
                    toggle(Items.LEAD, "Freunde anzeigen", "Zeigt sie und teilt deine Werte", () -> c.friends, v -> { c.friends = v; Friends.refresh(); reload(); }, true),
                    toggle(Items.FILLED_MAP, "Koordinaten teilen", "Freunde sehen, wo du bist", () -> c.shareCoords, v -> c.shareCoords = v, c.friends)),
                sub("Zusammen",
                    button(Items.WRITABLE_BOOK, "Freunde-Chat", Talk.unread > 0 ? Talk.unread + " neue Nachrichten" : "Auch auf verschiedenen Servern", () -> "Öffnen", () -> minecraft.setScreen(new TalkScreen(this)), c.friends),
                    button(Items.GOAT_HORN, "Komm her", "Zeigt Freunden Server und Ort", () -> "Rufen", () -> minecraft.setScreen(callScreen()), c.friends),
                    button(Items.CLOCK, "Gruppen-Timer", "Alle Freunde zählen mit dir runter", () -> "Start", () -> { String x = Extras.start(); minecraft.setScreen(null); if (x != null) PvpMod.msg(x); }, minecraft.player != null),
                    button(Items.REPEATER, "Timer-Länge", "So lange zählt er runter", () -> c.goSec + " Sek", () -> c.goSec = c.goSec == 3 ? 5 : c.goSec == 5 ? 10 : 3, true),
                    toggle(Items.BELL, "Timer von Freunden", "Zeigt dir auch ihre Countdowns", () -> c.goTimer, v -> c.goTimer = v, c.friends),
                    button(Items.LEATHER_CHESTPLATE, "Skin schicken", "Im Skin-Editor ganz unten", () -> "Öffnen", () -> minecraft.setScreen(new SkinScreen(this)), c.friends),
                    toggle(Items.PAPER, "Nachrichten empfangen", "Im Chat unten links mit Ton", () -> c.friendChat, v -> c.friendChat = v, c.friends)),
                sub("Was du von ihnen siehst",
                    toggle(Items.ENDER_EYE, "Als Waypoint", "Bewegt sich mit, auch durch Wände", () -> c.friendMarks, v -> c.friendMarks = v, c.friends),
                    toggle(Items.COMPASS, "Ihre Waypoints", "Die sie mit dir teilen", () -> c.friendWaypoints, v -> c.friendWaypoints = v, c.friends),
                    toggle(Items.GLOWSTONE_DUST, "Zeichen", "Taste " + PvpMod.name(PvpMod.PING) + ": zeigt allen eine Stelle", () -> c.pings, v -> c.pings = v, c.friends),
                    toggle(Items.BELL, "Hilfe-Alarm", "Wenn ein Freund unter 4 Herzen hat", () -> c.helpAlarm, v -> c.helpAlarm = v, c.friends),
                    toggle(Items.GOLDEN_APPLE, "Goldene Äpfel", "Wie viele deine Freunde haben", () -> c.friendApples, v -> c.friendApples = v, c.friends),
                    toggle(Items.POTION, "Effekte", "Die 3 wichtigsten mit Restzeit", () -> c.friendFx, v -> c.friendFx = v, c.friends)))),
            smp(Smp.DONUT, Items.COOKIE), smp(Smp.HUGO, Items.GRASS_BLOCK), mine(), servers(),
            new Group("Musik", Items.MUSIC_DISC_CAT, "Von der Mod, eigene Lieder und Spotify", List.of(
                sub("Musik der Mod",
                    button(Items.MUSIC_DISC_CAT, "Stück", "Passend zum Design oder fest", () -> Music.NAMES[c.music], () -> { c.music = (c.music + 1) % Music.NAMES.length; reload(); }, true),
                    button(Items.JUKEBOX, "Lautstärke im Menü", "Nur für diese Musik", () -> c.volume + " %", () -> c.volume = c.volume >= 100 ? 20 : c.volume / 20 * 20 + 20, true),
                    toggle(Items.NOTE_BLOCK, "Auch im Spiel", "Läuft weiter, wenn das Menü zu ist", () -> c.musicGame, v -> { c.musicGame = v; reload(); }, true),
                    button(Items.JUKEBOX, "Lautstärke im Spiel", "Leise, damit du Schritte hörst", () -> c.gameVolume + " %", () -> c.gameVolume = c.gameVolume >= 100 ? 10 : c.gameVolume / 10 * 10 + 10, c.musicGame)),
                sub("Eigene Lieder",
                    button(Items.CHEST, "Musik-Ordner", Songs.list().isEmpty() ? "MP3, OGG oder WAV hineinlegen" : Songs.list().size() + (Songs.list().size() == 1 ? " Lied" : " Lieder") + " gefunden", () -> "Öffnen", () -> { Songs.refresh(); Songs.list(); Util.getPlatform().openPath(Songs.DIR); }, true),
                    button(Items.ARROW, "Nächstes Lied", c.music == Music.OWN ? Songs.list().isEmpty() ? "Der Ordner ist leer" : Songs.nice(Songs.current()) : "Stell oben das Stück auf „Eigene“", () -> "Weiter", () -> { Music.skip(); reload(); }, c.music == Music.OWN && !Songs.list().isEmpty())),
                sub("Playlisten",
                    button(Items.MUSIC_DISC_PIGSTEP, "Playlist", "Für Kampf, Bauen oder Farmen", () -> Songs.LISTS[c.playlist], () -> { c.playlist = (c.playlist + 1) % 4; Songs.first(); if (c.playlist > 0) c.music = Music.OWN; reload(); }, true),
                    button(Items.WRITABLE_BOOK, "Lieder einsortieren", "Welches Lied in welche Playlist?", () -> "Öffnen", () -> minecraft.setScreen(new Lists(this)), true)),
                sub("Extras",
                    toggle(Items.NAME_TAG, "Songtitel am Rand", "Klein unten rechts im Spiel", () -> c.songTitle, v -> c.songTitle = v, true),
                    toggle(Items.FEATHER, "Weich überblenden", "Ein Lied geht ins nächste über", () -> c.fade, v -> c.fade = v, true),
                    toggle(Items.AMETHYST_SHARD, "Wellen im Menü", "Tanzen zur Musik der Mod", () -> c.waves, v -> c.waves = v, true),
                    button(Items.WATER_BUCKET, "Regengeräusche", "Zum Entspannen, auch im Spiel", () -> c.rain == 0 ? "AUS" : c.rain + " %", () -> c.rain = c.rain >= 100 ? 0 : c.rain + 20, true),
                    button(Items.NOTE_BLOCK, "Trommel-Spiel", c.drumBest > 0 ? "Rekord: " + c.drumBest : "Im Takt D, F, J und K drücken", () -> "Spielen", () -> minecraft.setScreen(new Drums(this)), true)),
                sub("Töne im Spiel",
                    button(Items.COMPARATOR, "Lautstärke-Profil", Sounds2.INFO[c.profile], () -> Sounds2.PROFILES[c.profile], () -> { Sounds2.profile((c.profile + 1) % 4); reload(); }, true),
                    button(Items.BELL, "Freund kommt online", "Eigener Ton dafür", () -> Tones.name(Tones.On.FRIEND), () -> { c.tones[3] = (c.tones[3] + 1) % Tones.NAMES.length; Tones.play(Tones.On.FRIEND); }, true)),
                sub("Im Kampf", toggle(Items.SHIELD, "Leiser im Kampf", "10 %, wenn du triffst oder getroffen wirst", () -> c.duck, v -> c.duck = v, true)),
                sub("Spotify und Amazon Music",
                    toggle(Items.JUKEBOX, "Verbinden", "Media", () -> c.media, v -> { c.media = v; Media.retry(); reload(); }, Media.windows()),
                    button(Items.NOTE_BLOCK, "Pause / Weiter", "Spotify oder Amazon Music", () -> Media.playing() ? "Pause" : "Weiter", () -> Media.send("pause"), Media.on()),
                    button(Items.ARROW, "Nächstes Lied dort", "Ein Lied weiter", () -> "Weiter", () -> Media.send("weiter"), Media.on()),
                    button(Items.SPECTRAL_ARROW, "Voriges Lied", "Ein Lied zurück", () -> "Zurück", () -> Media.send("zurueck"), Media.on()),
                    button(Items.BELL, "Lautstärke dort", "Ändert nur die Musik-App", () -> Media.state == null ? "–" : Media.state.volume() + " %", Media::volume, Media.on())))),
            new Group("Leistung", Items.REDSTONE, "Mehr FPS herausholen", List.of(
                sub("Grafik", button(Items.FIREWORK_ROCKET, "FPS-Boost", new String[]{"Deine eigenen Einstellungen", "Ohne Wolken, Sichtweite bis 12", "Volles Tempo, Sichtweite bis 8", "Alles für große Kämpfe, Sicht bis 6"}[Boost.level()], () -> Boost.NAMES[Boost.level()], () -> { Boost.set((Boost.level() + 1) % 4); reload(); }, true),
                    button(Items.SPYGLASS, "FPS-Bericht", "Was bremst dein Spiel?", () -> "Ansehen", () -> minecraft.setScreen(new Fps(this)), true)),
                sub("Updates",
                    toggle(Items.HOPPER, "Selbst-Update", "Holt neue Versionen von GitHub", () -> c.autoUpdate, v -> { c.autoUpdate = v; if (v) Update.check(true); }, true),
                    button(Items.WRITABLE_BOOK, "Was ist neu?", "Alle Neuerungen kurz erklärt", () -> "Ansehen", () -> minecraft.setScreen(new News(this)), true),
                    button(Items.PAPER, "Version " + Update.version(), Update.status, () -> "Prüfen", () -> { Update.check(true); reload(); }, true),
                    button(Items.SPECTRAL_ARROW, "Zurück zur alten Version", Update.old() == null ? "Gibt es nach dem nächsten Update" : "Version " + Update.old(), () -> "Zurück", () -> minecraft.setScreen(new SureScreen(this, "Alte Version nehmen?", "Ja, zurück", Update::back, "Version " + Update.old() + " kommt beim nächsten Start.", "Das Selbst-Update geht dabei aus.")), Update.old() != null)),
                sub("Mehr FPS",
                    button(Items.CLOCK, "Vorher und nachher", Perf.after > 0 ? "Ohne " + Perf.before + ", mit Boost " + Perf.after + " FPS" : "Misst 18 Sekunden in der Welt", () -> "Messen", () -> { minecraft.setScreen(null); Perf.startCompare(); }, minecraft.level != null),
                    toggle(Items.ENDER_CHEST, "Eigener Boost je Server", "Merkt sich, was du wo einstellst", () -> c.perServerBoost, v -> { c.perServerBoost = v; Boost.apply(Boost.level()); }, true),
                    button(Items.TNT, "Explosionen", "Crystals machen sonst viel Rauch", () -> new String[]{"NORMAL", "EINFACH", "KEINE"}[c.fewBoom], () -> c.fewBoom = (c.fewBoom + 1) % 3, true),
                    toggle(Items.WHITE_WOOL, "Weniger Tiere in der Ferne", "Ab 24 Blöcken, auch Items", () -> c.fewMobs, v -> c.fewMobs = v, true),
                    toggle(Items.RED_BED, "Weniger FPS, wenn du weg bist", "15 FPS, wenn ein anderes Fenster vorne ist", () -> c.idleFps, v -> c.idleFps = v, true)),
                sub("Messen",
                    button(Items.FILLED_MAP, "FPS über den Tag", "Jede Minute ein Punkt", () -> "Ansehen", () -> minecraft.setScreen(new Curves(this, 1)), true),
                    button(Items.ENDER_PEARL, "Ping-Kurve", "Mit Test deiner Verbindung", () -> "Ansehen", () -> minecraft.setScreen(new Curves(this, 0)), true),
                    button(Items.CAMPFIRE, "Startzeit", Perf.data().starts.isEmpty() ? "Wird beim Start gemessen" : "Zuletzt " + Perf.data().starts.get(Perf.data().starts.size() - 1) + " Sekunden", () -> "Ansehen", () -> minecraft.setScreen(new Curves(this, 2)), true),
                    toggle(Items.CHEST, "Arbeitsspeicher anzeigen", "Neben den FPS", () -> c.mem, v -> c.mem = v, c.hud && c.fps),
                    toggle(Items.BLAZE_POWDER, "Hitze-Tipp", "Wenn der PC zu warm wird", () -> c.heat, v -> c.heat = v, true)),
                sub("Mods und Fehler",
                    button(Items.BOOKSHELF, "Deine Mods", "Was macht welche Mod?", () -> "Ansehen", () -> minecraft.setScreen(new Mods(this)), true),
                    button(Items.PAPER, "Fehler-Bericht", "Zum Verschicken an Claude", () -> "Erstellen", () -> { Perf.saveReport(); reload(); }, true),
                    button(Items.BONE, "Letzter Absturz", Crash.newest() == null ? "Bisher keiner" : "Was war da los?", () -> "Erklären", () -> minecraft.setScreen(new Crash(this, Crash.newest())), Crash.newest() != null),
                    button(Items.LAVA_BUCKET, "Alte Logs löschen", trash.isEmpty() ? "Alles sauber" : trash.size() + " Dateien, " + String.format(Locale.GERMANY, "%.1f MB", Perf.size(trash) / 1048576f), () -> "Löschen", () -> minecraft.setScreen(new SureScreen(this, "Alte Logs löschen?", "Ja, löschen", () -> { PvpMod.msg(Perf.clean() + " Dateien gelöscht"); reload(); }, trash.size() + " alte Protokolle von Minecraft.", "Welten und Bilder bleiben natürlich da.")), !trash.isEmpty())),
                sub("Sicherung",
                    button(Items.SHULKER_BOX, "Einstellungen sichern", "Auch für einen anderen PC", () -> "Sichern", () -> { try { Perf.backup(); PvpMod.msg("Gesichert"); if (System.getProperty("fabric.client.gametest") == null) Util.getPlatform().openPath(Perf.saves()); } catch (java.io.IOException e) { PvpMod.LOG.warn("Sicherung", e); PvpMod.msg("Das ging leider nicht"); } reload(); }, true),
                    button(Items.ENDER_CHEST, "Sicherung laden", saved.isEmpty() ? "Noch keine da" : saved.get(0).getFileName().toString().replace(".zip", ""), () -> "Laden", () -> minecraft.setScreen(new SureScreen(this, "Sicherung laden?", "Ja, laden", () -> { try { Perf.restore(saved.get(0)); PvpMod.chat("Geladen. Starte Minecraft jetzt neu, bis dahin wird nichts gespeichert."); } catch (java.io.IOException e) { PvpMod.LOG.warn("Sicherung laden", e); PvpMod.msg("Diese Datei ist keine Sicherung"); } }, "Alle Einstellungen der Mod werden ersetzt.", "Die neueste Datei im Ordner wird genommen.")), !saved.isEmpty())),
                sub("Übersicht",
                    button(Items.NETHER_STAR, "Deine Favoriten", c.favs.isEmpty() ? "Rechtsklick auf eine Karte merkt sie" : c.favs.size() + " gemerkt", () -> "Zeigen", () -> find(FAVS), !c.favs.isEmpty()),
                    button(Items.LEVER, "Alle Schalter", "Alles auf einen Blick", () -> "Zeigen", () -> find(ALLSW), true),
                    button(Items.CLOCK, "Zuletzt geändert", c.recent.isEmpty() ? "Noch nichts umgestellt" : c.recent.get(0), () -> "Zeigen", () -> find(RECENT), !c.recent.isEmpty()),
                    toggle(Items.OAK_SIGN, "Einfacher Modus", "Nur die wichtigsten Schalter", () -> c.simple, v -> { c.simple = v; find(v ? SIMPLE : ""); }, true)))),
            new Group("Aussehen", Items.PAINTING, "Designs, Farbe und Platz", List.of(
                new Sub("Designs", designs()),
                sub("Startbildschirm", toggle(Items.ITEM_FRAME, "Eigener Startbildschirm", "Im Design, mit deinem Skin", () -> c.titleLook, v -> c.titleLook = v, true)),
                sub("Skin und Umhang", button(Items.PLAYER_HEAD, "Skin-Editor", "Skin in 3D drehen und bemalen", () -> "Öffnen", () -> minecraft.setScreen(new SkinScreen(this)), minecraft.player != null),
                    button(Items.BRUSH, "Umhang malen", "Sehen nur du und Freunde mit der Mod", () -> "Malen", () -> minecraft.setScreen(new CapeScreen(this)), true),
                    toggle(Items.ELYTRA, "Umhang anziehen", "Dein selbst gemalter Umhang", () -> c.cape, v -> c.cape = v, true),
                    button(Items.GOLDEN_HELMET, "Hüte, Flügel und mehr", "Auch Name in Farbe, Spuren und Tänze", () -> "Aussuchen", () -> minecraft.setScreen(new DecoScreen(this)), minecraft.player != null),
                    button(Items.NETHERITE_CHESTPLATE, "Rüstung anprobieren", "Mit Verzierungen und deinem Schild", () -> "Anziehen", () -> minecraft.setScreen(new Dress(this)), minecraft.player != null),
                    toggle(Items.PLAYER_HEAD, "Umhänge von Freunden", "Zeigt dir auch ihre", () -> c.friendCapes, v -> { c.friendCapes = v; if (!v) for (var f : Friends.data().list) Cape.drop(f.name); }, c.friends)),
                sub("Hotbar", toggle(Items.DIAMOND_SWORD, "Hotbar im Design", "In den Farben deines Designs", () -> c.hotbar, v -> c.hotbar = v, true)),
                sub("Farbe und Bewegung", new Entry(Kind.COLOR, Items.BRUSH, "Farbe", "Passend oder eigene", null, null, null, null, -1, null, true),
                    toggle(Items.FEATHER, "Animationen", "Bewegung im Menü", () -> c.anim, v -> c.anim = v, true), toggle(Items.FIREWORK_STAR, "Klick-Animation", "Nur in den Menüs der Mod", () -> c.clicks, v -> c.clicks = v, true)),
                sub("Anzeigen",
                    button(Items.ITEM_FRAME, "Verschieben und Größe", "Mit Maus und Mausrad anpassen", () -> "Öffnen", () -> minecraft.setScreen(new LayoutScreen(this)), c.hud || c.friends),
                    button(Items.BARRIER, "Zurücksetzen", "Alle Anzeigen an den alten Platz", () -> "Reset", () -> { c.hudPos = new Layout(0, 0); c.fxPos = new Layout(1, 0); c.friendPos = Config.friendDefault(); }, true)),
                sub("Design von selbst",
                    toggle(Items.CLOCK, "Nach Uhrzeit", "Morgens Blüten, abends Glut, nachts Sterne", () -> c.byTime, v -> { c.byTime = v; Draw.tick(); }, true),
                    toggle(Items.ENDER_EYE, "Für jeden Server eins", "Merkt sich dort deine Wahl", () -> c.byServer, v -> { c.byServer = v; Draw.tick(); }, true),
                    button(Items.PAPER, "An Freunde schicken", "Dein Design, auch das eigene", () -> "Schicken", Style::send, c.friends && !Friends.data().list.isEmpty()),
                    button(Items.ENDER_CHEST, "Geschenktes Design", Style.gift == null ? "Gerade keins da" : "Von " + Style.gift.name(), () -> "Nehmen", () -> { Style.wear(); reload(); }, Style.gift != null)),
                sub("Menü",
                    button(Items.SPYGLASS, "Schrift und Menü", "Alles größer oder kleiner", () -> Style.SIZE[c.menuSize], () -> { c.menuSize = (c.menuSize + 1) % 3; Config.save(); minecraft.setScreen(new MenuScreen()); }, true),
                    toggle(Items.GLOWSTONE, "Heller Modus", "Helle Fenster, dunkle Schrift", () -> c.light, v -> c.light = v, true),
                    toggle(Items.STONE, "Eckige Knöpfe", "Aus: runde Ecken", () -> c.square, v -> c.square = v, true),
                    toggle(Items.ORANGE_DYE, "Für Farbenblinde", "Blau und Orange statt Grün und Rot", () -> c.blind, v -> c.blind = v, true),
                    button(Items.SNOWBALL, "Schnee oder Blätter", "Fallen hinter dem Menü", () -> Style.FALL[c.fall], () -> c.fall = (c.fall + 1) % 3, true),
                    toggle(Items.NETHER_STAR, "Sterne an der Maus", "Fliegen deiner Maus hinterher", () -> c.mouseStars, v -> c.mouseStars = v, c.anim),
                    button(Items.ARROW, "Mauszeiger", "In den Farben vom Design", () -> Style.CURSOR[c.cursor], () -> c.cursor = (c.cursor + 1) % Style.CURSOR.length, true),
                    toggle(Items.PAINTING, "Eigenes Hintergrundbild", Style.hasImage() ? "Hinter allen Menüs der Mod" : "Wähl zuerst ein Bild", () -> c.backImage && Style.hasImage(), v -> c.backImage = v, Style.hasImage()),
                    button(Items.ITEM_FRAME, "Bild wählen", "Klick einen Screenshot an", () -> "Wählen", () -> { var q = new ShotScreen(this); q.pick = x -> { Style.setImage(x.path()); minecraft.setScreen(new MenuScreen()); }; minecraft.setScreen(q); }, true),
                    toggle(Items.CHEST, "Inventar im Design", "Rahmen um Inventar und Kisten", () -> c.invLook, v -> c.invLook = v, true)),
                sub("Start und Laden",
                    button(Items.NAME_TAG, "Eigener Text", c.titleText.isEmpty() ? "Auf dem Startbildschirm" : c.titleText, () -> "Ändern", () -> minecraft.setScreen(new AskScreen(this, "Eigener Text", "Steht unter dem Minecraft-Logo. Leer: kein Text", "z. B. Viel Glück, Danger!", 40, List.of(), new AskScreen.Act("Speichern", t -> { c.titleText = FriendEvent.text(t, 40); Config.save(); return null; }))), c.titleLook),
                    toggle(Items.PAINTING, "Diashow beim Start", "Deine Screenshots im Hintergrund", () -> c.slides, v -> c.slides = v, c.titleLook),
                    toggle(Items.BOOK, "Tipps beim Laden", "Kurze PvP-Tipps", () -> c.loadTips, v -> c.loadTips = v, true)))),
            new Group("Screenshots", Items.ITEM_FRAME, "Deine Bilder aus dem Spiel", List.of(
                sub("Screenshots",
                    button(Items.PAINTING, "Screenshots ansehen", "Alle Bilder, neueste zuerst", () -> "Ansehen", () -> minecraft.setScreen(new ShotScreen(this)), true),
                    button(Items.CHEST, "Ordner öffnen", "Zum Verschicken oder Kopieren", () -> "Öffnen", () -> { try { java.nio.file.Files.createDirectories(Shots.dir()); } catch (java.io.IOException ignored) {} Util.getPlatform().openPath(Shots.dir()); }, true)))),
            new Group("Aufnahme", Items.SPYGLASS, Rec.on ? "Läuft seit " + Rec.clock() : "Filmen, schneiden, hochladen", List.of(
                sub("Aufnehmen",
                    button(Items.RED_CONCRETE, Rec.on ? "Aufnahme beenden" : "Aufnahme starten", Rec.on ? "Danach kannst du gleich schneiden" : "Im Spiel geht es mit Taste " + PvpMod.name(PvpMod.REC), () -> Rec.on ? "Beenden" : "Starten", () -> { boolean was = Rec.on; if (!was) minecraft.setScreen(null); Rec.toggle(); if (was) reload(); }, minecraft.level != null),
                    button(Items.NETHER_STAR, "Stelle merken", "Taste " + PvpMod.name(PvpMod.RECMARK) + ": kommt ins Video", () -> "Merken", () -> Rec.mark(Rec.Kind.MERKEN), Rec.on)),
                sub("Videos",
                    button(Items.PAINTING, "Aufnahmen schneiden", "Alles, beste Stellen oder Kurzvideo", () -> "Öffnen", () -> minecraft.setScreen(new RecScreen(this, false)), true),
                    button(Items.ITEM_FRAME, "Fertige Videos", "Mit Musik, als MP4", () -> "Öffnen", () -> minecraft.setScreen(new RecScreen(this, true)), true)),
                sub("Datenschutz",
                    toggle(Items.COMPASS, "Zahlen verdrehen", "Koordinaten sind im Video falsch", () -> c.recMask, v -> c.recMask = v, true),
                    toggle(Items.OAK_SIGN, "Chat verstecken", "Solange du aufnimmst", () -> c.recChat, v -> c.recChat = v, true),
                    toggle(Items.GOLDEN_APPLE, "Anzeigen mitfilmen", "Aus: nur die Welt, ohne Herzen und Hotbar", () -> c.recHud, v -> c.recHud = v, !Rec.on)),
                sub("Qualität",
                    button(Items.DIAMOND, "Größe", "Mehr braucht mehr Leistung", () -> new String[]{"720p", "1080p", "BILDSCHIRM"}[c.recSize], () -> c.recSize = (c.recSize + 1) % 3, !Rec.on),
                    button(Items.FEATHER, "Bilder pro Sekunde", "60 ist schön flüssig", () -> c.recFps + "", () -> c.recFps = c.recFps == 60 ? 30 : 60, !Rec.on),
                    button(Items.HOPPER, "FFmpeg", "Das Programm, das Videos baut: " + Ff.status(), () -> Ff.path() != null ? "OK" : "Laden", () -> { Ff.install(null); reload(); }, Ff.path() == null)))),
            new Group("Traps", Items.TNT, Plan.locked() ? "Auf HugoSMP gesperrt" : Catalog.count(0) + " Fallen zum Aussuchen", traps()),
            new Group("Baupläne", Items.LECTERN, Plan.locked() ? "Auf HugoSMP gesperrt" : "Wie Litematica, nur eigener", List.of(
                sub("Pläne",
                    plans(Items.TNT, "Traps", 0, null), plans(Items.OAK_DOOR, "Bases", 1, null), plans(Items.PAINTING, "Andere Bauten", 2, null),
                    button(Items.BOOKSHELF, "Meine Pläne", Plan.files().size() + " gespeichert, auch .litematic", () -> "Öffnen", () -> minecraft.setScreen(new PlanList(this)), true),
                    button(Items.WRITABLE_BOOK, "Neuen Plan aufnehmen", "Zwei Ecken markieren mit Taste " + PvpMod.name(PvpMod.PLAN), () -> "Start", Plan::select, minecraft.level != null && !Plan.locked())),
                sub("Gerade aufgestellt",
                    button(Items.LECTERN, Plan.cur == null ? "Kein Plan aufgestellt" : Plan.cur.name(), Plan.cur == null ? "Such dir oben einen aus" : Plan.done() + " von " + Plan.total() + " Blöcken, Taste " + PvpMod.name(PvpMod.PLAN), () -> "Ändern", () -> minecraft.setScreen(new PlanScreen(this)), Plan.cur != null)),
                sub("Orbital-Kanone",
                    button(Items.FISHING_ROD, "Nuke Shot nehmen", own ? "Macht einen riesigen Krater!" : "Nur in deinen eigenen Welten", () -> "Nehmen", () -> rod(true), own && minecraft.player != null),
                    button(Items.FISHING_ROD, "Stab Shot nehmen", own ? "Loch bis zum Bedrock" : "Nur in deinen eigenen Welten", () -> "Nehmen", () -> rod(false), own && minecraft.player != null)))),
            new Group("Tasten", Items.TRIPWIRE_HOOK, "Klicke und drücke dann die neue Taste", List.of(
                sub("Tasten",
                    key(Items.BOOK, "Menü öffnen", "Dieses Menü", PvpMod.MENU), key(Items.ELYTRA, "Drohne / Markieren", "Starten und beenden", PvpMod.MARK), key(Items.COMPASS, "Waypoints ein/aus", "Schnell alle verstecken", PvpMod.WP), key(Items.GLOWSTONE_DUST, "Zeichen setzen", "Zeigt Freunden eine Stelle", PvpMod.PING), key(Items.CHEST, "Kisten-Sucher", "Item in der Hand suchen", PvpMod.CHEST), key(Items.GOLD_INGOT, "Einkaufsliste", "Schnell öffnen", PvpMod.SHOP), key(Items.ENDER_EYE, "Kameras", "Alle Kameras ansehen", PvpMod.CAM), key(Items.FILLED_MAP, "Minimap", "Ein- und ausschalten", PvpMod.MAP), key(Items.STICK, "Maßband", "Punkte setzen", PvpMod.RULE), key(Items.CLOCK, "Schnell-Rad", "8 Knöpfe", PvpMod.WHEEL), key(Items.RED_CONCRETE, "Aufnahme", "Starten und beenden", PvpMod.REC), key(Items.NETHER_STAR, "Stelle merken", "Für dein Video", PvpMod.RECMARK), key(Items.LECTERN, "Bauplan", "Aufstellen und ändern", PvpMod.PLAN), key(Items.SPYGLASS, "Bereich scannen", "Sucht Plätze für Traps", PvpMod.SCAN)))),
            new Group("Praktisch", Items.CRAFTING_TABLE, "Einkaufen, Notizen und Wecker", List.of(
                sub("Einkaufen", button(Items.GOLD_INGOT, "Einkaufsliste", Shop.data().plans.isEmpty() ? "Für Farmen und Projekte" : Shop.data().plans.size() + (Shop.data().plans.size() == 1 ? " Liste" : " Listen") + ", Taste " + PvpMod.name(PvpMod.SHOP), () -> "Öffnen", () -> minecraft.setScreen(new ShopScreen(this)), true)),
                sub("Merken", button(Items.WRITABLE_BOOK, "Notizblock", Notes.lines() == 0 ? "Für jeden Server getrennt" : Notes.lines() + (Notes.lines() == 1 ? " Zeile" : " Zeilen") + " aufgeschrieben", () -> "Öffnen", () -> minecraft.setScreen(new Notes(this)), minecraft.level != null),
                    button(Items.CLOCK, "Wecker", Alarm.data().list.isEmpty() ? "Sagt dir nach Minuten Bescheid" : Alarm.data().list.size() + " gestellt", () -> "Stellen", () -> minecraft.setScreen(new Alarm(this)), true)),
                sub("Inventar", button(Items.BUNDLE, "Inventar-Warnung", "Ton, wenn es fast voll ist", () -> c.invWarn == 0 ? "AUS" : "bei " + c.invWarn + " frei", () -> c.invWarn = c.invWarn == 0 ? 1 : c.invWarn == 1 ? 2 : c.invWarn == 2 ? 5 : c.invWarn == 5 ? 9 : 0, true),
                    tool(Items.PAINTING, Tools.T.FOTO, "Was fehlt nach der Reise?", minecraft.player != null)),
                sub("Werkzeuge",
                    button(Items.CLOCK, "Stoppuhr", Fun.watch() ? "Steht bei " + Fun.clock(Fun.time()) + ", Rechtsklick: weg" : "Läuft unten rechts mit", () -> Fun.since > 0 ? "Stopp" : "Start", Fun::toggle, true).right(v -> Fun.reset()),
                    tool(Items.PAPER, Tools.T.AUFGABEN, Fun.data().todo.stream().filter(x -> !x.done).count() + " offen", true), tool(Items.FILLED_MAP, Tools.T.KALENDER, "Termine und Geburtstage", true), tool(Items.COMPARATOR, Tools.T.RECHNER, "Auch in Stapeln", true), tool(Items.QUARTZ_BLOCK, Tools.T.ZUFALL, "Würfel, Münze und Entscheider", true), tool(Items.WRITABLE_BOOK, Tools.T.WOERTER, "Aufschreiben und abfragen", true),
                    button(Items.COMPASS, "Schnell-Rad", "8 Knöpfe auf Taste " + PvpMod.name(PvpMod.WHEEL), () -> "Öffnen", () -> minecraft.setScreen(new Wheel()), minecraft.player != null)),
                sub("Lexikon",
                    button(Items.KNOWLEDGE_BOOK, "Item-Lexikon", "Alles auf Deutsch, mit Rezepten", () -> "Öffnen", () -> minecraft.setScreen(new Lexicon(this, false)), true),
                    button(Items.ZOMBIE_HEAD, "Monster-Lexikon", "Herzen, Schwächen und Tipps", () -> "Öffnen", () -> minecraft.setScreen(new Lexicon(this, true)), true)),
                sub("Jeden Tag neu",
                    button(Items.DIAMOND_SWORD, "Tipp des Tages", Fun.day(Fun.TIP, 0), () -> "Lesen", () -> note("Tipp des Tages", Fun.day(Fun.TIP, 0)), true), button(Items.BOOK, "Wissen des Tages", Fun.day(Fun.FACT, 3), () -> "Lesen", () -> note("Schon gewusst?", Fun.day(Fun.FACT, 3)), true), button(Items.CAKE, "Witz des Tages", Fun.day(Fun.JOKE, 5), () -> "Lesen", () -> note("Witz des Tages", Fun.day(Fun.JOKE, 5)), true),
                    tool(Items.FIREWORK_ROCKET, Tools.T.RUECKBLICK, "Spielzeit, Siege und mehr", true), tool(Items.CHEST, Tools.T.KAPSEL, "Eine Nachricht an dich später", true)),
                sub("Rund um die Mod",
                    tool(Items.NETHER_STAR, Tools.T.WUENSCHE, "Ideen sammeln und an Claude schicken", true), button(Items.ENDER_PEARL, "Einführung", "Für neue Freunde", () -> "Zeigen", () -> minecraft.setScreen(new Intro(this)), true),
                    toggle(Items.IRON_BLOCK, "Kleiner Roboter", "Sitzt auf dem Menü und gibt Tipps", () -> c.robot, v -> c.robot = v, true), toggle(Items.LEVER, "Controller", Pad.name() == null ? "Gerade keiner angesteckt" : Pad.name(), () -> c.pad, v -> c.pad = v, true), toggle(Items.NAME_TAG, "Menu in English", "Überschriften auf Englisch", () -> c.english, v -> c.english = v, true),
                    button(Items.TRIAL_KEY, "???", c.secret ? "Du hast das Rätsel gelöst!" : "Nur mit dem richtigen Wort", () -> c.secret ? "Öffnen" : "Rätsel", () -> { if (c.secret) secret(); else minecraft.setScreen(new AskScreen(this, "Das Rätsel", "Ich sterbe für dich und du lebst weiter. Was bin ich?", "Dein Wort", 30, List.of(), new AskScreen.Act("Sagen", t -> { if (!t.toLowerCase(Locale.ROOT).contains("totem")) return "Nein. Überleg, was du in der Nebenhand hast …"; c.secret = true; c.deco.hat = 8; Config.save(); Alerts.sound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, 1, 1); secret(); return null; }))); }, true)))),
            new Group("Helfer", Items.KNOWLEDGE_BOOK, "Bauen, Redstone, Craften und Geld", List.of(
                sub("Bauen",
                    button(Items.PAINTING, "Farb-Helfer", "Welche Blöcke passen zusammen?", () -> "Öffnen", () -> minecraft.setScreen(new Colors(this)), true),
                    button(Items.STICK, "Maßband", "Auf einen Block schauen, Taste " + PvpMod.name(PvpMod.RULE), () -> Ruler.a == null ? "Start" : "Weg", () -> { if (Ruler.a != null) Ruler.stop(); else { minecraft.setScreen(null); Ruler.key(minecraft); } }, minecraft.player != null),
                    button(Items.OBSIDIAN, "Nether-Rechner", "Wo muss das Portal hin?", () -> "Öffnen", () -> minecraft.setScreen(new NetherCalc(this)), true),
                    button(Items.GRASS_BLOCK, "Deine Welt in 3D", own ? "Als Modell zum Drehen" : "Nur in deinen eigenen Welten", () -> "Ansehen", () -> minecraft.setScreen(new WorldModel(this)), own && minecraft.player != null)),
                sub("Banner", button(Items.RED_BANNER, "Banner-Editor", "Gestalten, mit Anleitung", () -> "Öffnen", () -> minecraft.setScreen(new Banners(this)), minecraft.level != null)),
                sub("Redstone", button(Items.REDSTONE, "Redstone-Spickzettel", Redstone.PAGES.size() + " Schaltungen mit Bild", () -> "Öffnen", () -> minecraft.setScreen(new Redstone(this)), true)),
                sub("Craften",
                    button(Items.ANVIL, "Verzauberungs-Helfer", "Billigste Reihenfolge am Amboss", () -> "Öffnen", () -> minecraft.setScreen(new AnvilScreen(this)), minecraft.level != null),
                    button(Items.BREWING_STAND, "Brau-Anleitung", "Alle Tränke Schritt für Schritt", () -> "Öffnen", () -> minecraft.setScreen(new Brew(this)), minecraft.level != null),
                    button(Items.EMERALD, "Dorfbewohner", minecraft.level == null || Trades.list().isEmpty() ? "Wer verkauft was?" : Trades.list().size() + " gemerkt", () -> "Öffnen", () -> minecraft.setScreen(new Trades(this)), minecraft.level != null),
                    toggle(Items.WRITABLE_BOOK, "Angebote merken", "Sobald du mit jemandem handelst", () -> c.trades, v -> c.trades = v, true)),
                sub("Geld", button(Items.GOLD_INGOT, "Gewinn-Rechner", "Was bringt deine Farm?", () -> "Öffnen", () -> minecraft.setScreen(new Profit(this)), true)))));
    }
    private Entry tool(Item i, Tools.T t, String d, boolean on) { return button(i, t.title, d, () -> "Öffnen", () -> minecraft.setScreen(new Tools(this, t)), on); }
    private void note(String t, String s) { List<String> l = new ArrayList<>(); String r = s; while (!r.isEmpty()) { String a = font.plainSubstrByWidth(r, 236); int k = a.length() == r.length() ? a.length() : Math.max(1, a.lastIndexOf(' ')); l.add(r.substring(0, k).strip()); r = r.substring(k).strip(); } minecraft.setScreen(new SureScreen(this, t, "Kopieren", () -> minecraft.keyboardHandler.setClipboard(s), l.toArray(String[]::new))); }
    private void secret() { minecraft.setScreen(new SureScreen(this, "Das geheime Menü", "Party!", () -> { minecraft.setScreen(null); if (minecraft.player != null) { Deco.me().hat = 8; Deco.start(1); for (int i = 0; i < 60; i++) minecraft.level.addParticle(net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, minecraft.player.getX(), minecraft.player.getY() + 1, minecraft.player.getZ(), (Math.random() - .5) * .8, Math.random() * .8, (Math.random() - .5) * .8); } }, "Du bist schlau! Du bekommst die Diamant-Krone.", "Sie ist bei „Hüte, Flügel und mehr“ der letzte Hut.", "Verrat das Wort nicht deinen Freunden!")); }
    private static long shareable() { return Waypoints.all().stream().filter(w -> w.death == 0).count(); } private static long shared() { return Waypoints.all().stream().filter(w -> w.share && w.death == 0).count(); }
    private Entry play(Item i, String t, String d, Arena.Setup s) { return button(i, t, d, () -> "Start", () -> ArenaScreen.start(this, s), true); }
    private Entry ex(Item i, Arena.Mode m) { return play(i, m.title, "Bestwert: " + Training.best(m), new Arena.Setup(m)); }
    private Entry tone(Item i, Tones.On o) { Config c = Config.get(); return button(i, "Ton bei " + o.title, o == Tones.On.TOTEM ? "Statt dem normalen Ton" : "Zusätzlich zum normalen Ton", () -> Tones.name(o), () -> { c.tones[o.ordinal()] = (c.tones[o.ordinal()] + 1) % Tones.NAMES.length; Tones.play(o); }, true); }
    private Entry size(Item i, int k) { return button(i, Hands.NAMES[k], "Sieht nur für dich anders aus", () -> Config.get().hand[k] + " %", () -> Hands.next(k), true); }
    private Entry cmd(Smp s, Item i, String t, String d, String c) { return button(i, t, d, () -> "/" + c, () -> s.run(c), s.here()); }
    private Entry ask(Smp s, Item i, String t, String d, String b, Supplier<AskScreen> a, boolean on) { return button(i, t, d, () -> b, () -> minecraft.setScreen(a.get()), on); }
    /** Namen der Freunde als Vorschläge. */
    private List<String> people() { Set<String> l = new LinkedHashSet<>(); if (Smp.MEIN.here() && minecraft.getConnection() != null) for (var i : minecraft.getConnection().getOnlinePlayers()) { String n = i.getProfile().name(); if (minecraft.player == null || !n.equals(minecraft.player.getGameProfile().name())) l.add(n); } for (var f : Friends.data().list) if (!f.name.isEmpty()) l.add(f.name); return l.stream().limit(6).toList(); }
    private AskScreen player(Smp s) { Function<String, Function<String, String>> f = c -> n -> { if (!n.matches("[.A-Za-z0-9_]{1,17}")) return "Schreib einen Spielernamen hinein."; s.run(c + " " + n); return null; }; return new AskScreen(this, "Teleport-Anfrage", "Zu wem oder wen zu dir holen?", "Spielername", 17, people(), new AskScreen.Act("Zu ihm", f.apply("tpa")), new AskScreen.Act("Zu mir", f.apply("tpahere"))); }
    private AskScreen home(Smp s) {
        Function<String, String> add = n -> { if (!n.matches("[A-Za-z0-9_-]{1,20}")) return "Nur Buchstaben, Zahlen, _ und -"; var l = s.knobs().homes; if (!l.contains(n)) { if (l.size() >= 12) return "Mehr als 12 Knöpfe gehen nicht."; l.add(n); Config.save(); } return null; };
        AskScreen.Act a = new AskScreen.Act("Nur Knopf", add), b = new AskScreen.Act("Hier setzen", n -> { if (!s.here()) return "Du bist gerade nicht auf " + s.title; String e = add.apply(n); if (e == null) s.run("sethome " + n); return e; }); return new AskScreen(this, "Neuer Home-Knopf", "So heißt dein Home auf " + s.title + ":", "z. B. base", 20, List.of(), a, b);
    }
    private AskScreen own(Smp s) { return new AskScreen(this, "Eigener Knopf", "Welchen Befehl soll er schicken?", "z. B. /ah netherite sword", 100, List.of(), new AskScreen.Act("Speichern", t -> { String c = t.startsWith("/") ? t.substring(1).strip() : t, e = Smp.check(c); if (e != null) return e; var l = s.knobs().own; if (l.size() >= 20) return "Mehr als 20 Knöpfe gehen nicht."; if (!l.contains(c)) l.add(c); Config.save(); return null; })); }
    private AskScreen search(Smp s) { return new AskScreen(this, "Auktionshaus durchsuchen", "Was suchst du?", "z. B. netherite sword", 60, List.of(), new AskScreen.Act("Suchen", t -> { if (t.isEmpty() || Smp.check(t) != null) return "Schreib hinein, was du suchst."; s.run("ah " + t); return null; })); }
    private AskScreen who(String title, String info, AskScreen.Act... a) { return new AskScreen(this, title, info, "Spielername", 17, people(), a); }
    private static AskScreen.Act to(Smp s, String name, String cmd) { return new AskScreen.Act(name, n -> { if (!n.matches("[.A-Za-z0-9_]{1,17}")) return "Schreib einen Spielernamen hinein."; s.run(cmd + " " + n); return null; }); }
    private void sellHand(Smp s) {
        var i = minecraft.player.getMainHandItem(); if (i.isEmpty()) { PvpMod.msg("Nimm zuerst das Item in die Hand"); minecraft.setScreen(null); return; } String what = i.getCount() + "x " + i.getHoverName().getString();
        minecraft.setScreen(new AskScreen(this, "Item verkaufen", "In deiner Hand: " + what, "Preis, z. B. 10k oder 1,5m", 16, List.of(), new AskScreen.Act("Weiter", t -> { long l = PayScreen.money(t); if (l < 0) return "Preis so schreiben: 5000, 10k oder 1,5m";
            minecraft.setScreen(new SureScreen(this, "Ins Auktionshaus?", "Ja, verkaufen", () -> s.run("ah sell " + l), what, "für " + PayScreen.nice(l), s == Smp.HUGO ? "Hugo nimmt 1 % Gebühr, auch ohne Käufer." : "Stimmen Item und Preis?")); return null; })));
    }
    private record Pvp(Item icon, String title, String desc, String cmd, boolean name) {}
    private static final List<Pvp> PVP = List.of(new Pvp(Items.DIAMOND_SWORD, "Duell", "Freund oder Spieler herausfordern", "duel", true), new Pvp(Items.CLOCK, "Warteschlange", "Gegner suchen", "queue", false), new Pvp(Items.OAK_DOOR, "Verlassen", "Zurück zur Lobby", "leave", false), new Pvp(Items.SPYGLASS, "Zuschauen", "Bei einem Kampf zusehen", "spectate", true), new Pvp(Items.GOLDEN_SWORD, "FFA", "Alle gegen alle", "ffa", false), new Pvp(Items.CAKE, "Party", "Mit Freunden zusammen", "party", false), new Pvp(Items.PAPER, "Statistik", "Deine Siege und Niederlagen", "stats", false), new Pvp(Items.GOLD_BLOCK, "Rangliste", "Die besten Spieler", "leaderboard", false), new Pvp(Items.GOLD_BLOCK, "Ranglisten", "Die besten Spieler", "leaderboards", false), new Pvp(Items.NAME_TAG, "Titel", "Deine Titel auswählen", "titles", false), new Pvp(Items.ANVIL, "Kit-Editor", "Deine Ausrüstung sortieren", "kiteditor", false), new Pvp(Items.COMPARATOR, "Einstellungen", "Vom Server", "settings", false));
    /** Nur Befehle, die es dort wirklich gibt. Die vier von Minemen hat der Nutzer selbst schon benutzt. */
    private Sub pvp(Smp s) {
        boolean on = s.here(); List<Entry> l = new ArrayList<>(); var k = s.knobs();
        for (Pvp p : PVP) { if (!(s == Smp.MINEMEN && List.of("duel", "leave", "leaderboard", "titles").contains(p.cmd)) && !(on && Smp.has(p.cmd))) continue; l.add(p.name ? ask(s, p.icon, p.title, p.desc, "/" + p.cmd, () -> who(p.title, p.desc, to(s, p.title, p.cmd)), on) : cmd(s, p.icon, p.title, p.desc, p.cmd)); }
        if (!on) l.add(0, swap(s)); if (l.isEmpty()) l.add(button(Items.BARRIER, "Nichts gefunden", "Leg dir unten eigene Knöpfe an", () -> "–", () -> {}, false));
        for (String c : k.own) l.add(new Entry(Kind.BUTTON, Items.COMMAND_BLOCK, "/" + c, "Rechtsklick: Knopf löschen", null, v -> k.own.remove(c), () -> "Los", () -> s.run(c), -1, null, on)); l.add(ask(s, Items.LIME_DYE, "Neuer Knopf", "Für jeden Befehl, den du willst", "Neu", () -> own(s), true));
        l.add(toggle(Items.LEVER, "Sofort ausführen", "Aus: erst im Chat, dann Enter", () -> k.direct, v -> k.direct = v, true)); return new Sub(s.title, l);
    }
    static java.util.function.Consumer<net.minecraft.client.multiplayer.ServerData> joiner; private List<net.minecraft.client.multiplayer.ServerData> list;
    private Group servers() {
        load();
        String now = Waypoints.serverIp(); List<Entry> sw = new ArrayList<>(); Set<String> names = new HashSet<>();
        for (var d : list) { boolean here = now != null && d.ip.strip().equalsIgnoreCase(now); String n = net.minecraft.ChatFormatting.stripFormatting(d.name); if (n == null || n.isBlank()) n = d.ip; if (!names.add(n)) n += " (" + d.ip + ")"; String m = n; sw.add(button(here ? Items.LIME_WOOL : Items.ENDER_PEARL, n, here ? "Hier bist du gerade" : d.ip, () -> here ? "Hier" : "Los", () -> go(d, m), !here)); }
        if (sw.isEmpty()) sw.add(button(Items.BARRIER, "Keine Server", "Deine Serverliste ist leer", () -> "–", () -> {}, false));
        List<Sub> l = new ArrayList<>(); Smp[] p = {Smp.MINEMEN, Smp.MCPVP, Smp.HUGOPVP}; for (Smp s : p) if (s.here()) l.add(pvp(s)); l.add(new Sub("Server wechseln", sw)); for (Smp s : p) if (!s.here()) l.add(pvp(s));
        return new Group("Server", Items.RECOVERY_COMPASS, "Schnell wechseln und PvP-Server", l);
    }
    private static final net.minecraft.client.multiplayer.ServerData.Type OTHER = net.minecraft.client.multiplayer.ServerData.Type.OTHER;
    private void load() { if (list != null) return; list = new ArrayList<>(); try { var sl = new net.minecraft.client.multiplayer.ServerList(minecraft); sl.load(); for (int i = 0; i < sl.size() && list.size() < 30; i++) { var d = sl.get(i); if (!d.ip.contains("advert.")) list.add(d); } } catch (RuntimeException e) { PvpMod.LOG.warn("Serverliste nicht lesbar", e); } }
    /** Wechselt sofort. Nur wer gerade noch gekämpft hat, wird vorher gefragt. */
    private void go(net.minecraft.client.multiplayer.ServerData d, String name) { if (Fight.recent(30)) minecraft.setScreen(new SureScreen(this, "Mitten im Kampf?", "Ja, wechseln", () -> join(d), "Du hast gerade noch gekämpft.", "Wechselst du jetzt zu " + name + ",", "kannst du alles verlieren.")); else join(d); }
    private Entry swap(Smp s) { load(); net.minecraft.client.multiplayer.ServerData d = null; for (var x : list) if (d == null && s.match(x.ip.strip().toLowerCase(Locale.ROOT))) d = x; var to = d == null ? new net.minecraft.client.multiplayer.ServerData(s.title, s.hosts[0], OTHER) : d; return button(Items.ENDER_PEARL, "Zu " + s.title + " wechseln", to.ip, () -> "Wechseln", () -> go(to, s.title), true); }
    /** „Strukturen suchen“ steht gleich hinter „Allgemein“. */
    private List<Sub> waySubs(Sub... l) {
        Config c = Config.get(); boolean own = Finder.own(); List<Entry> e = new ArrayList<>(); e.add(toggle(Items.FILLED_MAP, "Strukturen suchen", own ? "Zeigt dir die nächste jeder Art" : "Nur in deinen eigenen Welten", () -> c.structFind && own, v -> { c.structFind = v; reload(); }, own));
        e.add(button(Items.WRITABLE_BOOK, "Welche Strukturen?", c.structs.size() + " von " + Finder.Kind.values().length + " eingeschaltet", () -> "Auswählen", () -> minecraft.setScreen(new FinderScreen(this)), true));
        if (Finder.active()) { for (var k : Finder.Kind.values()) if (k.on()) e.add(button(k.icon, k.title, "Struktur:" + k.name(), () -> "Nächste", () -> Finder.skip(k), k.in(Waypoints.dim()))); if (Finder.count() > 0) e.add(button(Items.BARRIER, "Besuchte vergessen", Finder.count() + " schon besucht", () -> "Reset", () -> minecraft.setScreen(new SureScreen(this, "Besuchte vergessen?", "Ja, vergessen", Finder::forget, "Dann werden auch Orte wieder angezeigt,", "an denen du schon warst."))  , true)); }
        List<Sub> out = new ArrayList<>(List.of(l)); out.add(1, new Sub("Strukturen suchen", e));
        List<Entry> k = new ArrayList<>(List.of(button(Items.CHEST, "Item suchen", "Was liegt in deinen Kisten?", () -> "Suchen", () -> minecraft.setScreen(new ChestScreen(this)), true), key(Items.DIAMOND, "Item in der Hand suchen", "Zeigt den Weg zur Kiste", PvpMod.CHEST),
            toggle(Items.WRITABLE_BOOK, "Kisten merken", own ? "Hier schaut er in alle Kisten" : Chests.known() + " gemerkt, beim Öffnen", () -> c.chests, v -> c.chests = v, true),
            toggle(Items.GLOWSTONE, "Durch Wände leuchten", "Aus: nur, was du wirklich siehst", () -> c.chestGlow, v -> c.chestGlow = v, true))); if (Chests.known() > 0) k.add(button(Items.BARRIER, "Kisten vergessen", "Löscht alles Gemerkte von hier", () -> "Löschen", () -> minecraft.setScreen(new SureScreen(this, "Kisten vergessen?", "Ja, vergessen", Chests::forget, "Die gemerkten Kisten von diesem Ort", "werden gelöscht.")), true));
        out.add(2, new Sub("Kisten-Sucher", k)); return out;
    }
    /** Jede aufgestellte Kamera bekommt einen eigenen Eintrag. */
    private List<Sub> camSubs(Sub... l) { List<Sub> out = new ArrayList<>(List.of(l)); if (!Cams.allowed() || Cams.list().isEmpty()) return out; List<Entry> e = new ArrayList<>(); for (int i = 0; i < Cams.list().size(); i++) { int k = i; var c = Cams.list().get(i); e.add(button(Items.SPYGLASS, c.name, c.dim.equals(Waypoints.dim()) ? Math.round(c.pos().distanceTo(minecraft.player.position())) + " m entfernt" : Cams.State.DIM.text, () -> "Ansehen", () -> minecraft.setScreen(new CamView(this, k)), true)); } out.add(1, new Sub("Deine Kameras", e)); return out; }
    private List<Sub> friendSubs(Sub... l) {
        List<Sub> out = new ArrayList<>(List.of(l)); List<Entry> c = new ArrayList<>(); load();
        for (var x : Talk.open()) { boolean here = x.e().srv != null && x.e().srv.equals(Friends.serverId()); c.add(button(Items.GOAT_HORN, x.name() + " ruft dich", here ? "Auf deinem Server" : x.e().host, () -> here ? "Zeigen" : "Hin", () -> { Talk.calls.remove(x.code()); if (here) { Share.show(x.name(), x.e()); minecraft.setScreen(null); return; }
            net.minecraft.client.multiplayer.ServerData k = null; for (var y : list) if (y.ip.strip().equalsIgnoreCase(x.e().host)) k = y; var to = k == null ? new net.minecraft.client.multiplayer.ServerData(x.name(), x.e().host, OTHER) : k; minecraft.setScreen(new SureScreen(this, "Zu " + x.name() + " wechseln?", "Ja, hin", () -> join(to), "Server: " + x.e().host, k == null ? "Achtung: steht nicht in deiner Serverliste!" : "Steht in deiner Serverliste.", Fight.recent(30) ? "Du hast gerade noch gekämpft!" : "Du verlässt damit deinen Server.")); }, true)); }
        if (!c.isEmpty()) out.add(0, new Sub("Ein Freund ruft dich", c)); List<Entry> k = new ArrayList<>(); for (var x : Extras.open()) k.add(button(Items.LEATHER_CHESTPLATE, "Skin von " + x.name(), "Ansehen, ändern oder speichern", () -> "Ansehen", () -> { Extras.gifts.remove(x.code()); minecraft.setScreen(new SkinScreen(this, x)); }, true)); for (var x : List.copyOf(Extras.kits.values())) k.add(button(Items.CHEST, "Kit von " + x.name(), x.kit() + ", auf welchen Platz?", () -> "Nehmen", () -> minecraft.setScreen(new AskScreen(this, "Kit speichern", "Auf Kit 1, 2, 3, 4 oder 5? Der Platz wird überschrieben.", "Nummer 1 bis 5", 1, List.of(), new AskScreen.Act("Speichern", t -> { if (!t.matches("[1-5]")) return "Nur 1 bis 5."; var q = Loadout.own().get(Integer.parseInt(t) - 1); q.slots = new TreeMap<>(x.slots()); if (!x.kit().isBlank()) q.name = x.kit(); Loadout.save(); Extras.kits.remove(x.code()); return null; }))), true)); if (!k.isEmpty()) out.add(0, new Sub("Geschenk", k)); return out;
    }
    private AskScreen callScreen() {
        Function<Boolean, Function<String, String>> f = all -> n -> { Friends.Friend t = null; if (!all) { for (var x : Friends.data().list) if (x.name.equalsIgnoreCase(n)) t = x; if (t == null) return "Wähl einen Freund aus."; } String e = Talk.call(t); if (e == null) minecraft.setScreen(null); return e; };
        return new AskScreen(this, "Komm her", "Er sieht deinen Server und deinen Ort.", "Freund", 17, Talk.online().stream().map(x -> x.name).filter(x -> !x.isEmpty()).limit(6).toList(), new AskScreen.Act("Rufen", f.apply(false)), new AskScreen.Act("Alle rufen", f.apply(true)));
    }
    static void join(net.minecraft.client.multiplayer.ServerData d) {
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        if (joiner != null) { joiner.accept(d); return; } if (!net.minecraft.client.multiplayer.resolver.ServerAddress.isValidAddress(d.ip)) { PvpMod.msg("Diese Adresse ist ungültig"); return; }
        net.minecraft.client.gui.screens.ConnectScreen.startConnecting(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new net.minecraft.client.gui.screens.TitleScreen()), minecraft, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(d.ip), d, false, null);
    }
    private Group smp(Smp s, Item icon) {
        boolean donut = s == Smp.DONUT, on = s.here(); var k = s.knobs(); List<Entry> tp = new ArrayList<>(), ho = new ArrayList<>(), pl = new ArrayList<>(), mo = new ArrayList<>(), ow = new ArrayList<>();
        tp.add(cmd(s, Items.ENDER_PEARL, "RTP", "Zufälliger Ort, Welt auswählen", "rtp")); if (donut) tp.add(cmd(s, Items.NETHERRACK, "RTP Nether", "Zufälliger Ort im Nether", "rtp nether"));
        tp.add(cmd(s, Items.DIAMOND_SWORD, "RTPQ", donut ? "Mit einem Gegner in die Wildnis" : "Gegner suchen, nochmal: abbrechen", "rtpqueue")); tp.add(cmd(s, Items.BEACON, "Spawn", "Zurück zum Spawn", "spawn")); tp.add(cmd(s, Items.RED_BED, "AFK", "Zum AFK-Bereich", "afk"));
        ho.add(cmd(s, Items.OAK_DOOR, "Homes öffnen", "Alle deine Homes", donut ? "homes" : "home")); for (String h : k.homes) ho.add(new Entry(Kind.BUTTON, HomeScreen.icon(k.notes.get(h)), "Home " + h, k.notes.get(h) == null || k.notes.get(h).text.isEmpty() ? "Rechtsklick: Bild und Notiz" : k.notes.get(h).text, null, v -> minecraft.setScreen(new HomeScreen(this, s, h)), () -> "Los", () -> s.run("home " + h), -1, null, on));
        ho.add(ask(s, Items.LIME_DYE, "Neuer Home-Knopf", "Namen eintragen oder hier setzen", "Neu", () -> home(s), true));
        pl.add(ask(s, Items.PLAYER_HEAD, "Teleport-Anfrage", "Zu Freunden oder zu dir holen", "Wählen", () -> player(s), on)); pl.add(cmd(s, Items.LIME_CONCRETE, "Annehmen", "Vorsicht: nimmt die letzte Anfrage", "tpaccept")); pl.add(cmd(s, Items.RED_CONCRETE, "Ablehnen", "Letzte Anfrage ablehnen", "tpdeny")); if (donut) pl.add(ask(s, Items.SPYGLASS, "Freund ansehen", "Sein Kontostand oder seine Statistik", "Wählen", () -> who("Freund ansehen", "Was willst du wissen?", to(s, "Kontostand", "bal"), to(s, "Statistik", "stats")), on));
        if (donut) mo.add(cmd(s, Items.GOLD_INGOT, "Kontostand", "Wie viel Geld du hast", "bal")); mo.add(cmd(s, Items.CHEST, "Auktionshaus", "Kaufen und verkaufen", "ah")); if (donut) mo.add(ask(s, Items.SPYGLASS, "Auktionshaus-Suche", "Direkt nach etwas suchen", "Suchen", () -> search(s), on));
        mo.add(button(Items.GOLD_NUGGET, "Geld schicken", "Mit Sicherheitsfrage", () -> "Wählen", () -> minecraft.setScreen(new PayScreen(this, s, people())), on)); mo.add(button(Items.NAME_TAG, "Item verkaufen", "Das in deiner Hand, zu deinem Preis", () -> "Preis", () -> sellHand(s), on));
        mo.add(cmd(s, Items.WRITABLE_BOOK, "Aufträge", "Was andere Spieler suchen", donut ? "orders" : "order")); mo.add(cmd(s, Items.EMERALD, "Shop", "Den Shop öffnen", "shop")); mo.add(cmd(s, Items.HOPPER, "Verkaufen", "Sachen an den Server verkaufen", "sell"));
        if (donut) { mo.add(button(Items.CLOCK, "Tageslimit", Limit.text(), () -> Config.get().dayLimit == 0 ? "AUS" : PayScreen.nice(Config.get().dayLimit), () -> minecraft.setScreen(new AskScreen(this, "Tageslimit", "Wie viel willst du am Tag höchstens ausgeben?", "z. B. 10m", 16, List.of(), new AskScreen.Act("Speichern", t -> { long l = PayScreen.money(t); if (l < 0) return "Betrag so schreiben: 5000, 10k oder 1,5m"; Config.get().dayLimit = l; Config.save(); return null; }), new AskScreen.Act("Ohne Limit", t -> { Config.get().dayLimit = 0; Config.save(); return null; }))), true)); mo.add(button(Items.PAPER, "Ausgabe eintragen", "Falls er einen Kauf nicht erkennt", () -> "Eintragen", () -> minecraft.setScreen(new AskScreen(this, "Ausgabe eintragen", Limit.text(), "z. B. 250k", 16, List.of(), new AskScreen.Act("Dazuzählen", t -> { long l = PayScreen.money(t); if (l < 0) return "Betrag so schreiben: 5000, 10k oder 1,5m"; Limit.add(l); return null; }), new AskScreen.Act("Auf 0", t -> { Limit.reset(); return null; }))), true)); }
        if (donut) mo.add(cmd(s, Items.GOLDEN_CARROT, "Nachtsicht", "Ein- und ausschalten", "nv")); else { mo.add(cmd(s, Items.ENDER_CHEST, "Endertruhe", "Von überall öffnen", "ec")); mo.add(cmd(s, Items.CAULDRON, "Mülleimer", "Was drin bleibt, ist für immer weg!", "trash")); } mo.add(cmd(s, Items.COMPARATOR, "Einstellungen", "Vom Server", "settings"));
        for (String c : k.own) ow.add(new Entry(Kind.BUTTON, Items.COMMAND_BLOCK, "/" + c, "Rechtsklick: Knopf löschen", null, v -> k.own.remove(c), () -> "Los", () -> s.run(c), -1, null, on)); ow.add(ask(s, Items.LIME_DYE, "Neuer Knopf", "Für jeden Befehl, den du willst", "Neu", () -> own(s), true));
        ow.add(toggle(Items.LEVER, "Sofort ausführen", donut ? "Aus: schreibt ihn nur in den Chat" : "Erst das Hugo-Team fragen!", () -> k.direct, v -> k.direct = v, true));
        List<Sub> subs = new ArrayList<>(List.of(new Sub("Teleport", tp), new Sub("Homes", ho), new Sub("Spieler", pl), new Sub("Geld und mehr", mo)));
        if (!donut) subs.add(sub("Clan", cmd(s, Items.WHITE_BANNER, "Clan-Home", "Zum Home deines Clans", "clan home"), button(Items.RED_BANNER, "Clan-Home setzen", "Genau hier, wo du stehst", () -> "Setzen", () -> minecraft.setScreen(new SureScreen(this, "Clan-Home setzen?", "Ja, hier", () -> s.run("clan sethome"), "Das Home deines Clans kommt hierher.", "Geht nur mit einem hohen Clan-Rang.")), on), ask(s, Items.PLAYER_HEAD, "In den Clan einladen", "Freund oder Spieler", "Wählen", () -> who("In den Clan einladen", "Wen willst du einladen?", to(s, "Einladen", "clan invite")), on), cmd(s, Items.BOOK, "Clan-Infos", "Alles über deinen Clan", "clan info")));
        subs.add(new Sub("Eigene Knöpfe", ow)); if (!on) subs.add(0, new Sub("Server wechseln", List.of(swap(s))));
        return new Group(s.title, icon, !on ? "Geht nur, wenn du auf " + s.title + " bist" : k.direct ? "Ein Klick schickt den Befehl" : "Klick schreibt in den Chat, dann Enter", subs);
    }
    /** Kategorie für das eigene SMP: Name, Adresse, Beitreten und alle Befehle, die es dort wirklich gibt. */
    private Group mine() {
        Smp s = Smp.mine(); Config c = Config.get(); boolean on = s.here(), set = !c.myIp.isBlank(); var k = s.knobs(); List<Sub> l = new ArrayList<>(); List<Entry> a = new ArrayList<>(); if (set && !on) a.add(button(Items.ENDER_PEARL, "Beitreten", c.myIp, () -> "Los", () -> go(new net.minecraft.client.multiplayer.ServerData(c.mySmp, c.myIp, OTHER), c.mySmp), true));
        String ip = Waypoints.serverIp(); if (!on && ip != null && !minecraft.hasSingleplayerServer()) a.add(button(Items.LIME_DYE, "Dieser Server ist mein SMP", ip, () -> "Merken", () -> { c.myIp = ip; reload(); }, true)); a.add(ask(s, Items.NAME_TAG, "Name", c.mySmp, "Ändern", () -> new AskScreen(this, "Dein SMP", "Wie heißt dein SMP?", "z. B. Hannes SMP", 14, List.of(), new AskScreen.Act("Speichern", t -> { String n = FriendEvent.text(t, 14); if (n.isBlank()) return "Gib ihm einen Namen."; c.mySmp = n; Config.save(); return null; })), true));
        a.add(ask(s, Items.COMPASS, "Adresse", set ? c.myIp : "Noch keine eingetragen", set ? "Ändern" : "Eintragen", () -> new AskScreen(this, "Adresse", "Die Adresse, mit der du beitrittst:", "z. B. play.meinsmp.de", 64, List.of(), new AskScreen.Act("Speichern", t -> { if (!t.matches("[A-Za-z0-9.-]+(:\\d{1,5})?")) return "So geht die Adresse nicht."; c.myIp = t; Config.save(); return null; })), true)); l.add(new Sub("Dein Server", a));
        List<Entry> b = new ArrayList<>(); Object[][] q = {{"rtp", Items.ENDER_PEARL, "RTP", "Zufälliger Ort"}, {"spawn", Items.BEACON, "Spawn", "Zurück zum Spawn"}, {"home", Items.OAK_DOOR, "Home", "Nach Hause"}, {"homes", Items.OAK_DOOR, "Homes", "Alle deine Homes"}, {"warp", Items.COMPASS, "Warps", "Besondere Orte"}, {"tpaccept", Items.LIME_CONCRETE, "Annehmen", "Teleport-Anfrage"}, {"tpdeny", Items.RED_CONCRETE, "Ablehnen", "Teleport-Anfrage"}, {"back", Items.RECOVERY_COMPASS, "Zurück", "Zum letzten Ort"}, {"ah", Items.CHEST, "Auktionshaus", "Kaufen und verkaufen"}, {"shop", Items.EMERALD, "Shop", "Den Shop öffnen"}, {"sell", Items.HOPPER, "Verkaufen", "Sachen verkaufen"}, {"bal", Items.GOLD_INGOT, "Kontostand", "Wie viel Geld du hast"}, {"ec", Items.ENDER_CHEST, "Endertruhe", "Von überall öffnen"}, {"kit", Items.DIAMOND_CHESTPLATE, "Kits", "Vom Server"}, {"vote", Items.PAPER, "Vote", "Für den Server abstimmen"}, {"afk", Items.RED_BED, "AFK", "Kurz weg"}};
        if (on) for (Object[] x : q) if (Smp.has((String) x[0])) b.add(cmd(s, (Item) x[1], (String) x[2], (String) x[3], (String) x[0])); if (on && Smp.has("tpa")) b.add(0, ask(s, Items.PLAYER_HEAD, "Teleport-Anfrage", "Zu Freunden oder zu dir holen", "Wählen", () -> player(s), true)); if (on && Smp.has("pay")) b.add(button(Items.GOLD_NUGGET, "Geld schicken", "Mit Sicherheitsfrage", () -> "Wählen", () -> minecraft.setScreen(new PayScreen(this, s, people())), true)); if (b.isEmpty()) b.add(button(Items.BARRIER, on ? "Keine bekannten Befehle" : "Erst beitreten", on ? "Leg dir unten eigene Knöpfe an" : "Dann stehen hier deine Befehle", () -> "–", () -> {}, false)); l.add(new Sub("Befehle", b));
        if (on) boss(s, l);
        List<Entry> ow = new ArrayList<>(); for (String x : k.own) ow.add(new Entry(Kind.BUTTON, Items.COMMAND_BLOCK, "/" + x, "Rechtsklick: Knopf löschen", null, v -> k.own.remove(x), () -> "Los", () -> s.run(x), -1, null, on)); ow.add(ask(s, Items.LIME_DYE, "Neuer Knopf", "Für jeden Befehl, den du willst", "Neu", () -> own(s), true)); ow.add(toggle(Items.LEVER, "Sofort ausführen", "Aus: erst im Chat, dann Enter", () -> k.direct, v -> k.direct = v, true)); l.add(new Sub("Eigene Knöpfe", ow)); return new Group(c.mySmp, Items.CAMPFIRE, set ? on ? "Ein Klick schickt den Befehl" : c.myIp : "Trag unten deinen Server ein", l);
    }
    /** Chef-Knöpfe: Der Server schickt nur Befehle, die man dort auch benutzen darf. Ohne Rechte bleibt das leer. */
    private void boss(Smp s, List<Sub> l) {
        List<Entry> m = new ArrayList<>(), p = new ArrayList<>(), w = new ArrayList<>();
        if (Smp.has("gamemode")) { m.add(cmd(s, Items.GRASS_BLOCK, "Kreativ", "Alles bauen, fliegen", "gamemode creative")); m.add(cmd(s, Items.IRON_SWORD, "Survival", "Normal spielen", "gamemode survival")); m.add(cmd(s, Items.ENDER_EYE, "Zuschauer", "Unsichtbar durch alles fliegen", "gamemode spectator")); }
        if (Smp.has("teleport")) { p.add(ask(s, Items.ENDER_PEARL, "Hin oder herholen", "Sofort, ohne Anfrage", "Wählen", () -> who("Teleportieren", "Zu wem, oder wen holst du her?", to(s, "Zu ihm", "tp"), act("Herholen", n -> s.run("tp " + n + " @s"))), true)); }
        if (Smp.has("whitelist")) { p.add(ask(s, Items.LIME_DYE, "Freund freischalten", "Ohne das kommt er nicht auf den Server", "Name", () -> who("Freund freischalten", "Sein genauer Minecraft-Name:", to(s, "Freischalten", "whitelist add")), true)); p.add(ask(s, Items.GRAY_DYE, "Freischaltung wegnehmen", "Dann kommt er nicht mehr rein", "Name", () -> who("Freischaltung wegnehmen", "Wer darf nicht mehr rein?", to(s, "Wegnehmen", "whitelist remove")), true)); }
        if (Smp.has("kick")) p.add(ask(s, Items.LEATHER_BOOTS, "Rauswerfen", "Er kann gleich wiederkommen", "Wählen", () -> who("Rauswerfen", "Wer fliegt kurz raus?", to(s, "Rauswerfen", "kick")), true));
        if (Smp.has("ban")) { p.add(ask(s, Items.BARRIER, "Bannen", "Mit Sicherheitsfrage", "Wählen", () -> who("Bannen", "Wer darf nicht mehr auf den Server?", act("Weiter", n -> minecraft.setScreen(new SureScreen(this, n + " bannen?", "Ja, bannen", () -> s.run("ban " + n), "Er kommt dann nicht mehr auf den Server.", "Mit „Entbannen“ kannst du es zurücknehmen.")))), true)); p.add(ask(s, Items.MILK_BUCKET, "Entbannen", "Darf wieder rein", "Name", () -> who("Entbannen", "Wer darf wieder mitspielen?", to(s, "Entbannen", "pardon")), true)); }
        if (Smp.has("time")) { w.add(cmd(s, Items.CLOCK, "Tag", "Es wird hell", "time set day")); w.add(cmd(s, Items.BLACK_BED, "Nacht", "Es wird dunkel", "time set night")); } if (Smp.has("weather")) { w.add(cmd(s, Items.SUNFLOWER, "Sonne", "Regen aus", "weather clear")); w.add(cmd(s, Items.WATER_BUCKET, "Regen", "Es regnet", "weather rain")); }
        if (Smp.has("end")) { w.add(button(Items.END_PORTAL_FRAME, "End öffnen", "Alle bekommen eine Nachricht", () -> "Öffnen", () -> minecraft.setScreen(new SureScreen(this, "Das End öffnen?", "Ja, öffnen", () -> s.run("end oeffnen"), "Das Portal unter dem Podest geht auf.", "Alle auf dem Server sehen die Nachricht.")), true)); w.add(cmd(s, Items.OBSIDIAN, "End schließen", "Portal wieder zu", "end schliessen")); }
        if (!m.isEmpty()) l.add(new Sub("Chef: Spielmodus", m)); if (!p.isEmpty()) l.add(new Sub("Chef: Spieler", p)); if (!w.isEmpty()) l.add(new Sub("Chef: Welt", w));
    }
    /** Ein Knopf, der nur mit einem gültigen Spielernamen etwas tut. */
    private static AskScreen.Act act(String t, java.util.function.Consumer<String> r) { return new AskScreen.Act(t, n -> { if (!n.matches("[A-Za-z0-9_]{2,16}")) return "Schreib einen Spielernamen hinein."; r.accept(n); return null; }); }
    private static List<Entry> designs() { Item[] ic = {Items.LAPIS_LAZULI, Items.AMETHYST_SHARD, Items.BLAZE_POWDER, Items.ENDER_EYE, Items.SNOWBALL, Items.GOLD_INGOT, Items.EMERALD, Items.NETHER_STAR, Items.BRUSH, Items.END_STONE, Items.TROPICAL_FISH, Items.PINK_PETALS, Items.JACK_O_LANTERN, Items.SPRUCE_SAPLING, Items.YELLOW_CONCRETE, Items.RAW_GOLD}; List<Entry> l = new ArrayList<>(); for (int i = 0; i < Look.ALL.length; i++) l.add(new Entry(Kind.DESIGN, ic[i], Look.ALL[i].name(), Look.ALL[i].desc(), null, null, null, null, i, null, true)); l.add(button(Items.BRUSH, "Eigenes Design mischen", "Farben, Bewegung und Musik", () -> "Mischen", () -> { var mc = net.minecraft.client.Minecraft.getInstance(); mc.setScreen(new OwnScreen(mc.screen)); }, true)); return l; }
    private void reload() { groups = build(); layout(); }
    @Override protected void init() {
        pw = Math.min(420, width - 8); ph = Math.min(290, height - 6); place(); open = Mth.clamp(open, 0, 15);
        search = new EditBox(font, px + 24, py + 30, SIDE - 34, 10, Component.literal("Suchen")); search.setBordered(false); search.setMaxLength(24); search.setValue(query); search.setHint(Component.literal("Suchen …").withColor(0x6B7280));
        search.setResponder(s -> { if (!s.equals(query)) { query = s; target = scroll = 0; layout(); } }); addRenderableWidget(search); var nw = new Ui.Button(px + SIDE - 27, py + 7, 23, 13, "Neu", () -> minecraft.setScreen(new News(this))); addRenderableWidget(News.fresh() ? nw.accent() : nw); reload(); reveal(); side = Math.min(side, sideMax());
    }
    private int left() { return px + SIDE + 6; } private int listW() { return pw - SIDE - 16; } private int top() { return py + 46; } private int listH() { return ph - 54; }
    /** Zeilen berechnen: Kopf jeder Untergruppe, darunter die Karten, falls sie offen ist. */
    private void layout() {
        rows = new ArrayList<>(); int y = 0; String q = query.strip().toLowerCase(Locale.ROOT); Set<String> closed = Config.get().closed;
        for (int i = 0; i < groups.size(); i++) { Group g = groups.get(i); if (q.isEmpty() && i != open) continue;
            for (Sub s : g.subs) {
                List<Entry> l = q.isEmpty() ? s.list : s.list.stream().filter(e -> fits(e, q, s.name, g.name)).toList(); if (l.isEmpty()) continue;
                String id = g.name + "/" + s.name; rows.add(new Row(y, HEAD, id, new Sub(q.isEmpty() ? s.name : g.name + "  ›  " + s.name, l), null)); y += HEAD;
                if (!q.isEmpty() || !closed.contains(id)) for (Entry e : l) { rows.add(new Row(y, CARD - 3, id + "/" + e.title, null, e)); y += CARD; } y += 4;
            } }
        total = Math.max(0, y - 4); target = Mth.clamp(target, 0, Math.max(0, total - listH()));
    }
    private float ease(String id, float to) { float v = anim.getOrDefault(id, to); v += (to - v) * Math.min(1, dt * 14); if (Math.abs(v - to) < .01f) v = to; anim.put(id, v); return v; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        long now = Util.getMillis(); dt = Math.min(.1f, (now - last) / 1000f); last = now; scroll += (target - scroll) * Math.min(1, dt * 16); if (Math.abs(scroll - target) < .3f) scroll = target;
        Look.frame(g, px, py, pw, ph, SIDE); boolean s = !query.isBlank();
        icon(g, Items.NETHERITE_SWORD, px + 7, py + 6, 1 + .06f * (c().anim ? Mth.sin(now % 100000 / 500f) : 0)); g.pose().pushMatrix(); g.pose().translate(px + 27, py + 9); g.pose().scale(1.25f, 1.25f); Draw.text(g, font, "PvP-Mod", 0, 0); g.pose().popMatrix();
        Draw.round(g, px + 6, py + 26, SIDE - 12, 16, search.isFocused() ? Draw.alpha(Draw.ACCENT, .8f) : 0x28FFFFFF); Draw.round(g, px + 7, py + 27, SIDE - 14, 14, 0xFF000000 | Look.now().side() & 0xFFFFFF); g.renderOutline(px + 11, py + 31, 5, 5, Draw.MUTED); g.fill(px + 16, py + 36, px + 18, py + 38, Draw.MUTED);
        tab += (open - tab) * (c().anim ? Math.min(1, dt * 14) : 1); if (Math.abs(tab - open) < .01f) tab = open;
        side += (sideTarget - side) * (c().anim ? Math.min(1, dt * 16) : 1); if (Math.abs(side - sideTarget) < .3f) side = sideTarget; g.enableScissor(px + 1, py + 46, px + SIDE, py + 47 + sideH());
        if (!s) { int step = tabY(1) - tabY(0), ty = tabY(0) + Math.round(tab * step), th = step - 2; Draw.grad(g, px + 6, ty, SIDE - 12, th, Draw.alpha(Draw.ACCENT, .5f), Draw.alpha(Draw.ACCENT2, .12f)); g.fillGradient(px + 6, ty + 4, px + 8, ty + th - 4, Draw.ACCENT, Draw.ACCENT2); }
        for (int i = 0; i < groups.size(); i++) {
            Group o = groups.get(i); int x = px + 6, y = tabY(i); boolean sel = i == open && query.isBlank(), hov = tabAt(mx, my) == i; float a = ease("tab" + i, sel ? 1 : hov ? .35f : 0);
            if (hov && !sel) Draw.round(g, x, y, SIDE - 12, tabY(1) - tabY(0) - 2, 0x18FFFFFF); int ty = (tabY(1) - tabY(0) - 26) / 2;
            icon(g, o.icon, x + 6 + Math.round(a * 2), y + 4 + ty, 1 + .18f * a); String on = Eng.t(o.name); int nc = sel ? 0xFFFFFFFF : hov ? Draw.TEXT : Draw.SOFT, nx = x + 27 + Math.round(a * 3), cut = font.width(on) > SIDE - 44 ? on.lastIndexOf(' ') : -1; if (cut < 0) g.drawString(font, on, nx, y + 8 + ty, nc, false); else { g.drawString(font, on.substring(0, cut), nx, y + 3 + ty, nc, false); g.drawString(font, on.substring(cut + 1), nx, y + 13 + ty, nc, false); }
        }
        g.disableScissor(); if (sideMax() > 0) { int[] b = sideBar(); boolean h = drag == 1 || mx >= px + SIDE - 7 && mx < px + SIDE && my >= py + 47 && my < py + 47 + sideH(); int bx = px + SIDE - (h ? 5 : 4); g.fill(bx, py + 47, px + SIDE - 2, py + 47 + sideH(), 0x22FFFFFF); g.fillGradient(bx, b[0], px + SIDE - 2, b[0] + b[1], Draw.ACCENT, Draw.ACCENT2); }
        int fy = py + ph - 21; Draw.side(g, px + 8, fy - 3, SIDE - 16, 1, Draw.alpha(Draw.ACCENT, .5f), Draw.alpha(Draw.ACCENT2, .1f)); int over = footAt(mx, my);
        for (int i = 0; i < 3; i++) { int bx = footX(i); boolean mute = i == 2 && (c().music == 0 || c().volume <= 0); Draw.round(g, bx, fy, 14, 15, i == over ? Draw.hover() : 0x22FFFFFF); Draw.center(g, font, i == 0 ? "<" : i == 1 ? ">" : "\u266A", bx + 7, fy + 4, mute ? 0xFF6B7280 : i == 2 ? Draw.ACCENT : Draw.TEXT); if (mute) for (int k = 0; k < 9; k++) g.fill(bx + 3 + k, fy + 3 + k, bx + 4 + k, fy + 4 + k, Draw.BAD); }
        String ln = Look.now().name(); float ls = Math.min(1, 52f / font.width(ln)); g.pose().pushMatrix(); g.pose().translate((footX(0) + 14 + footX(1)) / 2f, fy + 8); g.pose().scale(ls, ls); Draw.center(g, font, ln, 0, -4, Draw.ACCENT); g.pose().popMatrix();
        Group o = groups.get(open); String head = Eng.t(s ? special() ? query : "Suche" : o.name);
        g.pose().pushMatrix(); g.pose().translate(left() + 2, py + 9); g.pose().scale(1.5f, 1.5f); Draw.text(g, font, head, 0, 0); g.pose().popMatrix();
        long found = rows.stream().filter(r -> r.e != null).count(); g.drawString(font, s ? found + (found == 1 ? " Treffer" : " Treffer") + (special() ? "" : " für „" + query.strip() + "“") : o.desc, left() + 2, py + 26, Draw.MUTED, false); 
        Stream2 n = o.count(); int lw = pw - SIDE - 18; float full = ease("line" + open, s || n.all < 2 ? 1 : n.on / (float) n.all); g.fill(left() + 2, py + 39, left() + 2 + lw, py + 41, 0x20FFFFFF); Draw.side(g, left() + 2, py + 39, Math.round(lw * full), 2, Draw.ACCENT, Draw.ACCENT2);
        if (c().anim) { int gx = left() + 2 + (int) (now % 2600 / 2600f * (lw + 60)) - 30, e = left() + 2 + Math.round(lw * full); for (int k = 0; k < 2; k++) { int x0 = Math.max(left() + 2, gx + k * 15), x1 = Math.min(e, gx + k * 15 + 15); Draw.side(g, x0, py + 39, x1 - x0, 2, k == 0 ? 0x00FFFFFF : 0xC0FFFFFF, k == 0 ? 0xC0FFFFFF : 0x00FFFFFF); } }
        if (!s && n.all > 1) { String c = n.on + " von " + n.all + " an"; int w = font.width(c) + 10; Draw.grad(g, px + pw - 10 - w, py + 8, w, 14, Draw.dark(), Draw.dark2()); g.drawString(font, c, px + pw - 5 - w, py + 11, 0xFFFFFFFF, false); }
        if (rows.isEmpty()) Draw.center(g, font, "Nichts gefunden", left() + listW() / 2, top() + 40, Draw.MUTED);
        g.enableScissor(left(), top(), left() + listW(), top() + listH());
        Row hot = rowAt(mx, my); int num = 0; for (Row r : rows) { int y = top() + r.y - Math.round(scroll); if (y + r.h < top() || y > top() + listH()) continue; float in = c().anim && !s ? 1 - Mth.clamp((now - shown - num * 28) / 200f, 0, 1) : 0; num++; if (in >= 1) continue; g.pose().pushMatrix(); g.pose().translate(in * in * in * 60, 0); if (r.e == null) header(g, r, y, r == hot); else card(g, r, y, r == hot, mx); g.pose().popMatrix(); }
        g.disableScissor(); hintsOpen = hints(); if (hintsOpen) { g.nextStratum(); Draw.round(g, px + 6, py + 44, SIDE - 8, HINTS.length * 15 + 2, 0xFF000000 | Look.now().bottom() & 0xFFFFFF); for (int i = 0; i < HINTS.length; i++) { int y = py + 45 + i * 15; if (hintAt(mx, my) == i) Draw.grad(g, px + 7, y, SIDE - 10, 14, Draw.dark(), Draw.dark2()); g.drawString(font, HINTS[i], px + 12, y + 3, Draw.TEXT, false); } }
        Robot.draw(g, font, px, py, pw, shown);
        if (total > listH()) { int h = listH(), b = Math.max(16, h * h / total), y = top() + Math.round((h - b) * scroll / (total - h)); g.fill(px + pw - 7, top(), px + pw - 5, top() + h, 0x18FFFFFF); g.fillGradient(px + pw - 7, y, px + pw - 5, y + b, Draw.ACCENT, Draw.ACCENT2); }
    }
    private int tabY(int i) { return py + 47 + i * STEP - Math.round(side); }
    private static final int STEP = 26; private int sideH() { return ph - 47 - 27; } private int sideMax() { return Math.max(0, groups.size() * STEP - 2 - sideH()); }
    private int[] sideBar() { int h = sideH(), b = Math.max(16, h * h / (h + sideMax())); return new int[]{py + 47 + Math.round((h - b) * side / Math.max(1, sideMax())), b}; }
    private int[] listBar() { int h = listH(), b = Math.max(16, h * h / Math.max(h, total)); return new int[]{top() + Math.round((h - b) * scroll / Math.max(1, total - h)), b}; }
    /** Gewählte Kategorie in den sichtbaren Bereich holen. */
    private void reveal() { sideTarget = Mth.clamp(sideTarget, Math.max(0, open * STEP + STEP - 2 - sideH()), Math.max(0, open * STEP)); sideTarget = Mth.clamp(sideTarget, 0, sideMax()); }
    private int tabAt(double mx, double my) { if (mx < px + 6 || mx >= px + SIDE - 6 || my < py + 47 || my >= py + 47 + sideH()) return -1; for (int i = 0; i < groups.size(); i++) if (my >= tabY(i) && my < tabY(i + 1) - 2) return i; return -1; }
    private static Config c() { return Config.get(); }
    private int footX(int i) { return i == 0 ? px + 6 : i == 1 ? px + 76 : px + 92; }
    private int footAt(double mx, double my) { int fy = py + ph - 21; if (my < fy || my >= fy + 15) return -1; for (int i = 0; i < 3; i++) if (mx >= footX(i) && mx < footX(i) + 14) return i; return -1; }
    private static void icon(GuiGraphics g, Item i, int x, int y, float s) { g.pose().pushMatrix(); g.pose().translate(x + 8, y + 8); g.pose().scale(s, s); g.renderItem(stack(i), -8, -8); g.pose().popMatrix(); }
    private Row rowAt(double mx, double my) { if (mx < left() || mx >= left() + listW() || my < top() || my >= top() + listH()) return null; double y = my - top() + Math.round(scroll); for (Row r : rows) if (y >= r.y && y < r.y + r.h) return r; return null; }
    private void header(GuiGraphics g, Row r, int y, boolean hot) {
        boolean isOpen = !query.isBlank() || !Config.get().closed.contains(r.id); int x = left() + 4, c = hot ? Draw.TEXT : Draw.ACCENT;
        if (isOpen) for (int i = 0; i < 3; i++) g.fill(x + i, y + 7 + i, x + 6 - i, y + 8 + i, c); else for (int i = 0; i < 3; i++) g.fill(x + 1 + i, y + 5 + i, x + 2 + i, y + 11 - i, c);
        String sn = Eng.t(r.sub.name); g.drawString(font, sn, x + 11, y + 5, c, false); int n = r.sub.list.size(); String s = isOpen ? "" : n + (n == 1 ? " Fähigkeit" : " Fähigkeiten"); int w = font.width(s); g.drawString(font, s, left() + listW() - 4 - w, y + 5, Draw.MUTED, false);
        int a = x + 17 + font.width(sn), b = left() + listW() - 4 - (w > 0 ? w + 6 : 0); if (b > a) Draw.side(g, a, y + 9, b - a, 1, Draw.alpha(Draw.ACCENT, .45f), Draw.alpha(Draw.ACCENT2, .03f));
    }
    private void card(GuiGraphics g, Row r, int y, boolean hot, int mx) {
        Entry e = r.e; int x = left(), w = listW(), right = x + w; boolean act = e.on; float h = ease("h" + r.id, hot && act ? 1 : 0);
        boolean lit = e.kind == Kind.TOGGLE && act && e.get.getAsBoolean() || e.kind == Kind.DESIGN && e.cat == Look.index(); int base = Look.now().card();
        if (e.kind == Kind.DESIGN) { design(g, e, x, y, w, r.h, h, lit); return; }
        Draw.round(g, x, y, w, r.h, base); if (h > 0) Draw.grad(g, x, y, w, r.h, Draw.alpha(Draw.ACCENT, .3f * h), Draw.alpha(Draw.ACCENT2, .1f * h)); if (h > 0 && h < 1) { int a0 = x + Math.round((w + 40) * h) - 40, a1 = Math.max(x + 2, a0), a2 = Math.min(x + w - 2, a0 + 40); int sh = Draw.alpha(0xFFFFFF, .22f * (1 - h)); Draw.side(g, a1, y + 1, a2 - a1, r.h - 2, Draw.alpha(0xFFFFFF, 0), sh); } float li = ease("l" + r.id, lit ? 1 : 0); if (li > 0) { int bh = Math.round((r.h - 8) * li); g.fillGradient(x, y + r.h / 2 - bh / 2, x + 2, y + r.h / 2 + bh / 2, Draw.ACCENT, Draw.ACCENT2); }
        icon(g, e.icon, x + 6, y + 4, 1 + .16f * h); if (!act) g.fill(x + 6, y + 4, x + 22, y + 20, base & 0xFFFFFF | 0xA0000000);
        int room = w - 28 - (e.kind == Kind.TOGGLE ? 58 : e.kind == Kind.COLOR ? 116 : e.kind == Kind.RANGE ? 92 : 72); String desc = e.title.startsWith("Version ") ? Update.status : e.desc.equals("Media") ? Media.info() : e.desc.startsWith("Struktur:") ? Finder.info(Finder.Kind.valueOf(e.desc.substring(9))) : e.desc;
        if (e.kind == Kind.KEY) { String x2 = conflict(e.key); if (x2 != null) desc = "Doppelt belegt: " + x2; }
        g.drawString(font, font.plainSubstrByWidth(Eng.t(e.title), room), x + 28, y + 4, act ? Draw.TEXT : 0xFF6B7280, false); g.drawString(font, font.plainSubstrByWidth(desc, room), x + 28, y + 14, !act ? 0xFF4B5563 : e.kind == Kind.KEY && desc != e.desc ? 0xFFFFD54F : Draw.MUTED, false);
        switch (e.kind) {
            case TOGGLE -> { float a = ease("t" + r.id, e.get.getAsBoolean() ? 1 : 0); int sx = right - 33; if (act && a > 0) for (int i = 1; i < 3; i++) Draw.round(g, sx - i, y + 6 - i, 26 + 2 * i, 13 + 2 * i, Draw.alpha(Draw.ACCENT, .13f * a)); if (act) Draw.grad(g, sx, y + 6, 26, 13, Draw.mix(0xFF4B5563, Draw.hover2(), a), Draw.mix(0xFF4B5563, Draw.hover(), a)); else Draw.round(g, sx, y + 6, 26, 13, 0xFF2A303A); Draw.round(g, sx + 1 + Math.round(13 * a), y + 7, 11, 11, act ? 0xFFFFFFFF : 0xFF6B7280); boolean on = e.get.getAsBoolean(); String s = on ? "AN" : "AUS"; g.drawString(font, s, sx - 4 - font.width(s), y + 9, on && act ? Draw.ACCENT : 0xFF9AA3AF, false); }
            case BUTTON, KEY -> { boolean wait = e.key != null && e.key == waiting; String s = e.kind == Kind.KEY ? wait ? "Drücke …" : PvpMod.name(e.key) : e.button.get(); if (!act || wait) Draw.round(g, right - 66, y + 4, 60, 17, act ? 0xFFB7791F : 0xFF2A303A); else Draw.grad(g, right - 66, y + 4, 60, 17, Draw.mix(Draw.dark(), Draw.hover(), h), Draw.mix(Draw.dark2(), Draw.hover2(), h)); float z = Math.min(1, Math.max(.75f, 55f / Math.max(1, font.width(s)))); g.pose().pushMatrix(); g.pose().translate(right - 36, y + 13); g.pose().scale(z, z); Draw.center(g, font, font.plainSubstrByWidth(s, (int) (56 / z)), 0, -4, act ? Draw.on() : 0xFF6B7280); g.pose().popMatrix(); }
            case RANGE -> { int v = Config.get().ranges[e.cat]; for (int i = 0; i < 2; i++) { int bx = i == 0 ? right - 86 : right - 23; Draw.round(g, bx, y + 4, 17, 17, hot && mx >= bx && mx < bx + 17 ? Draw.hover() : 0xFF2A303A); Draw.center(g, font, i == 0 ? "–" : "+", bx + 9, y + 9, Draw.on()); } Draw.center(g, font, v <= 0 ? "immer" : v + " m", right - 46, y + 9, 0xFF000000 | Waypoint.CAT_COLORS[e.cat]); }
            case COLOR -> { for (int i = -1; i < Draw.THEMES.length; i++) { int bx = right - 98 + i * 16; if (Config.get().color == i) Draw.round(g, bx - 2, y + 4, 16, 16, 0xFFFFFFFF); if (i < 0) Draw.grad(g, bx, y + 6, 12, 12, 0xFF000000 | Look.now().a(), 0xFF000000 | Look.now().b()); else Draw.round(g, bx, y + 6, 12, 12, 0xFF000000 | Draw.THEMES[i]); } }
            case DESIGN -> { }
        }
    }
    /** Karte, die das Design schon zeigt: seine Farben und seine Bewegung. */
    private void design(GuiGraphics g, Entry e, int x, int y, int w, int h, float hot, boolean lit) {
        Look l = Look.ALL[e.cat]; int a = l.a(), b = l.b(); if (l.fx() == 7) { float t = c().anim ? Util.getMillis() % 6000 / 6000f : 0; a = Mth.hsvToRgb(t, .6f, 1); b = Mth.hsvToRgb((t + .5f) % 1, .6f, 1); }
        if (lit || hot > 0) Draw.grad(g, x, y, w, h, Draw.alpha(a, lit ? 1 : hot * .7f), Draw.alpha(b, lit ? 1 : hot * .7f)); Draw.grad(g, x + 1, y + 1, w - 2, h - 2, 0xFF000000 | l.side(), 0xFF000000 | Draw.mix(l.top(), b, .3f));
        int ka = Draw.ACCENT, kb = Draw.ACCENT2; Draw.ACCENT = 0xFF000000 | a; Draw.ACCENT2 = 0xFF000000 | b; int vx = x + 40 + Math.max(font.width(e.desc), font.width(e.title)); g.enableScissor(vx, Math.max(y + 1, top()), x + w - 2, Math.min(y + h - 1, top() + listH())); l.scene(g, vx, y + 1, x + w - 2 - vx, h - 2, .9f, 16); Draw.side(g, vx, y + 1, 24, h - 2, 0xFF000000 | Draw.mix(l.side(), Draw.mix(l.top(), b, .3f), (vx - x) / (float) w), 0xFFFFFF & Draw.mix(l.side(), Draw.mix(l.top(), b, .3f), (vx - x + 24) / (float) w)); g.disableScissor(); Draw.ACCENT = ka; Draw.ACCENT2 = kb;
        icon(g, e.icon, x + 6, y + 4, 1 + .16f * hot); g.drawString(font, e.title, x + 28, y + 4, 0xFF000000 | Draw.mix(a, 0xFFFFFF, .3f), false); g.drawString(font, e.desc, x + 28, y + 14, Draw.SOFT, false);
        String s = lit ? "AKTIV" : hot > .3f ? "Wählen" : ""; if (!s.isEmpty()) { int n = font.width(s) + 10; Draw.grad(g, x + w - n - 6, y + 5, n, 15, 0xFF000000 | Draw.mix(0, a, .6f), 0xFF000000 | Draw.mix(0, b, .6f)); g.drawString(font, s, x + w - n - 1, y + 9, 0xFFFFFFFF, false); }
    }
    private String conflict(KeyMapping k) { if (k.isUnbound()) return null; for (KeyMapping o : minecraft.options.keyMappings) if (o != k && !o.getName().startsWith("key.debug") && k.same(o)) return Component.translatable(o.getName()).getString(); return null; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) {
        waiting = null; if (super.mouseClicked(e, d)) return true; setFocused(null); search.setFocused(false); if (e.button() == 1) { Row q = rowAt(e.x(), e.y()); if (q != null && q.e != null && q.e.kind == Kind.BUTTON && q.e.set != null) { q.e.set.accept(false); Config.save(); click(); if (minecraft.screen == this) reload(); return true; } if (q != null && q.e != null && q.e.kind != Kind.DESIGN) { String n = q.e.title; if (c().favs.remove(n)) PvpMod.msg("Kein Favorit mehr: " + n); else { c().favs.add(0, n); while (c().favs.size() > 30) c().favs.remove(30); PvpMod.msg("Favorit: " + n); } Config.save(); click(); if (!query.isBlank()) reload(); return true; } } if (e.button() != 0) return false; if (Robot.click(e.x(), e.y(), px, py, pw)) { click(); return true; } int hi = hintAt(e.x(), e.y()); if (hi >= 0) { find(HINTS[hi]); setFocused(search); search.setFocused(true); return true; }
        int ft = footAt(e.x(), e.y()); if (ft >= 0) { if (ft < 2) Look.set(Look.index() + (ft == 0 ? -1 : 1)); else { if (c().music == 0 || c().volume <= 0) { c().music = 1; c().volume = Math.max(20, c().volume); } else c().music = 0; Config.save(); } click(); return true; }
        if (sideMax() > 0 && e.x() >= px + SIDE - 7 && e.x() < px + SIDE && e.y() >= py + 47 && e.y() < py + 47 + sideH()) { int[] b = sideBar(); drag = 1; grab = e.y() >= b[0] && e.y() < b[0] + b[1] ? e.y() - b[0] : b[1] / 2.0; mouseDragged(e, 0, 0); return true; }
        if (total > listH() && e.x() >= px + pw - 9 && e.x() < px + pw - 2 && e.y() >= top() && e.y() < top() + listH()) { int[] b = listBar(); drag = 2; grab = e.y() >= b[0] && e.y() < b[0] + b[1] ? e.y() - b[0] : b[1] / 2.0; mouseDragged(e, 0, 0); return true; }
        int t = tabAt(e.x(), e.y()); if (t >= 0) { if (t != open || !query.isBlank()) shown = Util.getMillis(); open = t; reveal(); query = ""; search.setValue(""); target = scroll = 0; click(); layout(); return true; }
        Row r = rowAt(e.x(), e.y()); if (r == null) return false; Config c = Config.get();
        if (r.e == null) { if (query.isBlank()) { if (!c.closed.remove(r.id)) c.closed.add(r.id); Config.save(); layout(); click(); } return true; }
        if (!r.e.on) return true; int right = left() + listW(); double x = e.x();
        switch (r.e.kind) {
            case TOGGLE -> { c.recent.remove(r.e.title); c.recent.add(0, r.e.title); while (c.recent.size() > 12) c.recent.remove(12); r.e.set.accept(!r.e.get.getAsBoolean()); if (r.e.title.equals("Sofort ausführen")) reload(); }
            case BUTTON -> r.e.run.run();
            case KEY -> waiting = r.e.key;
            case RANGE -> { if (x >= right - 86 && x < right - 69) Waypoint.step(r.e.cat, -1); else if (x >= right - 23 && x < right - 6) Waypoint.step(r.e.cat, 1); else return true; }
            case COLOR -> { int i = (int) Math.floor((x - (right - 100)) / 16); if (i < -1 || i >= Draw.THEMES.length) return true; c.color = i; }
            case DESIGN -> Look.set(r.e.cat);
        }
        click(); Config.save(); return true;
    }
    private void click() { minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1)); }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) {
        if (drag == 1) { int h = sideH(); side = sideTarget = (float) Mth.clamp((e.y() - grab - py - 47) / Math.max(1, h - sideBar()[1]) * sideMax(), 0, sideMax()); return true; }
        if (drag == 2) { int h = listH(); scroll = target = (float) Mth.clamp((e.y() - grab - top()) / Math.max(1, h - listBar()[1]) * (total - h), 0, Math.max(0, total - h)); return true; } return super.mouseDragged(e, a, b);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) { drag = 0; return super.mouseReleased(e); }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { if (mx >= px && mx < px + SIDE) { sideTarget = Mth.clamp(sideTarget - (float) v * STEP, 0, sideMax()); return true; } target = Mth.clamp(target - (float) v * CARD, 0, Math.max(0, total - listH())); return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        if (waiting != null) { if (e.key() != InputConstants.KEY_ESCAPE) { waiting.setKey(InputConstants.getKey(e)); KeyMapping.resetMapping(); minecraft.options.save(); } waiting = null; return true; }
        if (search.isFocused()) { if (e.key() == InputConstants.KEY_ESCAPE) { search.setValue(""); search.setFocused(false); setFocused(null); return true; } return super.keyPressed(e); }
        if (PvpMod.MENU.matches(e)) { onClose(); return true; } return super.keyPressed(e);
    }
    @Override public void onClose() { query = ""; super.onClose(); }
    /** In einer Überlebenswelt erst nachfragen. */
    private void rod(boolean nuke) { if (minecraft.player.isCreative()) Arena.give(nuke); else minecraft.setScreen(new SureScreen(this, "Kanone nehmen?", "Ja, nehmen", () -> Arena.give(nuke), "Sie sprengt echte Löcher in deine Welt.", "Das lässt sich nicht rückgängig machen!")); }
    private Entry plans(Item i, String n, int cat, String sub) { int c = sub == null ? Catalog.count(cat) : Catalog.subs(cat).get(sub); return button(i, n, c + " Stück", () -> "Ansehen", () -> minecraft.setScreen(new CatalogScreen(this, cat, sub)), true); }
private static final Item[] TI = {Items.GRASS_BLOCK, Items.DEEPSLATE_TILES, Items.ENDER_PEARL, Items.TNT_MINECART, Items.SLIME_BLOCK, Items.POINTED_DRIPSTONE, Items.SAND, Items.TRAPPED_CHEST, Items.SNOW_BLOCK, Items.OAK_FENCE};
    private List<Sub> traps() { boolean can = minecraft.level != null && !Plan.locked(); Entry[] e = new Entry[TI.length]; for (int i = 0; i < e.length; i++) e[i] = plans(TI[i], Traps.SUBS[i], 0, Traps.SUBS[i]); return List.of(sub("Finden", button(Items.SPYGLASS, "Bereich scannen", "50 Blöcke in jede Richtung, Taste " + PvpMod.name(PvpMod.SCAN), () -> "Scannen", () -> Catalog.startScan(minecraft), can), button(Items.ARMOR_STAND, "Traps testen", "Gegen Netherite und 2 Totems", () -> "Testen", () -> minecraft.setScreen(new CatalogScreen(this, 0, null)), true), button(Items.GOLDEN_SHOVEL, "Fläche markieren", "Zeigt die besten Fallen dafür", () -> "Start", () -> Plan.mark(0), can), plans(Items.BOOKSHELF, "Alle Traps", 0, null)), sub("Arten", e)); }
}
