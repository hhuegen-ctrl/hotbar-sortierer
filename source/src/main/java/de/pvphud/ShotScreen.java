package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.util.*;
import java.nio.file.Files;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
/** Screenshots ansehen: Übersicht mit kleinen Bildern, ein Klick zeigt das Bild groß. */
class ShotScreen extends Panel {
    /** Gesetzt: ein Klick wählt das Bild aus, statt es groß zu zeigen. */
    java.util.function.Consumer<Shots.File> pick;
    private static final int COLS = 4; private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm"); List<Shots.File> list; int row, big = -1; private int cw, ch, rows; private String info = "";
    ShotScreen(Screen p) { super(p, "Screenshots", 420, 290); list = Shots.list(); }
    private int top() { return py + 30; }
    @Override protected void init() {
        pw = Math.min(big >= 0 ? 640 : 420, width - 8); ph = Math.min(big >= 0 ? 400 : 290, height - 6); place(); int y = py + ph - 25;
        if (big >= 0 && !list.isEmpty()) {
            big = Mth.clamp(big, 0, list.size() - 1); addRenderableWidget(new Ui.Button(px + 12, y, 60, 18, "< Neuer", () -> step(-1))); addRenderableWidget(new Ui.Button(px + 78, y, 60, 18, "Älter >", () -> step(1)));
            addRenderableWidget(new Ui.Button(px + pw - 176, y, 70, 18, "Löschen", this::ask).danger()); addRenderableWidget(new Ui.Button(px + pw - 100, y, 88, 18, "Übersicht", this::close).accent()); return;
        }
        big = -1; cw = (pw - 24 - (COLS - 1) * 6) / COLS; ch = cw * 9 / 16; rows = Math.max(1, (ph - 62) / (ch + 6)); row = Mth.clamp(row, 0, maxRow());
        addRenderableWidget(new Ui.Button(px + 12, y, 110, 18, "Ordner öffnen", () -> { try { Files.createDirectories(Shots.dir()); } catch (java.io.IOException ignored) {} Util.getPlatform().openPath(Shots.dir()); })); addRenderableWidget(new Ui.Button(px + pw - 112, y, 100, 18, "Zurück", this::onClose).accent());
    }
    private int maxRow() { return Math.max(0, (list.size() + COLS - 1) / COLS - rows); }
    void step(int d) { big = Mth.clamp(big + d, 0, list.size() - 1); info = ""; }
    private void close() { row = big / COLS; big = -1; info = ""; rebuildWidgets(); }
    private void ask() { var f = list.get(big); minecraft.setScreen(new SureScreen(this, "Screenshot löschen?", "Ja, löschen", () -> delete(f), font.plainSubstrByWidth(f.name(), 230), "Er ist dann für immer weg.")); }
    void delete(Shots.File f) { try { Files.deleteIfExists(f.path()); info = "Gelöscht"; } catch (java.io.IOException e) { info = "Löschen hat nicht geklappt"; } list = Shots.list(); if (list.isEmpty()) big = -1; }
    private int at(double x, double y) { if (big >= 0) return -1; for (int i = 0; i < rows * COLS; i++) { int k = row * COLS + i, a = px + 12 + i % COLS * (cw + 6), b = top() + i / COLS * (ch + 6); if (k < list.size() && x >= a && x < a + cw && y >= b && y < b + ch) return k; } return -1; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int i = at(e.x(), e.y()); if (i >= 0 && e.button() == 0 && pick != null) { pick.accept(list.get(i)); return true; } if (i >= 0 && e.button() == 0) { big = i; info = ""; rebuildWidgets(); return true; } return super.mouseClicked(e, d); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { if (big >= 0) step(-(int) Math.signum(v)); else row = Mth.clamp(row - (int) Math.signum(v), 0, maxRow()); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (big >= 0) { if (e.key() == 263) { step(-1); return true; } if (e.key() == 262) { step(1); return true; } if (e.key() == 256) { close(); return true; } } return super.keyPressed(e); }
    @Override public void removed() { Shots.clear(); super.removed(); }
    private static String time(Shots.File f) { return TIME.format(Instant.ofEpochMilli(f.time()).atZone(ZoneId.systemDefault())); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t);
        if (big >= 0 && big < list.size()) {
            var f = list.get(big); String s = (info.isEmpty() ? "" : info + "  •  ") + time(f) + "   " + (big + 1) + " von " + list.size(); g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, 0xFFC5CBD3, false); int w = pw - 24, h = ph - 62; Draw.round(g, px + 12, top(), w, h, 0x80000000);
            var p = Shots.get(f, 1920); if (p == null) p = Shots.get(f, 256); pic(g, p, px + 13, top() + 1, w - 2, h - 2); return;
        }
        String s = info.isEmpty() ? list.size() + (list.size() == 1 ? " Bild" : " Bilder") : info; g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, Draw.MUTED, false);
        if (list.isEmpty()) { g.drawCenteredString(font, "Noch keine Screenshots. Drück im Spiel F2.", px + pw / 2, py + ph / 2 - 10, Draw.MUTED); return; }
        int hot = at(mx, my); for (int i = 0; i < rows * COLS; i++) { int k = row * COLS + i; if (k >= list.size()) break; int a = px + 12 + i % COLS * (cw + 6), b = top() + i / COLS * (ch + 6); if (k == hot) Draw.grad(g, a - 1, b - 1, cw + 2, ch + 2, Draw.ACCENT, Draw.ACCENT2); Draw.round(g, a, b, cw, ch, 0xFF101318); pic(g, Shots.get(list.get(k), 256), a + 1, b + 1, cw - 2, ch - 2); if (k == hot) { g.fill(a + 1, b + ch - 12, a + cw - 1, b + ch - 1, 0xB0000000); g.drawCenteredString(font, font.plainSubstrByWidth(time(list.get(k)), cw - 4), a + cw / 2, b + ch - 10, 0xFFFFFFFF); } }
        if (maxRow() > 0) { int h = rows * (ch + 6) - 6, n = Math.max(14, h * rows / (rows + maxRow())), y = top() + (h - n) * row / maxRow(); g.fill(px + pw - 7, top(), px + pw - 5, top() + h, 0x22FFFFFF); g.fillGradient(px + pw - 7, y, px + pw - 5, y + n, Draw.ACCENT, Draw.ACCENT2); }
    }
    private void pic(GuiGraphics g, Shots.Pic p, int x, int y, int w, int h) { if (p == null) g.drawCenteredString(font, "Lädt …", x + w / 2, y + h / 2 - 4, Draw.MUTED); else if (Shots.bad(p)) g.drawCenteredString(font, "Nicht lesbar", x + w / 2, y + h / 2 - 4, 0xFFFF6B6B); else Shots.draw(g, p, x, y, w, h); }
}
