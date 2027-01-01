package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.*;
/** Playlisten füllen: jedes Lied kann in Kampf, Bauen und Farmen sein. */
class Lists extends Panel {
    private int off; Lists(Screen p) { super(p, "Playlisten", 372, 252); } private int lines() { return Math.max(1, (ph - 88) / 19); }
    @Override protected void init() {
        ph = Math.min(252, height - 4); place(); Config c = Config.get(); int w = (pw - 24 - 18) / 4; for (int i = 0; i < 4; i++) { int k = i; var b = new Ui.Button(px + 12 + i * (w + 6), py + 29, w, 17, Songs.LISTS[i], () -> { c.playlist = k; Songs.first(); if (k > 0 || c.music != 0) c.music = Music.OWN; Config.save(); rebuildWidgets(); }); addRenderableWidget(c.playlist == i ? b.accent() : b); }
        var l = Songs.list(); off = Mth.clamp(off, 0, Math.max(0, l.size() - lines())); for (int i = 0; i < lines() && i + off < l.size(); i++) { String f = l.get(i + off).getFileName().toString(); for (int k = 1; k < 4; k++) { int q = k; boolean on = Songs.in(k).contains(f); var b = new Ui.Button(px + pw - 12 - (4 - k) * 52, py + 52 + i * 19, 49, 16, Songs.LISTS[k], () -> { Songs.put(q, f, !on); rebuildWidgets(); }); addRenderableWidget(on ? b.accent() : b); } }
        addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 110, 18, "Musik-Ordner", () -> { Songs.refresh(); Songs.list(); Util.getPlatform().openPath(Songs.DIR); })); addRenderableWidget(new Ui.Button(px + pw - 102, py + ph - 24, 90, 18, "Fertig", this::onClose).accent());
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off -= (int) Math.signum(v); rebuildWidgets(); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); var l = Songs.list(); if (l.isEmpty()) { g.drawCenteredString(font, "Leg zuerst Lieder in den Musik-Ordner (MP3, OGG oder WAV).", px + pw / 2, py + 110, Draw.MUTED); return; } String cur = Songs.current(); for (int i = 0; i < lines() && i + off < l.size(); i++) { String f = l.get(i + off).getFileName().toString(); int y = py + 52 + i * 19; Draw.round(g, px + 12, y, pw - 24, 16, 0x18FFFFFF); g.drawString(font, font.plainSubstrByWidth(Songs.nice(f), pw - 196), px + 18, y + 4, f.equals(cur) && Config.get().music == Music.OWN ? Draw.ACCENT : Draw.TEXT, false); } int p = Config.get().playlist; g.drawString(font, p == 0 ? "Oben wählen, was läuft. Rechts einsortieren." : Songs.in(p).isEmpty() ? "Diese Playlist ist noch leer." : Songs.playing().size() + " Lieder in „" + Songs.LISTS[p] + "“", px + 12, py + ph - 36, Draw.MUTED, false); }
}
