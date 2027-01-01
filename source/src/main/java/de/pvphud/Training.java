package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;
/** Bestwerte aus der Arena und die Anzeige oben während einer Runde. */
final class Training {
    static class Data { Map<String, Double> best = new TreeMap<>(); } private static final java.nio.file.Path FILE = Config.DIR.resolve("training.json"); private static Data d; private static Data data() { if (d == null) { d = Config.read(FILE, Data.class); if (d == null || d.best == null) d = new Data(); } return d; }
    private static boolean time(Arena.Mode m) { return m == Arena.Mode.PERLEN || m == Arena.Mode.CRYSTAL; }
    static void record(Arena.View v) { double x = switch (v.mode()) { case PERLEN, CRYSTAL -> (v.end() - v.start()) / 1000.0; case BOTS, ARMEE -> v.win() ? v.foesAll() : 0; case WELLEN -> Math.max(0, v.wave() - 1); case ZIEL -> v.hits(); default -> v.score(); }; if (!v.win() && v.mode() != Arena.Mode.WELLEN || x <= 0) return; Double o = data().best.get(v.mode().name()); if (o == null || (time(v.mode()) ? x < o : x > o)) { data().best.put(v.mode().name(), x); Config.write(FILE, d); if (o != null) Alerts.show("Neuer Bestwert!", 0xFFD54F, 3000); } }
    static String best(Arena.Mode m) { Double x = data().best.get(m.name()); if (x == null) return "–"; return time(m) ? String.format(Locale.GERMANY, "%.1f Sek", x) : m == Arena.Mode.WELLEN ? "Welle " + x.intValue() : m == Arena.Mode.BOTS ? x.intValue() + (x == 1 ? " Bot" : " Bots") : m == Arena.Mode.ARMEE ? x.intValue() + " Feinde" : m == Arena.Mode.ZIEL ? x.intValue() + " Treffer" : x.intValue() + " Punkte"; }
    static void render(GuiGraphics g) {
        var v = Arena.view; var mc = Minecraft.getInstance(); if (v == null || v.over() || mc.player == null || mc.options.hideGui || !Arena.here()) return; var f = mc.font; int w = 210, x = g.guiWidth() / 2 - w / 2, y = 4; long now = System.currentTimeMillis(), s = v.end() > 0 ? Math.max(0, (v.end() - now) / 1000) : (now - v.start()) / 1000; Draw.round(g, x, y, w, 40, Draw.PANEL); String z = s / 60 + ":" + String.format("%02d", s % 60); g.drawString(f, v.mode().title, x + 8, y + 5, Draw.ACCENT, false); g.drawString(f, z, x + w - 8 - f.width(z), y + 5, v.end() > 0 && s < 10 ? 0xFFFF6B6B : Draw.TEXT, false);
        if (v.foesAll() > 0) { bar(g, x + 8, y + 16, v.alliesAll() > 0 ? 94 : 194, v.foes(), v.foesAll(), 0xFFE04848, "Feinde " + v.foes()); if (v.alliesAll() > 0) bar(g, x + 108, y + 16, 94, v.allies(), v.alliesAll(), 0xFF3D7BFF, "Soldaten " + v.allies()); } else g.drawCenteredString(f, "Punkte: " + v.score(), x + w / 2, y + 15, 0xFFFFD54F); float k = Math.min(1, (w - 12f) / Math.max(1, f.width(v.hint()))); g.pose().pushMatrix(); g.pose().translate(x + w / 2f, y + (v.foesAll() > 0 ? 30 : 28)); g.pose().scale(k, k); g.drawCenteredString(f, v.hint(), 0, 0, 0xFFC5CBD3); g.pose().popMatrix();
    }
    private static void bar(GuiGraphics g, int x, int y, int w, int n, int all, int c, String t) { Draw.round(g, x, y, w, 11, 0xFF2A303A); int k = Math.round(w * n / (float) Math.max(1, all)); if (k > 4) Draw.round(g, x, y, k, 11, c); g.drawCenteredString(Minecraft.getInstance().font, t, x + w / 2, y + 2, 0xFFFFFFFF); }
}
