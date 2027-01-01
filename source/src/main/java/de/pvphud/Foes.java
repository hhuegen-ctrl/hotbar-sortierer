package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.*;
/** Notizen zu Gegnern und die Revanche-Liste. Alles bleibt nur auf diesem PC. */
class Foes extends Panel {
    static class Foe { String name = "", text = ""; } static class Data { Map<String, Foe> map = new TreeMap<>(); Map<String, Long> off = new TreeMap<>(); }
    private static final java.nio.file.Path FILE = Config.DIR.resolve("gegner.json"); private static Data data; private static final Map<String, Long> told = new HashMap<>();
    static Data data() { if (data == null) { data = Config.read(FILE, Data.class); if (data == null || data.map == null) data = new Data(); if (data.off == null) data.off = new TreeMap<>(); data.map.values().removeIf(f -> f == null || f.name == null || f.text == null); } return data; }
    static void save() { Config.write(FILE, data()); } private static String key(String n) { return n.toLowerCase(Locale.ROOT); }
    static String note(String n) { Foe f = data().map.get(key(n)); return f == null ? "" : f.text; }
    static void note(String n, String t) { if (t.isBlank()) data().map.remove(key(n)); else { Foe f = new Foe(); f.name = n; f.text = FriendEvent.text(t, 120); data().map.put(key(n), f); } save(); }
    /** Zu Beginn eines Kampfes die eigene Notiz zeigen, höchstens alle 5 Minuten. */
    static void remind(String n) { String t = note(n); long now = System.currentTimeMillis(); if (!Config.get().foeNotes || t.isEmpty() || now - told.getOrDefault(key(n), 0L) < 300_000) return; told.put(key(n), now); PvpMod.chat("Deine Notiz zu " + n + ": " + t); }
    /** Gegen wen war das letzte Duell verloren? */
    static List<Duels.Duel> revenge() { Map<String, Duels.Duel> m = new LinkedHashMap<>(); for (var d : Duels.list()) { m.remove(key(d.who)); m.put(key(d.who), d); } List<Duels.Duel> l = new ArrayList<>(); for (var d : m.values()) if (!d.win && data().off.getOrDefault(key(d.who), 0L) < d.t) l.add(d); Collections.reverse(l); return l; }
    private record Row(String name, String sub, boolean revenge) {}
    boolean only; String who = ""; private int off; private List<Row> rows = List.of();
    Foes(Screen p, boolean only) { super(p, only ? "Revanche-Liste" : "Notizen zu Gegnern", 340, 248); this.only = only; }
    private void load() {
        List<Row> l = new ArrayList<>(); if (only) for (var d : revenge()) { long h = (System.currentTimeMillis() - d.t) / 3_600_000; l.add(new Row(d.who, h < 1 ? "gerade eben verloren" : h < 24 ? "vor " + h + " Std. verloren" : "vor " + h / 24 + (h < 48 ? " Tag" : " Tagen") + " verloren", true)); }
        else { Set<String> seen = new HashSet<>(); for (Foe f : data().map.values()) { l.add(new Row(f.name, f.text, false)); seen.add(key(f.name)); } for (var s : Duels.scores()) if (seen.add(key(s.who()))) l.add(new Row(s.who(), "", false)); } rows = l;
    }
    @Override protected void init() {
        ph = Math.min(248, height - 4); place(); load(); int n = lines(); off = Mth.clamp(off, 0, Math.max(0, rows.size() - n));
        if (!only) { EditBox b = new EditBox(font, px + 12, py + 30, 190, 18, Component.literal("Name")); b.setMaxLength(17); b.setValue(who); b.setHint(Component.literal("Name vom Gegner").withColor(0x6B7280)); b.setResponder(s -> who = s); addRenderableWidget(b); addRenderableWidget(new Ui.Button(px + 208, py + 30, pw - 220, 18, "Notiz schreiben", () -> edit(who.strip())).accent()); }
        for (int i = 0; i < n && i + off < rows.size(); i++) { Row r = rows.get(i + off); int y = top() + i * 26; if (only) { addRenderableWidget(new Ui.Button(px + pw - 78, y + 3, 62, 17, "Erledigt", () -> { data().off.put(key(r.name), System.currentTimeMillis()); save(); rebuildWidgets(); })); addRenderableWidget(new Ui.Button(px + pw - 132, y + 3, 50, 17, "Notiz", () -> edit(r.name))); } else addRenderableWidget(new Ui.Button(px + pw - 78, y + 3, 62, 17, r.sub.isEmpty() ? "Notiz" : "Ändern", () -> edit(r.name))); }
        addRenderableWidget(new Ui.Button(px + pw - 112, py + ph - 24, 100, 18, "Zurück", this::onClose).accent()); addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 130, 18, only ? "Alle Notizen" : "Revanche-Liste", () -> minecraft.setScreen(new Foes(parent, !only))));
    }
    private int top() { return py + (only ? 44 : 54); } private int lines() { return Math.max(1, (ph - (only ? 44 : 54) - 30) / 26); }
    void edit(String n) { if (!n.matches("[.A-Za-z0-9_]{1,17}")) return; var a = new AskScreen(this, "Notiz zu " + n, "Wie kämpft er? Leer lassen zum Löschen.", "z. B. Crystal-Profi, nicht auf Abstand gehen", 120, List.of(), new AskScreen.Act("Speichern", t -> { note(n, t); return null; })); a.text = note(n); minecraft.setScreen(a); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { int o = Mth.clamp(off - (int) Math.signum(v), 0, Math.max(0, rows.size() - lines())); if (o != off) { off = o; rebuildWidgets(); } return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); if (only) g.drawString(font, rows.isEmpty() ? "Keine offene Rechnung. Stark!" : "Hier warst du beim letzten Mal der Verlierer:", px + 12, py + 30, Draw.MUTED, false); else if (rows.isEmpty()) g.drawCenteredString(font, "Noch keine Notizen", px + pw / 2, py + 110, Draw.MUTED);
        for (int i = 0; i < lines() && i + off < rows.size(); i++) { Row r = rows.get(i + off); int y = top() + i * 26; Draw.round(g, px + 12, y, pw - 24, 23, 0x18FFFFFF); String s = Duels.score(r.name); g.drawString(font, r.name, px + 18, y + 3, Draw.TEXT, false); g.drawString(font, s, px + 24 + font.width(r.name), y + 3, Draw.ACCENT, false); String n = r.sub.isEmpty() ? "Noch keine Notiz" : r.sub; int w = pw - (only ? 154 : 100); g.drawString(font, font.width(n) > w ? font.plainSubstrByWidth(n, w - 8) + "…" : n, px + 18, y + 13, r.sub.isEmpty() ? 0xFF6B7280 : 0xFFC5CBD3, false); if (r.sub.length() > 0 && !only && mx > px + 12 && mx < px + pw - 80 && my >= y && my < y + 23) g.setTooltipForNextFrame(font, font.split(Component.literal(r.sub), 200), mx, my); }
    }
}
