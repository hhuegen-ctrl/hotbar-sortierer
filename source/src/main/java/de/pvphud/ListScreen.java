package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Mth;
import java.util.List;
class ListScreen extends Panel {
    static final int ROWS = 7; int off; static String sel = ""; private static final String FAV = "\u0001";
    /** Alle, nur Favoriten oder ein Ordner; Favoriten stehen immer oben. */
    static List<Waypoint> view() { List<Waypoint> l = new java.util.ArrayList<>(); for (Waypoint w : Waypoints.all()) if (sel.isEmpty() || sel.equals(FAV) && w.fav || sel.equals(w.folder)) l.add(w); l.sort(java.util.Comparator.comparing((Waypoint w) -> !w.fav)); return l; } static void favorites() { sel = FAV; }
    static List<String> folders() { var t = new java.util.TreeSet<String>(String.CASE_INSENSITIVE_ORDER); for (Waypoint w : Waypoints.all()) if (w.folder != null && !w.folder.isBlank()) t.add(w.folder); return List.copyOf(t); }
    ListScreen(Screen p) { super(p, "Waypoints", 340, 290); }
    @Override protected void init() {
        ph = Math.min(290, height - 4); place(); if (!sel.isEmpty() && !sel.equals(FAV) && !folders().contains(sel)) sel = ""; List<Waypoint> l = view(); off = Mth.clamp(off, 0, Math.max(0, l.size() - ROWS));
        for (int i = 0; i < ROWS && i + off < l.size(); i++) {
            Waypoint w = l.get(i + off); int y = py + 82 + i * 23;
            var st = new Ui.Button(px + pw - 148, y + 2, 18, 16, w.fav ? "★" : "☆", () -> { w.fav = !w.fav; Waypoints.save(); rebuildWidgets(); }); if (w.fav) st.text = 0xFFFFD54F; addRenderableWidget(st);
            addRenderableWidget(new Ui.Button(px + pw - 126, y + 2, 52, 16, w.visible ? "Sichtbar" : "Aus", () -> { w.visible = !w.visible; Waypoints.save(); rebuildWidgets(); }));
            addRenderableWidget(new Ui.Button(px + pw - 70, y + 2, 58, 16, "Bearbeiten", () -> minecraft.setScreen(new EditScreen(this, w, false))));
        }
        for (int i = 0; i < 3; i++) { int k = i, x = px + 32 + i * 94;
            addRenderableWidget(new Ui.Button(x, py + 40, 16, 16, "–", () -> Waypoint.step(k, -1))); addRenderableWidget(new Ui.Button(x + 72, py + 40, 16, 16, "+", () -> Waypoint.step(k, 1))); }
        List<String> f = new java.util.ArrayList<>(List.of("", FAV)); f.addAll(folders()); int w = Math.min(76, (pw - 24) / f.size() - 3); for (int i = 0; i < f.size() && i < 9; i++) { String q = f.get(i); var b = new Ui.Button(px + 12 + i * (w + 3), py + 61, w, 16, font.plainSubstrByWidth(q.isEmpty() ? "Alle" : q.equals(FAV) ? "★ Favoriten" : q, w - 4), () -> { sel = q; off = 0; rebuildWidgets(); }); addRenderableWidget(sel.equals(q) ? b.accent() : b); }
        addRenderableWidget(new Ui.Button(px + pw - 112, py + ph - 24, 100, 18, "Zurück", this::onClose)); if (!l.isEmpty()) { boolean any = l.stream().anyMatch(q -> q.visible); addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 150, 18, any ? "Alle hier verstecken" : "Alle hier zeigen", () -> { for (Waypoint q : view()) q.visible = !any; Waypoints.save(); rebuildWidgets(); })); }
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off -= (int) Math.signum(v); rebuildWidgets(); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t);
        for (int i = 0; i < 3; i++) { int x = px + 32 + i * 94 + 44, r = Config.get().ranges[i]; g.drawCenteredString(font, Waypoint.CATS[i], x, py + 29, 0xFF000000 | Waypoint.CAT_COLORS[i]); g.drawCenteredString(font, r <= 0 ? "immer" : "bis " + r + " m", x, py + 44, Draw.TEXT); }
        List<Waypoint> l = view();
        if (l.isEmpty() && !Waypoints.all().isEmpty()) { g.drawCenteredString(font, "Hier ist noch nichts. Mit dem Stern werden sie Favoriten.", width / 2, py + 130, Draw.MUTED); return; }
        if (l.isEmpty()) { g.drawCenteredString(font, "Noch keine Waypoints. Drücke im Spiel " + PvpMod.name(PvpMod.MARK) + ".", width / 2, py + 120, Draw.MUTED); return; }
        String here = Waypoints.dim();
        for (int i = 0; i < ROWS && i + off < l.size(); i++) {
            Waypoint w = l.get(i + off); int y = py + 82 + i * 23; Draw.round(g, px + 8, y, pw - 16, 20, 0x0CFFFFFF);
            g.fill(px + 13, y + 4, px + 15, y + 16, 0xFF000000 | w.color);
            g.drawString(font, font.plainSubstrByWidth(w.name, 150), px + 20, y + 2, w.visible ? Draw.TEXT : 0xFF6B7280, false);
            String d = (w.folder == null || w.folder.isBlank() ? "" : w.folder + " › ") + Waypoint.CATS[w.cat()] + " • " + (w.dim.equals(here) ? w.x1 + " / " + w.y1 + " / " + w.z1 : switch (w.dim) { case "minecraft:overworld" -> "Oberwelt"; case "minecraft:the_nether" -> "Nether"; case "minecraft:the_end" -> "End"; default -> w.dim; });
            g.drawString(font, font.plainSubstrByWidth(d, 160), px + 20, y + 11, Draw.MUTED, false);
        }
        if (l.size() > ROWS) { String s = (off + 1) + "–" + Math.min(l.size(), off + ROWS) + " von " + l.size(); g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, Draw.MUTED, false); }
    }
}
