package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import java.util.*;
/** Wecker. Läuft auch weiter, wenn man den Server wechselt oder Minecraft neu startet. */
class Alarm extends Panel {
    static class One { String text = ""; long at; } static class Data { List<One> list = new ArrayList<>(); } private static final java.nio.file.Path FILE = Config.DIR.resolve("wecker.json"); private static Data d; static final int MAX = 6;
    static Data data() { if (d == null) { d = Config.read(FILE, Data.class); if (d == null || d.list == null) d = new Data(); d.list.removeIf(x -> x == null || x.text == null); } return d; }
    static void save() { Config.write(FILE, data()); }
    static boolean add(String text, int min) { if (data().list.size() >= MAX || min < 1 || min > 600) return false; One o = new One(); o.text = FriendEvent.text(text, 30); o.at = System.currentTimeMillis() + min * 60_000L; data().list.add(o); data().list.sort(Comparator.comparingLong(x -> x.at)); save(); return true; }
    static void tick(Minecraft mc) { if (mc.player == null || data().list.isEmpty()) return; One o = data().list.get(0); long now = System.currentTimeMillis(); if (o.at > now) return; data().list.remove(0); save(); String s = o.text.isEmpty() ? "Die Zeit ist um!" : o.text + "!"; Alerts.show("Wecker: " + s, 0xFFD54F, 6000); PvpMod.chat("Wecker: " + s); Alerts.sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1.5f); Alerts.sound(SoundEvents.NOTE_BLOCK_PLING.value(), .8f, 1); }
    static String left(One o) { long s = Math.max(0, (o.at - System.currentTimeMillis() + 999) / 1000); return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60); }
    String text = "", min = "", info = "Such dir eine Zeit aus:"; private int shown;
    Alarm(Screen p) { super(p, "Wecker", 300, 240); }
    @Override protected void init() {
        ph = Math.min(240, height - 4); place(); box(px + 12, pw - 24, py + 28, 30, "Wofür? z. B. Öfen leeren", text, v -> text = v); int[] m = {5, 10, 20, 30, 60}; for (int i = 0; i < 5; i++) { int k = m[i]; addRenderableWidget(new Ui.Button(px + 12 + i * 38, py + 64, 35, 18, String.valueOf(k), () -> put(k)).accent()); } box(px + 204, 42, py + 64, 3, "Min", min, v -> min = v); addRenderableWidget(new Ui.Button(px + 250, py + 64, 38, 18, "Los", () -> put(min.strip().matches("\\d{1,3}") ? Integer.parseInt(min.strip()) : 0)).accent());
        shown = data().list.size(); for (int i = 0; i < shown; i++) { One o = data().list.get(i); addRenderableWidget(new Ui.Button(px + pw - 70, py + 91 + i * 19, 58, 15, "Löschen", () -> { data().list.remove(o); save(); rebuildWidgets(); }).danger()); } addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Zurück", this::onClose));
    }
    private void box(int x, int w, int y, int max, String hint, String v, java.util.function.Consumer<String> set) { EditBox b = new EditBox(font, x, y, w, 18, Component.literal(hint)); b.setMaxLength(max); b.setValue(v); b.setHint(Component.literal(hint).withColor(0x6B7280)); b.setResponder(set); addRenderableWidget(b); }
    void put(int m) { if (data().list.size() >= MAX) info = "Mehr als " + MAX + " Wecker gehen nicht."; else if (!add(text.strip(), m)) info = "Schreib 1 bis 600 Minuten hinein."; else { info = "Wecker gestellt: in " + m + (m == 1 ? " Minute" : " Minuten"); text = min = ""; } rebuildWidgets(); }
    @Override public void tick() { if (shown != data().list.size()) rebuildWidgets(); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); g.drawString(font, info, px + 12, py + 51, 0xFFC5CBD3, false); var l = data().list; if (l.isEmpty()) g.drawCenteredString(font, "Noch kein Wecker gestellt", px + pw / 2, py + 120, Draw.MUTED); for (int i = 0; i < l.size(); i++) { int y = py + 90 + i * 19; Draw.round(g, px + 12, y, pw - 24, 17, 0x20FFFFFF); String z = left(l.get(i)); g.drawString(font, z, px + 18, y + 5, Draw.ACCENT, false); g.drawString(font, font.plainSubstrByWidth(l.get(i).text.isEmpty() ? "Wecker" : l.get(i).text, 140), px + 68, y + 5, Draw.TEXT, false); } }
}
