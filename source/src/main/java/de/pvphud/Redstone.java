package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.*;
import java.util.*;
/** Redstone-Spickzettel. Jede Zelle: Buchstabe für das Item, danach die Richtung (> < ^ v oder Leerzeichen). */
class Redstone extends Panel {
    record Page(String title, String view, List<String> grid, List<String> text) {}
    private static final Map<Character, Item> KEY = Map.ofEntries(Map.entry('r', Items.REDSTONE), Map.entry('B', Items.STONE), Map.entry('T', Items.REDSTONE_TORCH), Map.entry('O', Items.OBSERVER), Map.entry('P', Items.PISTON), Map.entry('R', Items.REPEATER), Map.entry('K', Items.COMPARATOR), Map.entry('L', Items.REDSTONE_LAMP), Map.entry('H', Items.LEVER), Map.entry('D', Items.STONE_BUTTON), Map.entry('C', Items.COPPER_BULB), Map.entry('Z', Items.SUGAR_CANE), Map.entry('G', Items.GRASS_BLOCK), Map.entry('S', Items.DAYLIGHT_DETECTOR), Map.entry('X', Items.CHEST), Map.entry('W', Items.WATER_BUCKET));
    static final List<Page> PAGES = List.of(
        new Page("Uhr aus Beobachtern", "Von oben", List.of("r O>O<r "), List.of("Zwei Beobachter schauen sich an.", "Sie blinken sehr schnell, ohne Ende.", "Aus: einen davon abbauen.")),
        new Page("Nicht-Schalter (umdrehen)", "Von oben", List.of("H>B T>r L "), List.of("Hebel an: Lampe aus. Hebel aus: Lampe an.", "Die Fackel hängt an der Seite vom Block.")),
        new Page("Und-Schalter", "Von vorne", List.of("T r T ", "B B B ", "H T H "), List.of("Hebel vorne an die äußeren Blöcke,", "eine Fackel vorne an den mittleren.", "Nur wenn beide Hebel an sind, leuchtet sie.")),
        new Page("An/Aus mit einem Knopf", "Von oben", List.of("D>B C K>r L "), List.of("Jeder Druck schaltet die Kupferlampe um.", "Der Komparator liest sie aus:", "Lampe an = Signal an.")),
        new Page("Signal verlängern", "Von oben", List.of("r r r R>r r r "), List.of("Redstone reicht 15 Blöcke weit.", "Ein Verstärker macht es wieder voll stark.", "Rechtsklick: 1 bis 4 Ticks Verzögerung.")),
        new Page("Zuckerrohr-Farm", "Von der Seite", List.of("Z O<r ", "Z P<B ", "Z B B ", "G B B "), List.of("Wächst das Rohr 3 hoch, schlägt der Kolben.", "Der Beobachter schaut zum Zuckerrohr.", "Wasser muss neben dem Gras sein.")),
        new Page("Licht bei Nacht", "Von der Seite", List.of("S ", "L "), List.of("Tageslichtsensor auf die Lampe setzen.", "Einmal rechtsklicken, dann ist er umgedreht.", "Nachts geht das Licht von selbst an.")),
        new Page("Wie voll ist die Kiste?", "Von oben", List.of("X K>r r r "), List.of("Der Komparator misst den Inhalt.", "Je voller die Kiste, desto weiter", "reicht das Signal (0 bis 15).")));
    private static int page;
    Redstone(Screen p) { super(p, "Redstone-Spickzettel", 320, 236); }
    @Override protected void init() { ph = Math.min(236, height - 4); place(); addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 40, 18, "<", () -> page = Math.floorMod(page - 1, PAGES.size()))); addRenderableWidget(new Ui.Button(px + 56, py + ph - 24, 40, 18, ">", () -> page = (page + 1) % PAGES.size())); addRenderableWidget(new Ui.Button(px + pw - 92, py + ph - 24, 80, 18, "Zurück", this::onClose).accent()); }
    static void open(int n) { page = n; }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { page = Math.floorMod(page - (int) Math.signum(v), PAGES.size()); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); Page p = PAGES.get(page); g.drawString(font, p.title, px + 12, py + 30, Draw.ACCENT, false); String n = page + 1 + " von " + PAGES.size(); g.drawCenteredString(font, n, px + 120 + 50, py + ph - 19, Draw.MUTED); g.drawString(font, p.view, px + pw - 12 - font.width(p.view), py + 30, Draw.MUTED, false); int rows = p.grid.size(), cols = p.grid.get(0).length() / 2, c = Math.min(30, 104 / rows), x0 = px + (pw - cols * c) / 2, y0 = py + 46 + (104 - rows * c) / 2; Draw.round(g, px + 12, py + 42, pw - 24, 112, 0x50000000);
        for (int y = 0; y < rows; y++) for (int x = 0; x < cols; x++) { char k = p.grid.get(y).charAt(x * 2), d = p.grid.get(y).charAt(x * 2 + 1); int a = x0 + x * c, b = y0 + y * c; g.fill(a, b, a + c - 1, b + c - 1, 0x30FFFFFF); if (k == ' ') continue; g.renderItem(MenuScreen.stack(KEY.get(k)), a + (c - 17) / 2, b + (c - 17) / 2); if (d != ' ') { g.nextStratum(); String s = d == '>' ? "→" : d == '<' ? "←" : d == '^' ? "↑" : "↓"; g.drawString(font, s, a + c - 9, b + c - 10, 0xFFFFD54F, true); } if (mx >= a && mx < a + c && my >= b && my < b + c) { String s = new ItemStack(KEY.get(k)).getHoverName().getString(); g.nextStratum(); Draw.round(g, mx - font.width(s) / 2 - 4, my - 16, font.width(s) + 8, 13, 0xF0101318); g.drawCenteredString(font, s, mx, my - 13, Draw.TEXT); } }
        for (int i = 0; i < p.text.size(); i++) g.drawCenteredString(font, p.text.get(i), px + pw / 2, py + 161 + i * 12, Draw.TEXT);
    }
}
