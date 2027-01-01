package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import java.util.*;
/** Liste von allem, was in den Kisten der Nähe liegt. Ein Klick zeigt den Weg. */
class ChestScreen extends Panel {
    private record Row(Item item, String name, int count, int boxes) {} private List<Row> all = List.of(); private String query = ""; private int off, n; private boolean loaded;
    ChestScreen(Screen p) { super(p, "Was suchst du?", 300, 250); }
    @Override protected void init() {
        ph = Math.min(250, height - 4); place(); EditBox b = new EditBox(font, px + 12, py + 28, pw - 24, 18, Component.literal("Item")); b.setMaxLength(40); b.setValue(query); b.setHint(Component.literal("z. B. Diamant").withColor(0x6B7280)); b.setResponder(s -> { query = s; off = 0; }); addRenderableWidget(b); setInitialFocus(b); addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Zurück", this::onClose).accent()); n = Math.max(1, (ph - 82) / 20);
        if (!loaded) { loaded = true; Chests.scan(l -> { Map<String, int[]> m = new HashMap<>(); for (var s : l) s.items.forEach((k, v) -> { int[] a = m.computeIfAbsent(k, x -> new int[2]); a[0] += v; a[1]++; }); List<Row> r = new ArrayList<>(); m.forEach((k, v) -> { Item i = Chests.item(k); if (i != Items.AIR) r.add(new Row(i, new ItemStack(i).getHoverName().getString(), v[0], v[1])); }); r.sort(Comparator.comparingInt(Row::count).reversed()); all = r; }); }
    }
    private List<Row> rows() { String q = query.strip().toLowerCase(Locale.ROOT); return q.isEmpty() ? all : all.stream().filter(r -> r.name.toLowerCase(Locale.ROOT).contains(q)).toList(); }
    private int at(double x, double y) { int i = (int) Math.floor((y - py - 52) / 20); return x >= px + 12 && x < px + pw - 12 && i >= 0 && i < n && i + off < rows().size() ? i + off : -1; }
    private void go(Row r) { minecraft.setScreen(null); Chests.find(r.item); }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int i = at(e.x(), e.y()); if (i >= 0 && e.button() == 0) { go(rows().get(i)); return true; } return super.mouseClicked(e, d); }
    @Override public boolean keyPressed(KeyEvent e) { if ((e.key() == 257 || e.key() == 335) && !rows().isEmpty()) { go(rows().get(0)); return true; } return super.keyPressed(e); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off = Mth.clamp(off - (int) Math.signum(v) * 2, 0, Math.max(0, rows().size() - n)); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); var l = rows(); int h = at(mx, my); if (l.isEmpty()) { g.drawCenteredString(font, all.isEmpty() ? "Noch keine Kiste in der Nähe bekannt" : "Nichts gefunden", px + pw / 2, py + 90, Draw.MUTED); return; }
        for (int i = 0; i < n && i + off < l.size(); i++) { Row r = l.get(i + off); int y = py + 52 + i * 20; Draw.round(g, px + 12, y, pw - 24, 18, 0x20FFFFFF); if (i + off == h) Draw.grad(g, px + 12, y, pw - 24, 18, Draw.alpha(Draw.ACCENT, .4f), Draw.alpha(Draw.ACCENT2, .15f)); g.renderItem(MenuScreen.stack(r.item), px + 15, y + 1); g.drawString(font, font.plainSubstrByWidth(r.name, 130), px + 36, y + 5, Draw.TEXT, false); String s = r.count + " in " + r.boxes + (r.boxes == 1 ? " Kiste" : " Kisten"); g.drawString(font, s, px + pw - 18 - font.width(s), y + 5, 0xFFC5CBD3, false); }
    }
}
