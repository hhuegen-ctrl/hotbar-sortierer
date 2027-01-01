package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.*;
/** Lieblings-Taktiken aufschreiben, mit einem Screenshot dazu. */
class Tactics extends Panel {
    static class Tactic { String name = "", text = "", pic = ""; } static class Data { List<Tactic> list = new ArrayList<>(); } private static final java.nio.file.Path FILE = Config.DIR.resolve("taktiken.json"); private static Data data; static int pick;
    static Data data() { if (data == null) { data = Config.read(FILE, Data.class); if (data == null || data.list == null) data = new Data(); data.list.removeIf(t -> t == null || t.name == null || t.text == null); for (var t : data.list) if (t.pic == null) t.pic = ""; } return data; } static void save() { Config.write(FILE, data()); }
    private int off; Tactics(Screen p) { super(p, "Lieblings-Taktiken", 400, 262); }
    private Tactic cur() { return data().list.isEmpty() ? null : data().list.get(Mth.clamp(pick, 0, data().list.size() - 1)); }
    private Shots.File file(Tactic t) { if (t.pic.isEmpty()) return null; var p = Shots.dir().resolve(t.pic); try { return java.nio.file.Files.isRegularFile(p) ? new Shots.File(p, java.nio.file.Files.getLastModifiedTime(p).toMillis()) : null; } catch (java.io.IOException e) { return null; } }
    private int lines() { return Math.max(1, (ph - 62) / 19); } private Shots.File shot;
    @Override protected void init() {
        pw = Math.min(400, width - 8); ph = Math.min(262, height - 4); place(); var l = data().list; pick = Mth.clamp(pick, 0, Math.max(0, l.size() - 1)); off = Mth.clamp(off, 0, Math.max(0, l.size() - lines())); for (int i = 0; i < lines() && i + off < l.size(); i++) { int k = i + off; var b = new Ui.Button(px + 12, py + 30 + i * 19, 104, 17, font.plainSubstrByWidth(l.get(k).name, 96), () -> { pick = k; rebuildWidgets(); }); addRenderableWidget(k == pick ? b.accent() : b); }
        int y = py + ph - 24; addRenderableWidget(new Ui.Button(px + 12, y, 104, 18, "Neue Taktik", () -> minecraft.setScreen(new AskScreen(this, "Neue Taktik", "Wie heißt sie?", "z. B. Perle hinter den Gegner", 30, List.of(), new AskScreen.Act("Anlegen", s -> { String n = FriendEvent.text(s, 30); if (n.isBlank()) return "Gib ihr einen Namen."; if (l.size() >= 50) return "Mehr als 50 gehen nicht."; Tactic t = new Tactic(); t.name = n; l.add(t); pick = l.size() - 1; save(); return null; })))).accent()); addRenderableWidget(new Ui.Button(px + pw - 82, y, 70, 18, "Zurück", this::onClose)); Tactic t = cur(); shot = t == null ? null : file(t); if (t == null) return;
        addRenderableWidget(new Ui.Button(px + 124, y, 84, 18, t.pic.isEmpty() ? "Bild dazu" : "Anderes Bild", () -> { var s = new ShotScreen(this); s.pick = f -> { t.pic = f.name(); save(); minecraft.setScreen(this); }; minecraft.setScreen(s); })); addRenderableWidget(new Ui.Button(px + 214, y, 64, 18, "Löschen", () -> minecraft.setScreen(new SureScreen(this, "Taktik löschen?", "Ja, löschen", () -> { l.remove(t); save(); }, t.name, "Der Screenshot bleibt erhalten."))).danger());
        int x = px + 124, w = pw - 136, h = (shot != null ? (ph - 62) / 2 - 2 : ph - 62) - 9; MultiLineEditBox b = MultiLineEditBox.builder().setX(x).setY(py + 30 + (shot != null ? (ph - 62) / 2 + 2 : 0)).setPlaceholder(Component.literal("Schreib hier auf, wie sie geht …").withColor(0x6B7280)).build(font, w, h, Component.literal("Taktik")); b.setCharacterLimit(1500); b.setValue(t.text); b.setValueListener(s -> t.text = s); addRenderableWidget(b);
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { if (x < px + 120) { off -= (int) Math.signum(v); rebuildWidgets(); return true; } return super.mouseScrolled(x, y, h, v); }
    @Override public void removed() { save(); Shots.clear(); super.removed(); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); if (cur() == null) { g.drawCenteredString(font, "Schreib deine besten Tricks auf.", px + pw / 2 + 50, py + 110, Draw.MUTED); return; } if (shot != null) { int x = px + 124, w = pw - 136, h = (ph - 62) / 2 - 2; Draw.round(g, x, py + 30, w, h, 0x80000000); var p = Shots.get(shot, 700); if (p == null) g.drawCenteredString(font, "Lädt …", x + w / 2, py + 30 + h / 2, Draw.MUTED); else if (!Shots.bad(p)) Shots.draw(g, p, x + 1, py + 31, w - 2, h - 2); } }
}
