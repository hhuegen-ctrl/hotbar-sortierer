package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.*;
/** Alle fertigen Pläne mit Suche, Kategorien, Bild und Empfehlung für eine Fläche. */
class CatalogScreen extends Panel {
    static final String[] CAT = {"Traps", "Bases", "Anderes"}; private static String query = ""; int cat; String sub; List<Catalog.Hit> list = List.of(); private List<String> subs; private int off, soff, pick, rot; private Plan.Bp bp; private Catalog.Entry shown; private boolean warm;
    CatalogScreen(Screen p, int cat, String sub) { super(p, "Pläne", 470, 270); this.cat = cat; this.sub = sub; }
    private int rows() { return Math.max(1, (ph - 80) / 22); } private int srows() { return Math.max(1, (ph - 80) / 17); } private int lx() { return px + 124; } private int lw() { return pw - 124 - 160; }
    private Catalog.Area area() { return Catalog.area; }
    void filter() {
        List<Catalog.Hit> l = new ArrayList<>(); String q = query.toLowerCase(Locale.ROOT).strip(); List<Catalog.Hit> src; if (area() != null) src = Catalog.best(cat, area()); else { src = new ArrayList<>(); for (var e : Catalog.all()) if (e.cat == cat) src.add(new Catalog.Hit(e, 0, "", false)); src = Catalog.mix(src); }
        for (var h : src) { var e = h.e(); if (sub != null && !e.sub.equals(sub)) continue; if (!q.isEmpty()) { String t = (e.name + " " + e.sub + " " + e.info).toLowerCase(Locale.ROOT); boolean ok = true; for (String w : q.split("\\s+")) ok &= t.contains(w); if (!ok) continue; } if (fav && !Config.get().planFav.contains(e.name)) continue; l.add(h); } list = l; pick = Mth.clamp(pick, 0, Math.max(0, l.size() - 1)); off = Mth.clamp(off, 0, Math.max(0, l.size() - rows()));
    } private boolean fav;
    private void reset() { off = pick = 0; rebuildWidgets(); }
    @Override protected void init() {
        Catalog.warm(); pw = Math.min(470, width - 4); ph = Math.min(270, height - 4); place(); warm = Catalog.ready; subs = new ArrayList<>(Catalog.subs(cat).keySet()); filter();
        for (int i = 0; i < 3; i++) { int k = i; var b = new Ui.Button(px + 12 + i * 62, py + 28, 58, 17, CAT[i], () -> { cat = k; sub = null; soff = 0; reset(); }); addRenderableWidget(cat == i ? b.accent() : b); } var fb = new Ui.Button(px + 198, py + 28, 58, 17, "Favoriten", () -> { fav = !fav; reset(); }); addRenderableWidget(fav ? fb.accent() : fb);
        EditBox e = new EditBox(font, px + 262, py + 28, pw - 274, 17, Component.literal("Suchen")); e.setMaxLength(40); e.setValue(query); e.setHint(Component.literal("Suchen ...").withColor(0x6B7280)); e.setResponder(s -> { query = s; off = pick = 0; filter(); load(); }); addRenderableWidget(e);
        boolean can = minecraft.level != null && !Plan.locked(); var a = new Ui.Button(px + 12, py + ph - 26, 106, 18, area() == null ? "Fläche markieren" : "Fläche löschen", () -> { if (area() != null) { Catalog.area = null; reset(); } else Plan.mark(cat); }); a.active = can || area() != null; addRenderableWidget(a.accent()); int rx = px + pw - 152;
        addRenderableWidget(new Ui.Button(rx, py + ph - 48, 66, 18, "Drehen", () -> rot = (rot + 1) % 4)); addRenderableWidget(new Ui.Button(rx + 70, py + ph - 48, 70, 18, shown != null && Config.get().planFav.contains(shown.name) ? "★ Favorit" : "☆ Merken", () -> { if (shown == null) return; var f = Config.get().planFav; if (!f.remove(shown.name)) f.add(shown.name); Config.save(); rebuildWidgets(); })); var z = new Ui.Button(rx, py + ph - 26, 66, 18, "Zeigen", this::use); z.active = can && !list.isEmpty(); addRenderableWidget(z.accent()); addRenderableWidget(new Ui.Button(rx + 70, py + ph - 26, 70, 18, "Zurück", this::onClose)); load();
    }
    private void load() { Catalog.Entry e = list.isEmpty() ? null : list.get(pick).e(); if (e != shown) { shown = e; bp = e == null ? null : e.make(); } }
    private void use() { if (list.isEmpty()) return; var e = list.get(pick).e(); PlanList.allow(this, () -> { if (area() != null) { Catalog.put(e, area()); minecraft.setScreen(null); PvpMod.msg("Taste " + PvpMod.name(PvpMod.PLAN) + ": drehen, schieben, Material"); } else Plan.place(e.make()); }); }
    @Override public void tick() { if (!warm && Catalog.ready) rebuildWidgets(); }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) {
        if (super.mouseClicked(e, d)) return true; double x = e.x(), y = e.y() - py - 50; if (y < 0) return false; if (x >= px + 12 && x < px + 118) { int i = (int) (y / 17) + soff; if (y / 17 < srows() && i <= subs.size()) { sub = i == 0 ? null : subs.get(i - 1); reset(); return true; } } else if (x >= lx() && x < lx() + lw()) { int i = (int) (y / 22) + off; if (y / 22 < rows() && i < list.size()) { pick = i; rebuildWidgets(); if (d) use(); return true; } } return false;
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { if (x < px + 120) soff = Mth.clamp(soff - (int) Math.signum(v), 0, Math.max(0, subs.size() + 1 - srows())); else off = Mth.clamp(off - (int) Math.signum(v) * 3, 0, Math.max(0, list.size() - rows())); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); String top = area() == null ? list.size() + " Pläne" : "Fläche " + area().w() + " x " + area().d() + ", " + (area().up() >= 40 ? "oben frei" : area().up() + " hoch") + ": " + list.size() + " passen"; g.drawString(font, top, px + pw - 12 - font.width(top), py + 10, area() == null ? Draw.SOFT : Draw.GOOD, false); var cnt = Catalog.subs(cat); int y0 = py + 50;
        for (int i = 0; i < srows() && i + soff <= subs.size(); i++) { int k = i + soff, y = y0 + i * 17; String s = k == 0 ? "Alle" : subs.get(k - 1), n = "" + (k == 0 ? Catalog.count(cat) : cnt.get(s)); boolean on = k == 0 ? sub == null : s.equals(sub), h = mx >= px + 12 && mx < px + 118 && my >= y && my < y + 16; Draw.round(g, px + 12, y, 106, 15, on ? Draw.alpha(Draw.ACCENT, .35f) : h ? 0x28FFFFFF : 0x12FFFFFF); g.drawString(font, font.plainSubstrByWidth(s, 78), px + 16, y + 4, on ? Draw.TEXT : Draw.SOFT, false); g.drawString(font, n, px + 114 - font.width(n), y + 4, Draw.MUTED, false); }
        int x = lx(), w = lw(); if (area() != null && !Catalog.ready) Draw.center(g, font, "Ich messe alle Pläne aus ...", x + w / 2, y0 + 40, Draw.TEXT); else if (list.isEmpty()) Draw.center(g, font, area() != null ? "Hier passt leider nichts." : "Nichts gefunden", x + w / 2, y0 + 40, Draw.TEXT);
        for (int i = 0; i < rows() && i + off < list.size(); i++) { int k = i + off, y = y0 + i * 22; var h = list.get(k); var e = h.e(); boolean on = k == pick, hov = mx >= x && mx < x + w && my >= y && my < y + 21; Draw.round(g, x, y, w, 20, on ? Draw.alpha(Draw.ACCENT, .35f) : hov ? 0x28FFFFFF : 0x12FFFFFF); g.drawString(font, font.plainSubstrByWidth((area() != null ? (k + 1) + ". " : "") + e.name, w - 8), x + 4, y + 2, Draw.TEXT, false); g.drawString(font, font.plainSubstrByWidth(area() != null ? h.why() : e.sub, w - 44), x + 4, y + 11, Draw.MUTED, false); if (e.power > 0) for (int s = 0; s < 5; s++) g.fill(x + w - 34 + s * 6, y + 13, x + w - 30 + s * 6, y + 17, s < e.power ? 0xFFFF6B5C : 0x30FFFFFF); }
        if (list.size() > rows()) { int th = rows() * 22 - 2, b = Math.max(8, th * rows() / list.size()); g.fill(x + w + 2, y0 + (th - b) * off / Math.max(1, list.size() - rows()), x + w + 4, y0 + (th - b) * off / Math.max(1, list.size() - rows()) + b, Draw.alpha(Draw.ACCENT, .8f)); }
        if (shown == null || bp == null) return; int rx = px + pw - 152, pe = py + ph - 52, tx = pe - 62; Draw.round(g, rx, y0, 140, tx - y0 - 4, 0x40000000); Iso.draw(g, bp, rot, rx + 3, y0 + 3, 134, tx - y0 - 10); int y = tx; for (var l : font.split(Component.literal(shown.name), 140)) { if (y > tx + 9) break; g.drawString(font, l, rx, y, Draw.ACCENT, false); y += 9; } g.drawString(font, bp.w() + "x" + bp.h() + "x" + bp.d() + ", " + bp.count() + " Blöcke" + (bp.sink() > 0 ? ", " + bp.sink() + " tief" : ""), rx, y, Draw.SOFT, false); y += 10; for (var l : font.split(Component.literal(shown.info), 140)) { if (y + 8 > pe) break; g.drawString(font, l, rx, y, Draw.MUTED, false); y += 9; }
    }
}
