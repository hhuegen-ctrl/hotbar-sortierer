package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.*;
/** Kit für die Trainingswelt auswählen: oben Kit 1 bis 5 zum Selberbauen, darunter die fertigen. */
class KitPick extends Panel {
    private ItemStack[] kit = Loadout.empty(); private int into = -1;
    KitPick(Screen p) { super(p, "Dein Kit", 400, 262); }
    @Override protected void init() {
        pw = Math.min(400, width - 8); ph = Math.min(262, height - 4); place(); int cur = Loadout.pick(), w = (pw - 24 - 16) / 5; boolean in = minecraft.level != null; kit = !in || Loadout.blank(cur) ? Loadout.empty() : Loadout.get(cur, minecraft.level.registryAccess());
        for (int i = 0; i < 5; i++) { int k = i; var b = new Ui.Button(px + 12 + i * (w + 4), py + 40, w, 20, font.plainSubstrByWidth(Loadout.name(i), w - 6), () -> { if (into >= 0) { copy(into, k); return; } choose(k); }); addRenderableWidget(i == cur && into < 0 || into >= 0 ? b.accent() : b); }
        int n = Loadout.Kit.values().length, h = Math.min(21, (ph - 112) / 4); for (int i = 0; i < n; i++) { int k = Loadout.OWN + i; var b = new Ui.Button(px + 12 + i % 2 * 88, py + 80 + i / 2 * h, 85, h - 3, font.plainSubstrByWidth(Loadout.name(k), 80), () -> choose(k)); addRenderableWidget(k == cur ? b.accent() : b); }
        int y = py + ph - 24; if (cur < Loadout.OWN) { var b = new Ui.Button(px + 12, y, 128, 18, Loadout.name(cur) + (Loadout.blank(cur) ? " bauen" : " ändern"), () -> minecraft.setScreen(new KitEdit(this, cur))); b.active = in; addRenderableWidget(b.accent()); } else { var b = new Ui.Button(px + 12, y, 160, 18, into >= 0 ? "Doch nicht" : "In eigenes Kit kopieren", () -> { into = into >= 0 ? -1 : cur; rebuildWidgets(); }); b.active = in; addRenderableWidget(b); } addRenderableWidget(new Ui.Button(px + pw - 92, y, 80, 18, "Fertig", this::onClose).accent());
    }
    private void choose(int k) { into = -1; Config.get().arenaKit = k; Config.save(); rebuildWidgets(); }
    /** Ein fertiges Kit auf einen eigenen Platz legen; ist er belegt, wird vorher gefragt. */
    void copy(int from, int to) { Runnable r = () -> { var q = minecraft.level.registryAccess(); Loadout.put(Loadout.own().get(to), Loadout.get(from, q), Loadout.ender(from, q), q); Loadout.save(); into = -1; Config.get().arenaKit = to; Config.save(); minecraft.setScreen(new KitEdit(this, to)); }; if (Loadout.blank(to)) r.run(); else minecraft.setScreen(new SureScreen(this, "Kit überschreiben?", "Ja, überschreiben", r, Loadout.name(to) + " ist schon belegt.")); }
    /** Fach i im Bild: Rüstung und Nebenhand oben, dann Inventar, unten die Hotbar. */
    static int[] pos(int i, int x, int y) { return i < 9 ? new int[]{x + i * 20, y + 86} : i < 36 ? new int[]{x + (i - 9) % 9 * 20, y + 23 + (i - 9) / 9 * 20} : i < 40 ? new int[]{x + (39 - i) * 20, y} : new int[]{x + 100, y}; }
    static void draw(GuiGraphics g, net.minecraft.client.gui.Font f, ItemStack[] a, int x, int y, int mx, int my, int sel) { draw(g, f, a, x, y, mx, my, sel, 0, 41); }
    static void draw(GuiGraphics g, net.minecraft.client.gui.Font f, ItemStack[] a, int x, int y, int mx, int my, int sel, int from, int to) { for (int i = from; i < to; i++) { int[] p = pos(i, x, y); boolean h = mx >= p[0] && my >= p[1] && mx < p[0] + 18 && my < p[1] + 18; if (i == sel) Draw.round(g, p[0] - 1, p[1] - 1, 20, 20, Draw.ACCENT2); Draw.round(g, p[0], p[1], 18, 18, i == sel ? 0xFF2A303A : h ? Draw.alpha(Draw.ACCENT, .5f) : i < 9 ? 0x38FFFFFF : 0x1CFFFFFF); if (!a[i].isEmpty()) { g.renderItem(a[i], p[0] + 1, p[1] + 1); g.renderItemDecorations(f, a[i], p[0] + 1, p[1] + 1); if (h) g.setTooltipForNextFrame(f, a[i], mx, my); } } }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); int c = Loadout.pick(), x = px + 204; g.drawString(font, into >= 0 ? "Auf welchen Platz soll es?" : "Deine eigenen Kits:", px + 12, py + 29, into >= 0 ? 0xFFFFD54F : Draw.MUTED, false); g.drawString(font, "Fertige Kits:", px + 12, py + 69, Draw.MUTED, false); g.drawString(font, Loadout.name(c), x, py + 69, Draw.ACCENT, false); String s = c >= Loadout.OWN ? Loadout.Kit.values()[c - Loadout.OWN].info : Loadout.blank(c) ? "Noch leer. Klick unten auf „bauen“." : "Selbst gebaut"; g.drawString(font, s, x, py + 81, Draw.MUTED, false);
        if (minecraft.level == null) { g.drawString(font, "Bild gibt es in der Trainingswelt.", x, py + 100, Draw.MUTED, false); return; } draw(g, font, kit, x, py + 96, mx, my, -1); g.drawString(font, "Unterste Reihe: deine Hotbar", x, py + 206, Draw.MUTED, false);
    }
}
