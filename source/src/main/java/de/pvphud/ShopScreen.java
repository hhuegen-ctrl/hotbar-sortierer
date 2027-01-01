package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import java.util.*;
/** Einkaufsliste: oben die Listen, darunter was man braucht und schon hat. */
class ShopScreen extends Panel {
    private int off, n, tick; String info = "";
    ShopScreen(Screen p) { super(p, "Einkaufsliste", 380, 262); }
    @Override protected void init() {
        ph = Math.min(262, height - 4); place(); Shop.refresh(); var d = Shop.data(); int x = px + 12, from = Math.max(0, d.open - 2);
        if (d.plans.size() > 1) { addRenderableWidget(new Ui.Button(x, py + 28, 16, 16, "<", () -> tab(-1))); x += 19; } for (int i = from; i < Math.min(d.plans.size(), from + 3); i++) { int k = i; String s = d.plans.get(i).name; var b = new Ui.Button(x, py + 28, 74, 16, font.plainSubstrByWidth(s, 68), () -> { d.open = k; off = 0; info = ""; Shop.save(); rebuildWidgets(); }); addRenderableWidget(i == d.open ? b.accent() : b); x += 77; } if (d.plans.size() > 1) { addRenderableWidget(new Ui.Button(x, py + 28, 16, 16, ">", () -> tab(1))); }
        addRenderableWidget(new Ui.Button(px + pw - 78, py + 28, 66, 16, "Neue Liste", () -> { if (d.plans.size() >= Shop.PLANS) { info = "Mehr als " + Shop.PLANS + " Listen gehen nicht."; return; } minecraft.setScreen(new NewPlan(this)); })); n = Math.max(1, (ph - 120) / 20); var p = Shop.now();
        int y = py + ph - 46, w = (pw - 24 - 8) / 3; var add = new Ui.Button(px + 12, y, w, 18, "+ Item", () -> minecraft.setScreen(new ItemPick(this, Shop.now()))); add.active = p != null; addRenderableWidget(add); var t = new Ui.Button(px + 16 + w, y, w, 18, d.chests ? "Kisten: mitzählen" : "Kisten: egal", () -> { d.chests = !d.chests; Shop.save(); rebuildWidgets(); }); addRenderableWidget(t);
        var del = new Ui.Button(px + 20 + 2 * w, y, w, 18, "Liste löschen", () -> minecraft.setScreen(new SureScreen(this, "Liste löschen?", "Ja, löschen", () -> { d.plans.remove(Shop.now()); Shop.save(); }, p == null ? "" : "„" + p.name + "“ mit " + p.list.size() + " Items", "kommt nicht zurück."))); del.active = p != null; addRenderableWidget(del);
        var buy = new Ui.Button(px + 12, py + ph - 25, pw - 24 - 84, 18, label(), () -> buy(Shop.next(Shop.now()))); buy.active = p != null && !p.list.isEmpty(); addRenderableWidget(buy.accent()); addRenderableWidget(new Ui.Button(px + pw - 92, py + ph - 25, 80, 18, "Zurück", this::onClose));
    }
    private String label() { var p = Shop.now(); if (p == null || p.list.isEmpty()) return "Jetzt kaufen"; var x = Shop.next(p); return x == null ? "Alles da!" : font.plainSubstrByWidth("Jetzt kaufen: " + name(x), pw - 120); }
    static String name(Shop.Need x) { return new ItemStack(x.item()).getHoverName().getString(); }
    private void tab(int k) { var d = Shop.data(); d.open = Math.floorMod(d.open + k, d.plans.size()); off = 0; info = ""; Shop.save(); rebuildWidgets(); }
    void buy(Shop.Need x) { String s = Shop.buy(x); if (s != null) info = s; }
    @Override public void tick() { if (++tick % 20 == 0) { Shop.refresh(); if (!(getFocused() instanceof EditBox)) rebuildWidgets(); } }
    private int at(double x, double y) { var p = Shop.now(); int i = (int) Math.floor((y - py - 62) / 20); return p != null && x >= px + 12 && x < px + pw - 12 && i >= 0 && i < n && i + off < p.list.size() ? i + off : -1; }
    /** Links auf die Zeile sucht das Item, die Knöpfe rechts ändern die Menge. */
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) {
        int i = at(e.x(), e.y()); if (i < 0) return super.mouseClicked(e, d); var p = Shop.now(); var x = p.list.get(i); double r = px + pw - 12 - e.x(); int st = e.hasShiftDown() ? 64 : 1; if (r < 17) p.list.remove(i); else if (r < 34) x.n = Math.min(99_999, x.n + st); else if (r < 51) x.n = Math.max(1, x.n - st); else { buy(x); return true; } off = Mth.clamp(off, 0, Math.max(0, p.list.size() - n)); Shop.save(); rebuildWidgets(); return true;
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { var p = Shop.now(); off = Mth.clamp(off - (int) Math.signum(v), 0, Math.max(0, (p == null ? 0 : p.list.size()) - n)); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); var p = Shop.now(); String s = info; if (s.isEmpty() && p != null) { long ok = p.list.stream().filter(Shop::done).count(); s = ok + " von " + p.list.size() + " fertig. Den Kauf klickst du selbst an."; } g.drawString(font, font.plainSubstrByWidth(s, pw - 24), px + 12, py + 50, info.isEmpty() ? Draw.MUTED : 0xFFFFD54F, false);
        if (p == null || p.list.isEmpty()) { g.drawCenteredString(font, p == null ? "Leg zuerst eine Liste an, oben rechts" : "Noch leer. Drück auf „+ Item“", px + pw / 2, py + 110, Draw.MUTED); return; } int h = at(mx, my);
        for (int i = 0; i < n && i + off < p.list.size(); i++) { var x = p.list.get(i + off); int y = py + 62 + i * 20, r = px + pw - 12; boolean ok = Shop.done(x); Draw.round(g, px + 12, y, pw - 24, 18, ok ? 0x405CE06A : 0x20FFFFFF); if (i + off == h) Draw.grad(g, px + 12, y, pw - 24, 18, Draw.alpha(Draw.ACCENT, .35f), Draw.alpha(Draw.ACCENT2, .12f)); g.renderItem(MenuScreen.stack(x.item()), px + 15, y + 1); g.drawString(font, font.plainSubstrByWidth(name(x), 150), px + 36, y + 5, ok ? 0xFF7BE38B : Draw.TEXT, false);
            String c = Shop.have(x) + " / " + x.n; g.drawString(font, c, r - 60 - font.width(c), y + 5, ok ? 0xFF7BE38B : 0xFFFFD54F, false); String[] b = {"-", "+", "x"}; for (int k = 0; k < 3; k++) { int bx = r - 50 + k * 17; Draw.round(g, bx, y + 2, 14, 14, k == 2 ? 0xFF7A2E33 : 0xFF2A303A); g.drawCenteredString(font, b[k], bx + 7, y + 5, Draw.TEXT); } }
        if (p.list.size() > n) { int hh = n * 20 - 2, k = Math.max(10, hh * n / p.list.size()); g.fill(px + pw - 9, py + 62 + (hh - k) * off / (p.list.size() - n), px + pw - 7, py + 62 + (hh - k) * off / (p.list.size() - n) + k, Draw.ACCENT); }
    }
    /** Name eingeben oder mit einem Vorschlag anfangen. */
    static class NewPlan extends AskScreen {
        NewPlan(Screen p) { super(p, "Neue Liste", "Wofür brauchst du die Sachen?", "z. B. Eisenfarm", 20, Shop.tips().stream().map(x -> x.name).toList(), new Act("Leer", s -> { if (s.isEmpty()) return "Schreib zuerst einen Namen hinein."; Shop.add(FriendEvent.text(s, 20)); return null; }), new Act("Mit Vorschlag", s -> { for (var t : Shop.tips()) if (t.name.equalsIgnoreCase(s)) { Shop.data().plans.add(t); Shop.data().open = Shop.data().plans.size() - 1; Shop.save(); return null; } return "Vorschläge gibt es nur für die drei Farmen."; })); }
    }
    /** Item suchen und Menge eingeben. */
    static class ItemPick extends Panel {
        private final Shop.Plan plan; private List<Item> all; String query = "", count = ""; private int off, n; private String info = "Menge: 64 oder 3s für 3 Stapel";
        ItemPick(Screen p, Shop.Plan l) { super(p, "Item hinzufügen", 300, 250); plan = l; all = BuiltInRegistries.ITEM.stream().filter(i -> i != Items.AIR).toList(); }
        private static String name(Item i) { return new ItemStack(i).getHoverName().getString(); }
        List<Item> found() { String q = query.strip().toLowerCase(Locale.ROOT); if (q.isEmpty()) return List.of(); List<Item> l = new ArrayList<>(); for (Item i : all) if (name(i).toLowerCase(Locale.ROOT).contains(q) || Shop.key(i).replace('_', ' ').contains(q)) l.add(i); l.sort(Comparator.comparingInt((Item i) -> name(i).toLowerCase(Locale.ROOT).startsWith(q) ? 0 : 1).thenComparingInt(i -> name(i).length())); return l; } private List<Item> hits = List.of();
        @Override protected void init() { ph = Math.min(250, height - 4); place(); n = Math.max(1, (ph - 96) / 20); EditBox a = new EditBox(font, px + 12, py + 28, pw - 90, 18, Component.literal("Item")), b = new EditBox(font, px + pw - 72, py + 28, 60, 18, Component.literal("Menge")); a.setMaxLength(40); a.setValue(query); a.setHint(Component.literal("z. B. Trichter").withColor(0x6B7280)); a.setResponder(s -> { query = s; off = 0; hits = found(); }); b.setMaxLength(6); b.setValue(count); b.setHint(Component.literal("Menge").withColor(0x6B7280)); b.setResponder(s -> count = s); addRenderableWidget(a); addRenderableWidget(b); setInitialFocus(a); addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Fertig", this::onClose).accent()); }
        private int at(double x, double y) { int i = (int) Math.floor((y - py - 64) / 20); return x >= px + 12 && x < px + pw - 12 && i >= 0 && i < n && i + off < hits.size() ? i + off : -1; }
        void take(Item i) { int c = Shop.count(count, i); if (c < 0) { info = "Menge so schreiben: 64 oder 3s"; return; } Shop.put(plan, i, c); info = c + "x " + name(i) + " steht drauf"; }
        @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int i = at(e.x(), e.y()); if (i >= 0) { take(hits.get(i)); return true; } return super.mouseClicked(e, d); }
        @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e) { if ((e.key() == 257 || e.key() == 335) && !hits.isEmpty()) { take(hits.get(0)); return true; } return super.keyPressed(e); }
        @Override public boolean mouseScrolled(double x, double y, double h, double v) { off = Mth.clamp(off - (int) Math.signum(v) * 2, 0, Math.max(0, hits.size() - n)); return true; }
        @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); g.drawString(font, font.plainSubstrByWidth(info, pw - 24), px + 12, py + 51, 0xFFC5CBD3, false); int h = at(mx, my); if (hits.isEmpty()) g.drawCenteredString(font, query.isBlank() ? "Schreib oben, was du brauchst" : "Nichts gefunden", px + pw / 2, py + 110, Draw.MUTED); for (int i = 0; i < n && i + off < hits.size(); i++) { Item x = hits.get(i + off); int y = py + 64 + i * 20; Draw.round(g, px + 12, y, pw - 24, 18, 0x20FFFFFF); if (i + off == h) Draw.grad(g, px + 12, y, pw - 24, 18, Draw.alpha(Draw.ACCENT, .4f), Draw.alpha(Draw.ACCENT2, .15f)); g.renderItem(MenuScreen.stack(x), px + 15, y + 1); g.drawString(font, font.plainSubstrByWidth(name(x), 200), px + 36, y + 5, Draw.TEXT, false); g.drawString(font, "+", px + pw - 24, y + 5, Draw.ACCENT, false); } }
    }
}
