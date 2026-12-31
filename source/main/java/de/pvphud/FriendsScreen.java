package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Mth;
class FriendsScreen extends Panel {
    static final int ROWS = 5, TOP = 122; int off; String info = "Schickt euch gegenseitig euren Code und fügt ihn ein.";
    FriendsScreen(Screen p) { super(p, "Freunde", 300, 262); }
    @Override protected void init() {
        place(); Config c = Config.get(); int x = px + 8, w = pw - 16;
        addRenderableWidget(new Ui.Toggle(x, py + 27, w, "Freunde anzeigen und meine Werte teilen", 0, () -> c.friends, v -> { c.friends = v; Friends.refresh(); }));
        addRenderableWidget(new Ui.Toggle(x, py + 43, w, "Meine Koordinaten teilen", 10, () -> c.shareCoords, v -> c.shareCoords = v));
        addRenderableWidget(new Ui.Button(px + 12, py + 62, 134, 18, "1. Meinen Code kopieren", () -> { minecraft.keyboardHandler.setClipboard(Friends.myCode()); info = "Code kopiert! Schick ihn deinem Freund."; }).accent());
        addRenderableWidget(new Ui.Button(px + pw - 146, py + 62, 134, 18, "2. Freundescode einfügen", () -> { info = Friends.add(minecraft.keyboardHandler.getClipboard()); off = 99; rebuildWidgets(); }).accent());
        var l = Friends.data().list; off = Mth.clamp(off, 0, Math.max(0, l.size() - ROWS));
        if (!l.isEmpty()) {
            addRenderableWidget(new Ui.Button(px + pw - 126, py + 101, 54, 16, "Alle an", () -> all(true))); addRenderableWidget(new Ui.Button(px + pw - 68, py + 101, 56, 16, "Alle aus", () -> all(false)));
        }
        for (int i = 0; i < ROWS && i + off < l.size(); i++) {
            var f = l.get(i + off); int y = py + TOP + i * 22;
            addRenderableWidget(new Ui.Toggle(px + 128, y + 2, 92, "", 0, () -> f.show, v -> { f.show = v; Friends.save(); }));
            addRenderableWidget(new Ui.Button(px + pw - 70, y + 2, 56, 16, "Entfernen", () -> { Friends.remove(f); info = "Freund entfernt."; rebuildWidgets(); }).danger());
        }
        addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Zurück", this::onClose));
    }
    private void all(boolean on) { for (var f : Friends.data().list) f.show = on; Friends.save(); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off -= (int) Math.signum(v); rebuildWidgets(); return true; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
        super.renderBackground(g, mx, my, t); var l = Friends.data().list;
        if (Config.get().friends && !l.isEmpty()) { boolean on = Friends.connected(); String s = on ? "verbunden" : "verbinde …"; g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, on ? 0xFF7BE38B : 0xFFFFD54F, false); }
        g.drawCenteredString(font, font.plainSubstrByWidth(info, pw - 16), px + pw / 2, py + 86, 0xFFC5CBD3);
        if (l.isEmpty()) { g.drawCenteredString(font, "Noch keine Freunde hinzugefügt.", px + pw / 2, py + 160, Draw.MUTED); return; }
        g.drawString(font, "Wen willst du sehen?", px + 14, py + 105, Draw.ACCENT, false);
        if (l.size() > ROWS) g.drawString(font, (off + 1) + "–" + Math.min(l.size(), off + ROWS) + "/" + l.size(), px + 130, py + 105, Draw.MUTED, false);
        for (int i = 0; i < ROWS && i + off < l.size(); i++) {
            var f = l.get(i + off); int y = py + TOP + i * 22; Draw.round(g, px + 8, y, pw - 16, 20, 0x0CFFFFFF); boolean on = Friends.state(f) != null; Draw.round(g, px + 14, y + 7, 6, 6, on ? 0xFF7BE38B : 0xFF6B7280);
            g.drawString(font, f.name.isEmpty() ? "Neuer Freund" : f.name, px + 26, y + 2, Draw.TEXT, false);
            g.drawString(font, on ? "online" : f.name.isEmpty() ? "wartet auf ihn …" : "offline", px + 26, y + 11, Draw.MUTED, false);
        }
    }
}
