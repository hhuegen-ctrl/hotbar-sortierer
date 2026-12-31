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
    enum Kind { TOGGLE, BUTTON, RANGE, KEY, COLOR }
    private record Entry(Kind kind, Item icon, String title, String desc, BooleanSupplier get, Consumer<Boolean> set, Supplier<String> button, Runnable run, int cat, KeyMapping key, boolean on) {}
    private record Sub(String name, List<Entry> list) {}
    private record Group(String name, Item icon, String desc, List<Sub> subs) { Stream2 count() { int on = 0, all = 0; for (Sub s : subs) for (Entry e : s.list) if (e.kind == Kind.TOGGLE) { all++; if (e.get.getAsBoolean()) on++; } return new Stream2(on, all); } }
    private record Stream2(int on, int all) {}
    private record Row(int y, int h, String id, Sub sub, Entry e) {}
    static int open; private static String query = ""; private static final Map<Item, ItemStack> STACKS = new HashMap<>(); private final Map<String, Float> anim = new HashMap<>();
    private List<Group> groups = List.of(); private List<Row> rows = new ArrayList<>(); private int total; private float scroll, target; private long last = Util.getMillis(); private float dt; private EditBox search; private KeyMapping waiting; private boolean bar;
    MenuScreen() { super(null, "PvP-Mod", 420, 254); }
    private static Entry toggle(Item i, String t, String d, BooleanSupplier g, Consumer<Boolean> s, boolean on) { return new Entry(Kind.TOGGLE, i, t, d, g, s, null, null, -1, null, on); }
    private static Entry button(Item i, String t, String d, Supplier<String> b, Runnable r, boolean on) { return new Entry(Kind.BUTTON, i, t, d, null, null, b, r, -1, null, on); }
    private static Entry range(int cat, Item i) { return new Entry(Kind.RANGE, i, Waypoint.CATS[cat], "Sichtbar bis", null, null, null, null, cat, null, true); }
    private static Entry key(Item i, String t, String d, KeyMapping k) { return new Entry(Kind.KEY, i, t, d, null, null, null, null, -1, k, true); }
    private static Sub sub(String n, Entry... e) { return new Sub(n, List.of(e)); }
    static ItemStack stack(Item i) { return STACKS.computeIfAbsent(i, ItemStack::new); }
    private List<Group> build() {
        Config c = Config.get(); boolean own = minecraft.hasSingleplayerServer(); String ip = Waypoints.serverIp();
        return List.of(
            new Group("PvP-Anzeige", Items.DIAMOND_SWORD, "Alles Wichtige im Kampf auf einen Blick", List.of(
                sub("Leben",
                    toggle(Items.DIAMOND_SWORD, "PvP-Anzeige", "Leben und Hunger oben links", () -> c.hud, v -> { c.hud = v; reload(); }, true),
                    button(Items.GOLDEN_APPLE, "Herzen-Zahl", "Deine Herzen über der Hotbar", () -> new String[]{"AUS", "KLEIN", "GROSS"}[c.hearts], () -> c.hearts = (c.hearts + 1) % 3, true),
                    button(Items.REDSTONE_BLOCK, "Roter Bildschirm", "Warnt dich bei wenig Leben", () -> c.redBelow == 0 ? "AUS" : "unter " + c.redBelow, () -> c.redBelow = c.redBelow >= 8 ? 0 : c.redBelow + 1, true),
                    toggle(Items.POTION, "Trank-Effekte", "Deine Effekte mit Restzeit", () -> c.effects, v -> c.effects = v, c.hud),
                    toggle(Items.GLASS_BOTTLE, "Partikel ausblenden", "Keine Trank-Partikel an dir selbst", () -> c.hideParticles, v -> c.hideParticles = v, true)),
                sub("Ausrüstung",
                    toggle(Items.DIAMOND_CHESTPLATE, "Rüstung", "Helm bis Schuhe mit Haltbarkeit", () -> c.armor, v -> c.armor = v, c.hud),
                    toggle(Items.TOTEM_OF_UNDYING, "Hände", "Beide Hände, Haltbarkeit und Anzahl", () -> c.hands, v -> c.hands = v, c.hud),
                    toggle(Items.ENDER_PEARL, "Abklingzeiten", "Perle, Windstoß, Schild unterm Fadenkreuz", () -> c.cooldowns, v -> c.cooldowns = v, true)),
                sub("Warnungen",
                    toggle(Items.TOTEM_OF_UNDYING, "Totem-Warnung", "Wenn Totems fehlen oder ausgehen", () -> c.totemWarn, v -> c.totemWarn = v, true),
                    toggle(Items.ANVIL, "Haltbarkeits-Warnung", "Meldet, wenn etwas unter 10 % fällt", () -> c.warn, v -> c.warn = v, true),
                    toggle(Items.BELL, "Effekt läuft ab", "Ton 10 Sekunden vorher", () -> c.effectSound, v -> c.effectSound = v, true)),
                sub("Infos",
                    toggle(Items.FILLED_MAP, "Koordinaten", "Deine Position X, Y, Z", () -> c.coords, v -> c.coords = v, c.hud),
                    toggle(Items.SPYGLASS, "FPS", "Bilder pro Sekunde", () -> c.fps, v -> c.fps = v, c.hud),
                    toggle(Items.ENDER_PEARL, "Ping", "Verbindung zum Server in ms", () -> c.ping, v -> c.ping = v, c.hud),
                    toggle(Items.ARROW, "Blickrichtung", "Norden, Osten, Süden oder Westen", () -> c.facing, v -> c.facing = v, c.hud),
                    toggle(Items.CLOCK, "Uhrzeit", "Die echte Uhrzeit", () -> c.clock, v -> c.clock = v, c.hud)))),
            new Group("Waypoints", Items.COMPASS, "Markierte Orte in der Welt", List.of(
                sub("Allgemein",
                    button(Items.WRITABLE_BOOK, "Alle Waypoints", Waypoints.all().size() + " gespeichert, bearbeiten", () -> "Öffnen", () -> minecraft.setScreen(new ListScreen(this)), true),
                    toggle(Items.COMPASS, "Waypoints", "Alle Markierungen ein oder aus", () -> c.waypoints, v -> { c.waypoints = v; reload(); }, true),
                    toggle(Items.NAME_TAG, "Namen anzeigen", "Name und Entfernung über dem Ort", () -> c.labels, v -> c.labels = v, c.waypoints),
                    toggle(Items.GLASS, "Durch Wände sichtbar", "Auch wenn Blöcke davor sind", () -> c.throughWalls, v -> c.throughWalls = v, c.waypoints)),
                sub("Automatisch", toggle(Items.SKELETON_SKULL, "Todespunkt", "Merkt sich, wo du stirbst, mit Uhr", () -> c.deathPoint, v -> c.deathPoint = v, true)),
                sub("Reichweite", range(0, Items.RED_BED), range(1, Items.BRICKS), range(2, Items.TNT)))),
            new Group("Drohne", Items.ELYTRA, "Herumfliegen und Blöcke markieren", List.of(
                sub("Drohne",
                    button(Items.ELYTRA, Marker.droneAllowed() ? "Drohne starten" : "Markieren starten", "Taste " + PvpMod.name(PvpMod.MARK), () -> "Start", () -> { minecraft.setScreen(null); Marker.start(); }, true),
                    toggle(Items.SHIELD, own ? "Drohne in deiner Welt" : "Drohne auf diesem Server", own ? "In eigenen Welten immer erlaubt" : "Nur, wenn die Regeln es erlauben", Marker::droneAllowed, v -> { if (ip == null) return; if (v) minecraft.setScreen(new DroneScreen(this, ip)); else c.droneServers.remove(ip); }, !own && ip != null)))),
            new Group("Freunde", Items.PLAYER_HEAD, "Sieh, wie es deinen Freunden geht", List.of(
                sub("Verbindung",
                    button(Items.PLAYER_HEAD, "Freunde verwalten", Friends.data().list.size() + " Freunde, hinzufügen und auswählen", () -> "Öffnen", () -> minecraft.setScreen(new FriendsScreen(this)), true),
                    toggle(Items.LEAD, "Freunde anzeigen", "Zeigt sie und teilt deine Werte", () -> c.friends, v -> { c.friends = v; Friends.refresh(); reload(); }, true),
                    toggle(Items.FILLED_MAP, "Koordinaten teilen", "Freunde sehen, wo du bist", () -> c.shareCoords, v -> c.shareCoords = v, c.friends)),
                sub("Was du von ihnen siehst",
                    toggle(Items.ENDER_EYE, "Als Waypoint", "Bewegt sich mit, auch durch Wände", () -> c.friendMarks, v -> c.friendMarks = v, c.friends),
                    toggle(Items.COMPASS, "Ihre Waypoints", "Die sie mit dir teilen", () -> c.friendWaypoints, v -> c.friendWaypoints = v, c.friends),
                    toggle(Items.GLOWSTONE_DUST, "Zeichen", "Taste " + PvpMod.name(PvpMod.PING) + ": zeigt allen eine Stelle", () -> c.pings, v -> c.pings = v, c.friends),
                    toggle(Items.BELL, "Hilfe-Alarm", "Wenn ein Freund unter 4 Herzen hat", () -> c.helpAlarm, v -> c.helpAlarm = v, c.friends),
                    toggle(Items.GOLDEN_APPLE, "Goldene Äpfel", "Wie viele deine Freunde haben", () -> c.friendApples, v -> c.friendApples = v, c.friends),
                    toggle(Items.POTION, "Effekte", "Die 3 wichtigsten mit Restzeit", () -> c.friendFx, v -> c.friendFx = v, c.friends)))),
            new Group("Leistung", Items.REDSTONE, "Mehr FPS herausholen", List.of(
                sub("Grafik", button(Items.FIREWORK_ROCKET, "FPS-Boost", new String[]{"Deine eigenen Einstellungen", "Ohne Wolken, Sichtweite bis 12", "Volles Tempo, Sichtweite bis 8"}[c.boost], () -> Boost.NAMES[c.boost], () -> { c.boost = (c.boost + 1) % 3; Boost.apply(c.boost); reload(); }, true)),
                sub("Updates",
                    toggle(Items.HOPPER, "Selbst-Update", "Holt neue Versionen von GitHub", () -> c.autoUpdate, v -> { c.autoUpdate = v; if (v) Update.check(true); }, true),
                    button(Items.PAPER, "Version " + Update.version(), Update.status, () -> "Prüfen", () -> { Update.check(true); reload(); }, true)))),
            new Group("Aussehen", Items.PAINTING, "Farbe, Platz und Größe", List.of(
                sub("Farbe", new Entry(Kind.COLOR, Items.BRUSH, "Farbe der Mod", "Für Menü und Anzeigen", null, null, null, null, -1, null, true)),
                sub("Anzeigen",
                    button(Items.ITEM_FRAME, "Verschieben und Größe", "Mit Maus und Mausrad anpassen", () -> "Öffnen", () -> minecraft.setScreen(new LayoutScreen(this)), c.hud || c.friends),
                    button(Items.BARRIER, "Zurücksetzen", "Alle Anzeigen an den alten Platz", () -> "Reset", () -> { c.hudPos = new Layout(0, 0); c.fxPos = new Layout(1, 0); c.friendPos = Config.friendDefault(); }, true)))),
            new Group("Tasten", Items.TRIPWIRE_HOOK, "Klicke und drücke dann die neue Taste", List.of(
                sub("Tasten",
                    key(Items.BOOK, "Menü öffnen", "Dieses Menü", PvpMod.MENU), key(Items.ELYTRA, "Drohne / Markieren", "Starten und beenden", PvpMod.MARK), key(Items.COMPASS, "Waypoints ein/aus", "Schnell alle verstecken", PvpMod.WP), key(Items.GLOWSTONE_DUST, "Zeichen setzen", "Zeigt Freunden eine Stelle", PvpMod.PING)))));
    }
    private void reload() { groups = build(); layout(); }
    @Override protected void init() {
        pw = Math.min(420, width - 8); ph = Math.min(254, height - 6); place(); open = Mth.clamp(open, 0, 6);
        search = new EditBox(font, px + 24, py + 30, SIDE - 34, 10, Component.literal("Suchen")); search.setBordered(false); search.setMaxLength(24); search.setValue(query); search.setHint(Component.literal("Suchen …").withColor(0x6B7280));
        search.setResponder(s -> { if (!s.equals(query)) { query = s; target = scroll = 0; layout(); } }); addRenderableWidget(search); reload();
    }
    private int left() { return px + SIDE + 6; } private int listW() { return pw - SIDE - 16; } private int top() { return py + 46; } private int listH() { return ph - 54; }
    /** Zeilen berechnen: Kopf jeder Untergruppe, darunter die Karten, falls sie offen ist. */
    private void layout() {
        rows = new ArrayList<>(); int y = 0; String q = query.strip().toLowerCase(Locale.ROOT); Set<String> closed = Config.get().closed;
        for (int i = 0; i < groups.size(); i++) { Group g = groups.get(i); if (q.isEmpty() && i != open) continue;
            for (Sub s : g.subs) {
                List<Entry> l = q.isEmpty() ? s.list : s.list.stream().filter(e -> (e.title + " " + e.desc + " " + s.name + " " + g.name).toLowerCase(Locale.ROOT).contains(q)).toList(); if (l.isEmpty()) continue;
                String id = g.name + "/" + s.name; rows.add(new Row(y, HEAD, id, new Sub(q.isEmpty() ? s.name : g.name + "  ›  " + s.name, l), null)); y += HEAD;
                if (!q.isEmpty() || !closed.contains(id)) for (Entry e : l) { rows.add(new Row(y, CARD - 3, id + "/" + e.title, null, e)); y += CARD; } y += 4;
            } }
        total = Math.max(0, y - 4); target = Mth.clamp(target, 0, Math.max(0, total - listH()));
    }
    private float ease(String id, float to) { float v = anim.getOrDefault(id, to); v += (to - v) * Math.min(1, dt * 14); if (Math.abs(v - to) < .01f) v = to; anim.put(id, v); return v; }
    private static int mix(int a, int b, float t) { int r = 0; for (int s = 0; s < 32; s += 8) { int x = a >>> s & 255, y = b >>> s & 255; r |= Math.round(x + (y - x) * t) << s; } return r; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
        long now = Util.getMillis(); dt = Math.min(.1f, (now - last) / 1000f); last = now; scroll += (target - scroll) * Math.min(1, dt * 16); if (Math.abs(scroll - target) < .3f) scroll = target;
        g.fill(0, 0, width, height, 0x70000000); Draw.round(g, px - 1, py - 1, pw + 2, ph + 2, Draw.alpha(Draw.ACCENT, .35f)); Draw.round(g, px, py, pw, ph, 0xFF12161C); Draw.round(g, px, py, SIDE, ph, 0xFF0B0E13);
        g.renderItem(stack(Items.NETHERITE_SWORD), px + 7, py + 6); g.drawString(font, "PvP-Mod", px + 27, py + 10, Draw.TEXT, false);
        Draw.round(g, px + 6, py + 26, SIDE - 12, 16, search.isFocused() ? 0xFF222A34 : 0xFF181D25); g.renderOutline(px + 11, py + 31, 5, 5, Draw.MUTED); g.fill(px + 16, py + 36, px + 18, py + 38, Draw.MUTED);
        for (int i = 0; i < groups.size(); i++) {
            Group o = groups.get(i); int x = px + 6, y = tabY(i); boolean sel = i == open && query.isBlank(), hov = tabAt(mx, my) == i; float a = ease("tab" + i, sel ? 1 : hov ? .35f : 0);
            if (a > 0) { Draw.round(g, x, y, SIDE - 12, 24, Draw.alpha(Draw.ACCENT, .24f * a)); int h = Math.round(16 * (sel ? a : 0)); if (h > 0) g.fill(x, y + 12 - h / 2, x + 2, y + 12 + h / 2, Draw.ACCENT); }
            g.renderItem(stack(o.icon), x + 6, y + 4); g.drawString(font, o.name, x + 27, y + 8, sel ? Draw.TEXT : 0xFFC5CBD3, false);
        }
        Group o = groups.get(open); boolean s = !query.isBlank(); String head = s ? "Suche" : o.name;
        g.pose().pushMatrix(); g.pose().translate(left() + 2, py + 9); g.pose().scale(1.4f, 1.4f); g.drawString(font, head, 0, 0, Draw.TEXT, false); g.pose().popMatrix();
        long found = rows.stream().filter(r -> r.e != null).count(); g.drawString(font, s ? found + (found == 1 ? " Treffer" : " Treffer") + " für „" + query.strip() + "“" : o.desc, left() + 2, py + 26, Draw.MUTED, false); g.fill(left() + 2, py + 39, px + pw - 10, py + 40, Draw.LINE);
        Stream2 n = o.count(); if (!s && n.all > 1) { String c = n.on + " von " + n.all + " an"; int w = font.width(c) + 10; Draw.round(g, px + pw - 10 - w, py + 8, w, 14, Draw.alpha(Draw.ACCENT, .22f)); g.drawString(font, c, px + pw - 5 - w, py + 11, Draw.ACCENT, false); }
        if (rows.isEmpty()) g.drawCenteredString(font, "Nichts gefunden", left() + listW() / 2, top() + 40, Draw.MUTED);
        g.enableScissor(left(), top(), left() + listW(), top() + listH());
        Row hot = rowAt(mx, my); for (Row r : rows) { int y = top() + r.y - Math.round(scroll); if (y + r.h < top() || y > top() + listH()) continue; if (r.e == null) header(g, r, y, r == hot); else card(g, r, y, r == hot, mx); }
        g.disableScissor();
        if (total > listH()) { int h = listH(), b = Math.max(16, h * h / total), y = top() + Math.round((h - b) * scroll / (total - h)); g.fill(px + pw - 7, top(), px + pw - 5, top() + h, 0x18FFFFFF); g.fill(px + pw - 7, y, px + pw - 5, y + b, Draw.ACCENT); }
    }
    private int tabY(int i) { return py + 47 + i * Math.min(26, (ph - 54) / 7); }
    private int tabAt(double mx, double my) { if (mx < px + 6 || mx >= px + SIDE - 6) return -1; for (int i = 0; i < groups.size(); i++) if (my >= tabY(i) && my < tabY(i) + 24) return i; return -1; }
    private Row rowAt(double mx, double my) { if (mx < left() || mx >= left() + listW() || my < top() || my >= top() + listH()) return null; double y = my - top() + Math.round(scroll); for (Row r : rows) if (y >= r.y && y < r.y + r.h) return r; return null; }
    private void header(GuiGraphics g, Row r, int y, boolean hot) {
        boolean isOpen = !query.isBlank() || !Config.get().closed.contains(r.id); int x = left() + 4, c = hot ? Draw.TEXT : Draw.ACCENT;
        if (isOpen) for (int i = 0; i < 3; i++) g.fill(x + i, y + 7 + i, x + 6 - i, y + 8 + i, c); else for (int i = 0; i < 3; i++) g.fill(x + 1 + i, y + 5 + i, x + 2 + i, y + 11 - i, c);
        g.drawString(font, r.sub.name, x + 11, y + 5, c, false); int n = r.sub.list.size(); String s = isOpen ? "" : n + (n == 1 ? " Fähigkeit" : " Fähigkeiten"); int w = font.width(s); g.drawString(font, s, left() + listW() - 4 - w, y + 5, Draw.MUTED, false);
        int a = x + 17 + font.width(r.sub.name), b = left() + listW() - 4 - (w > 0 ? w + 6 : 0); if (b > a) g.fill(a, y + 9, b, y + 10, 0x18FFFFFF);
    }
    private void card(GuiGraphics g, Row r, int y, boolean hot, int mx) {
        Entry e = r.e; int x = left(), w = listW(), right = x + w; boolean act = e.on; float h = ease("h" + r.id, hot && act ? 1 : 0);
        Draw.round(g, x, y, w, r.h, mix(0xFF1A2028, 0xFF28313D, h)); g.renderItem(stack(e.icon), x + 6, y + 4); if (!act) g.fill(x + 6, y + 4, x + 22, y + 20, 0xA01A2028);
        int room = w - 28 - (e.kind == Kind.TOGGLE ? 58 : e.kind == Kind.COLOR ? 104 : e.kind == Kind.RANGE ? 92 : 72); String desc = e.title.startsWith("Version ") ? Update.status : e.desc;
        if (e.kind == Kind.KEY) { String x2 = conflict(e.key); if (x2 != null) desc = "Doppelt belegt: " + x2; }
        g.drawString(font, font.plainSubstrByWidth(e.title, room), x + 28, y + 4, act ? Draw.TEXT : 0xFF6B7280, false); g.drawString(font, font.plainSubstrByWidth(desc, room), x + 28, y + 14, !act ? 0xFF4B5563 : e.kind == Kind.KEY && desc != e.desc ? 0xFFFFD54F : Draw.MUTED, false);
        switch (e.kind) {
            case TOGGLE -> { float a = ease("t" + r.id, e.get.getAsBoolean() ? 1 : 0); int sx = right - 33; Draw.round(g, sx, y + 6, 26, 13, act ? mix(0xFF4B5563, 0xFF2FA866, a) : 0xFF2A303A); Draw.round(g, sx + 1 + Math.round(13 * a), y + 7, 11, 11, act ? 0xFFFFFFFF : 0xFF6B7280); boolean on = e.get.getAsBoolean(); String s = on ? "AN" : "AUS"; g.drawString(font, s, sx - 4 - font.width(s), y + 9, on && act ? 0xFF7BE38B : 0xFF9AA3AF, false); }
            case BUTTON, KEY -> { boolean wait = e.key != null && e.key == waiting; String s = e.kind == Kind.KEY ? wait ? "Drücke …" : PvpMod.name(e.key) : e.button.get(); Draw.round(g, right - 66, y + 4, 60, 17, !act ? 0xFF2A303A : wait ? 0xFFB7791F : mix(Draw.dark(), Draw.hover(), h)); g.drawCenteredString(font, font.plainSubstrByWidth(s, 56), right - 36, y + 9, act ? Draw.TEXT : 0xFF6B7280); }
            case RANGE -> { int v = Config.get().ranges[e.cat]; for (int i = 0; i < 2; i++) { int bx = i == 0 ? right - 86 : right - 23; Draw.round(g, bx, y + 4, 17, 17, hot && mx >= bx && mx < bx + 17 ? Draw.hover() : 0xFF2A303A); g.drawCenteredString(font, i == 0 ? "–" : "+", bx + 9, y + 9, Draw.TEXT); } g.drawCenteredString(font, v <= 0 ? "immer" : v + " m", right - 46, y + 9, 0xFF000000 | Waypoint.CAT_COLORS[e.cat]); }
            case COLOR -> { for (int i = 0; i < Draw.THEMES.length; i++) { int bx = right - 100 + i * 16; if (Config.get().theme == i) Draw.round(g, bx - 2, y + 4, 16, 16, 0xFFFFFFFF); Draw.round(g, bx, y + 6, 12, 12, 0xFF000000 | Draw.THEMES[i]); } }
        }
    }
    private String conflict(KeyMapping k) { if (k.isUnbound()) return null; for (KeyMapping o : minecraft.options.keyMappings) if (o != k && !o.getName().startsWith("key.debug") && k.same(o)) return Component.translatable(o.getName()).getString(); return null; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) {
        waiting = null; if (super.mouseClicked(e, d)) return true; setFocused(null); search.setFocused(false); if (e.button() != 0) return false;
        int t = tabAt(e.x(), e.y()); if (t >= 0) { open = t; query = ""; search.setValue(""); target = scroll = 0; click(); layout(); return true; }
        Row r = rowAt(e.x(), e.y()); if (r == null) return false; Config c = Config.get();
        if (r.e == null) { if (query.isBlank()) { if (!c.closed.remove(r.id)) c.closed.add(r.id); Config.save(); layout(); click(); } return true; }
        if (!r.e.on) return true; int right = left() + listW(); double x = e.x();
        switch (r.e.kind) {
            case TOGGLE -> r.e.set.accept(!r.e.get.getAsBoolean());
            case BUTTON -> r.e.run.run();
            case KEY -> waiting = r.e.key;
            case RANGE -> { if (x >= right - 86 && x < right - 69) Waypoint.step(r.e.cat, -1); else if (x >= right - 23 && x < right - 6) Waypoint.step(r.e.cat, 1); else return true; }
            case COLOR -> { int i = (int) Math.floor((x - (right - 102)) / 16); if (i < 0 || i >= Draw.THEMES.length) return true; c.theme = i; Draw.theme(i); }
        }
        click(); Config.save(); return true;
    }
    private void click() { minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1)); }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { target = Mth.clamp(target - (float) v * CARD, 0, Math.max(0, total - listH())); return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        if (waiting != null) { if (e.key() != InputConstants.KEY_ESCAPE) { waiting.setKey(InputConstants.getKey(e)); KeyMapping.resetMapping(); minecraft.options.save(); } waiting = null; return true; }
        if (search.isFocused()) { if (e.key() == InputConstants.KEY_ESCAPE) { search.setValue(""); search.setFocused(false); setFocused(null); return true; } return super.keyPressed(e); }
        if (PvpMod.MENU.matches(e)) { onClose(); return true; } return super.keyPressed(e);
    }
    @Override public void onClose() { query = ""; super.onClose(); }
}
