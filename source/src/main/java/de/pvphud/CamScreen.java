package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
/** Alle Kameras nebeneinander. Klick auf ein Bild macht es groß. */
class CamScreen extends Panel {
    private int cols, tw, th, ox, oy; private String info = "";
    CamScreen(Screen p) { super(p, "Kameras", 560, 400); solid = true; }
    @Override protected void init() {
        pw = Math.min(560, width - 8); ph = Math.min(400, height - 4); place(); Cams.watch(-1); int n = Math.max(1, Cams.list().size()), aw = pw - 24, ah = ph - 62; tw = 0; for (int c = 1; c <= 5; c++) { int r = (n + c - 1) / c, w = (aw - (c - 1) * 6) / c; w = Math.min(w, (int) (((ah - (r - 1) * 6) / r) * (width / (float) height))); if (w > tw) { tw = w; cols = c; } } th = Math.round(tw * (height / (float) width)); int r = (n + cols - 1) / cols; ox = px + (pw - cols * tw - (cols - 1) * 6) / 2; oy = py + 30 + (ah - r * th - (r - 1) * 6) / 2;
        var b = new Ui.Button(px + 12, py + ph - 25, 100, 18, "+ Kamera hier", () -> { String s = Cams.place(minecraft); info = s == null ? "Steht! Klick sie an zum Umbenennen" : s; rebuildWidgets(); }).accent(); b.active = Cams.list().size() < Cams.MAX; addRenderableWidget(b); var dr = new Ui.Button(px + 116, py + ph - 25, 76, 18, "Mit Drohne", () -> { minecraft.setScreen(null); drone(); }); dr.active = Marker.droneAllowed() && Cams.list().size() < Cams.MAX; addRenderableWidget(dr); addRenderableWidget(new Ui.Button(px + 196, py + ph - 25, 110, 18, CamWindow.on() ? "Fenster schließen" : "Eigenes Fenster", () -> { CamWindow.toggle(); info = CamWindow.on() ? "Zieh das Fenster auf deinen anderen Bildschirm" : CamWindow.error; rebuildWidgets(); })); if (SoftView.own() && pw >= 480) { var nv = new Ui.Button(px + 310, py + ph - 25, 84, 18, "Nachtsicht", () -> { Config.get().camNight = !Config.get().camNight; Config.save(); rebuildWidgets(); }); addRenderableWidget(Config.get().camNight ? nv.accent() : nv); } addRenderableWidget(new Ui.Button(px + pw - 82, py + ph - 25, 70, 18, "Zurück", this::onClose));
    }
    static void drone() { Marker.start(); if (Marker.drone) PvpMod.msg("Flieg hin und drück " + PvpMod.name(PvpMod.CAM) + ": Kamera aufstellen"); else Marker.stop(); }
    private int at(double x, double y) { for (int i = 0; i < Cams.list().size(); i++) { int a = ox + i % cols * (tw + 6), b = oy + i / cols * (th + 6); if (x >= a && x < a + tw && y >= b && y < b + th) return i; } return -1; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int i = at(e.x(), e.y()); if (i >= 0) { minecraft.setScreen(new CamView(parent, i)); return true; } return super.mouseClicked(e, d); }
    @Override public void removed() { Cams.stop(); super.removed(); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); var l = Cams.list(); String s = l.size() + " von " + Cams.MAX; g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, Draw.MUTED, false); g.drawCenteredString(font, font.plainSubstrByWidth(info, pw - 160), px + pw / 2, py + 10, 0xFFC5CBD3);
        if (l.isEmpty()) { g.drawCenteredString(font, "Stell dich hin, schau in die richtige Richtung", px + pw / 2, py + ph / 2 - 12, Draw.TEXT); g.drawCenteredString(font, "und drück unten auf „+ Kamera hier“", px + pw / 2, py + ph / 2, Draw.MUTED); return; } int h = at(mx, my);
        for (int i = 0; i < l.size(); i++) { var c = l.get(i); int x = ox + i % cols * (tw + 6), y = oy + i / cols * (th + 6); String st = Cams.problem(c); boolean live = st == null; if (i == h) Draw.grad(g, x - 2, y - 2, tw + 4, th + 4, Draw.ACCENT, Draw.ACCENT2); else g.fill(x - 1, y - 1, x + tw + 1, y + th + 1, 0x60FFFFFF); Cams.draw(g, c, x, y, tw, th); if (!live) g.fill(x, y, x + tw, y + th, 0x90000000);
            g.fill(x, y + th - 12, x + tw, y + th, 0xA0000000); g.drawString(font, font.plainSubstrByWidth(c.name, tw - 8), x + 4, y + th - 10, Draw.TEXT, false); if (live) { if (Util.getMillis() / 500 % 2 == 0) g.fill(x + 4, y + 5, x + 9, y + 10, 0xFFFF4D4D); g.drawString(font, "LIVE", x + 12, y + 4, 0xFFFFFFFF, true); } else { g.drawCenteredString(font, font.plainSubstrByWidth(st, tw - 4), x + tw / 2, y + th / 2 - 10, 0xFFFFD54F); g.drawCenteredString(font, Cams.ago(c), x + tw / 2, y + th / 2 + 1, Draw.MUTED); } }
    }
}
