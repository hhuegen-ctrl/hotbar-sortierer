package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
/** Jede Strukturart einzeln ein- und ausschalten. */
class FinderScreen extends Panel {
    FinderScreen(Screen p) { super(p, "Welche Strukturen suchen?", 360, 246); }
    @Override protected void init() {
        ph = Math.min(246, height - 4); place(); var k = Finder.Kind.values(); int h = Math.min(18, (ph - 62) / 10);
        for (int i = 0; i < k.length; i++) { var x = k[i]; addRenderableWidget(new Ui.Toggle(px + 10 + i % 2 * 172, py + 30 + i / 2 * h, 168, x.title, 18, x::on, v -> { if (v) Config.get().structs.add(x.name()); else Config.get().structs.remove(x.name()); })); }
        int y = py + ph - 25; addRenderableWidget(new Ui.Button(px + 12, y, 76, 18, "Alle an", () -> { for (var x : k) Config.get().structs.add(x.name()); Config.save(); })); addRenderableWidget(new Ui.Button(px + 94, y, 76, 18, "Alle aus", () -> { Config.get().structs.clear(); Config.save(); })); addRenderableWidget(new Ui.Button(px + pw - 102, y, 90, 18, "Fertig", this::onClose).accent());
    }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); var k = Finder.Kind.values(); int h = Math.min(18, (ph - 62) / 10); for (int i = 0; i < k.length; i++) g.renderItem(MenuScreen.stack(k[i].icon), px + 14 + i % 2 * 172, py + 30 + i / 2 * h); }
}
