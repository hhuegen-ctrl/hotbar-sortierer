package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import java.util.List;
/** Eine Kamera groß und flüssig. Ziehen dreht sie ein Stück. */
class CamView extends Screen {
    private final Screen back; private int i;
    CamView(Screen back, int i) { super(Component.literal("Kamera")); this.back = back; this.i = i; }
    Cams.Cam cam() { var l = Cams.list(); return i < l.size() ? l.get(i) : null; }
    @Override protected void init() {
        Cams.watch(i); var c = cam(); if (c == null) return; extra(c); int y = height - 24, x = width / 2 - 205; addRenderableWidget(new Ui.Button(x, y, 24, 18, "<", () -> go(-1))); addRenderableWidget(new Ui.Button(x + 28, y, 24, 18, ">", () -> go(1)));
        addRenderableWidget(new Ui.Button(x + 56, y, 80, 18, "Umbenennen", () -> minecraft.setScreen(new AskScreen(this, "Kamera umbenennen", "Wie soll sie heißen?", "z. B. Eingang", 20, List.of(), new AskScreen.Act("Speichern", s -> { String n = FriendEvent.text(s, 20); if (n.isEmpty()) return "Schreib zuerst einen Namen hinein."; c.name = n; Cams.save(); return null; }))))); addRenderableWidget(new Ui.Button(x + 140, y, 90, 18, "So lassen", () -> { c.yaw = Mth.wrapDegrees(c.yaw + c.dy); c.pitch = Mth.clamp(c.pitch + c.dp, -90, 90); c.dy = c.dp = 0; Cams.save(); }));
        addRenderableWidget(new Ui.Button(x + 234, y, 76, 18, "Abbauen", () -> minecraft.setScreen(new SureScreen(new CamScreen(back), "Kamera abbauen?", "Ja, abbauen", () -> Cams.remove(c), "„" + c.name + "“ wird entfernt."))).danger()); addRenderableWidget(new Ui.Button(x + 314, y, 96, 18, "Alle Kameras", this::onClose).accent());
    }
    private void extra(Cams.Cam c) { int x = width - 128, y = 34; addRenderableWidget(new Ui.Button(x, y, 118, 17, c.group.isBlank() ? "Gruppe: keine" : "Gruppe: " + font.plainSubstrByWidth(c.group, 66), () -> minecraft.setScreen(new AskScreen(this, "Kamera-Gruppe", "In welche Gruppe? Leer lassen für keine.", "z. B. Farmen", 14, Cams.groups(), new AskScreen.Act("Speichern", s -> { c.group = FriendEvent.text(s, 14); Cams.save(); return null; }))))); var a = new Ui.Button(x, y + 20, 118, 17, c.lapse ? "Zeitraffer: AN" : "Zeitraffer: AUS", () -> { c.lapse = !c.lapse; Cams.save(); rebuildWidgets(); }); addRenderableWidget(c.lapse ? a.accent() : a); addRenderableWidget(new Ui.Button(x, y + 40, 118, 17, "Zeitraffer ansehen", () -> minecraft.setScreen(new Film(this, c, false)))); if (!SoftView.own()) return; var b = new Ui.Button(x, y + 60, 118, 17, c.guard ? "Besucher: AN" : "Besucher: AUS", () -> { c.guard = !c.guard; Cams.save(); rebuildWidgets(); }); addRenderableWidget(c.guard ? b.accent() : b); addRenderableWidget(new Ui.Button(x, y + 80, 118, 17, "Besucher ansehen", () -> minecraft.setScreen(new Film(this, c, true)))); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { var c = cam(); if (c != null) { c.zoom = Mth.clamp(c.zoom * (v > 0 ? 1.2f : 1 / 1.2f), 1, 8); Cams.save(); } return true; }
    private void go(int d) { i = Math.floorMod(i + d, Cams.list().size()); rebuildWidgets(); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
        Draw.tick(); var c = cam(); if (c == null) return; String s = Cams.problem(c); boolean near = Cams.state(c) == Cams.State.LIVE; if (!near) Cams.draw(g, c, 0, 0, width, height); if (s != null && !near) { g.fill(0, 0, width, height, 0x90000000); g.drawCenteredString(font, s, width / 2, height / 2 - 10, 0xFFFFD54F); g.drawCenteredString(font, Cams.ago(c), width / 2, height / 2 + 3, Draw.MUTED); }
        if (near && Config.get().camNight && SoftView.own()) Cams.green(g, 0, 0, width, height); g.fillGradient(0, 0, width, 26, 0xA0000000, 0); g.fillGradient(0, height - 34, width, height, 0, 0xB0000000); int q = 10; for (int k = 0; k < 4; k++) { int x = k % 2 == 0 ? q : width - q, y = k < 2 ? q : height - 34 - q, a = k % 2 == 0 ? 1 : -1, b = k < 2 ? 1 : -1; g.fill(Math.min(x, x + a * 22), Math.min(y, y + b * 2), Math.max(x, x + a * 22), Math.max(y, y + b * 2), Draw.ACCENT); g.fill(Math.min(x, x + a * 2), Math.min(y, y + b * 22), Math.max(x, x + a * 2), Math.max(y, y + b * 22), Draw.ACCENT); }
        if (s == null || near) { if (Util.getMillis() / 500 % 2 == 0) g.fill(20, 19, 26, 25, 0xFFFF4D4D); g.drawString(font, "LIVE", 30, 18, 0xFFFFFFFF, true); } Draw.text(g, font, c.name, width / 2 - font.width(c.name) / 2, 16); String z = java.time.LocalTime.now().withNano(0).toString(); g.drawString(font, z, width - 20 - font.width(z), 18, 0xFFFFFFFF, true); String h = "Ziehen: drehen   Mausrad: Zoom" + (c.zoom > 1.01f ? String.format(java.util.Locale.GERMANY, " (%.1fx)", c.zoom) : ""); g.drawString(font, h, width / 2 - font.width(h) / 2, height - 36, 0xB0FFFFFF, true);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) { if (super.mouseDragged(e, a, b)) return true; var c = cam(); if (c != null) { c.dy = Mth.clamp(c.dy - (float) a * .35f, -60, 60); c.dp = Mth.clamp(c.dp - (float) b * .35f, -40, 40); } return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (e.key() == 263 || e.key() == 262) { go(e.key() == 263 ? -1 : 1); return true; } return super.keyPressed(e); }
    @Override public void removed() { Cams.stop(); super.removed(); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(new CamScreen(back)); }
}
