package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import java.util.*;
/** Verzauberungs-Helfer: Werkzeug und Verzauberungen wählen, daneben steht die billigste Reihenfolge. */
class AnvilScreen extends Panel {
    static final Item[] TOOLS = {Items.NETHERITE_SWORD, Items.NETHERITE_AXE, Items.NETHERITE_PICKAXE, Items.NETHERITE_SHOVEL, Items.BOW, Items.CROSSBOW, Items.MACE, Items.TRIDENT, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.ELYTRA, Items.FISHING_ROD}; private static int tool; private static final Set<String> on = new LinkedHashSet<>(); private List<Holder.Reference<Enchantment>> list = List.of(); private int off, offR, n; private Anvil.Plan plan; private List<String> lines = List.of();
    AnvilScreen(Screen p) { super(p, "Verzauberungs-Helfer", 420, 262); }
    static String id(Holder<Enchantment> h) { return h.unwrapKey().map(k -> k.identifier().toString()).orElse(""); }
    static String name(Holder<Enchantment> h) { return Enchantment.getFullname(h, h.value().getMaxLevel()).getString(); }
    static List<Holder.Reference<Enchantment>> fits(net.minecraft.core.HolderLookup.Provider r, Item i) { var s = new ItemStack(i); return r.lookupOrThrow(Registries.ENCHANTMENT).listElements().filter(h -> h.value().canEnchant(s) && !h.is(net.minecraft.tags.EnchantmentTags.CURSE)).sorted(Comparator.comparing(AnvilScreen::name)).toList(); }
    static Anvil.Book book(Holder<Enchantment> h) { return new Anvil.Book(name(h), Math.max(1, h.value().getAnvilCost() / 2) * h.value().getMaxLevel()); }
    @Override protected void init() { ph = Math.min(262, height - 4); place(); list = fits(minecraft.level.registryAccess(), TOOLS[tool]); on.removeIf(s -> list.stream().noneMatch(h -> id(h).equals(s))); n = Math.max(1, (ph - 86) / 15); calc(); addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 90, 18, "Alles abwählen", () -> { on.clear(); calc(); })); addRenderableWidget(new Ui.Button(px + pw - 102, py + ph - 24, 90, 18, "Zurück", this::onClose).accent()); }
    private void calc() {
        offR = 0; List<Anvil.Book> b = new ArrayList<>(); for (var h : list) if (on.contains(id(h))) b.add(book(h)); String it = new ItemStack(TOOLS[tool]).getHoverName().getString(); plan = b.isEmpty() ? null : Anvil.best(it, b); lines = new ArrayList<>(); if (b.isEmpty()) { lines.add("§7Wähl links die Verzauberungen aus."); lines.add("§7Gerechnet wird mit einem neuen"); lines.add("§7Werkzeug und einzelnen Büchern."); return; } if (plan == null) { lines.add("§cDas geht nicht, es wird zu teuer."); lines.add("§7Nimm eine Verzauberung weg."); return; }
        lines.add("§eZusammen " + plan.sum() + " Level"); int i = 1; for (var s : plan.steps()) { lines.add(""); lines.add("§b" + i++ + ". Schritt: " + s.cost() + " Level"); wrap("Links: " + s.left()); wrap("Rechts: " + s.right()); }
    }
    private void wrap(String s) { String c = ""; for (String w : s.split(" ")) { if (font.width(c + w) > pw - 212) { lines.add(c); c = "  "; } c += w + " "; } lines.add(c); }
    void flip(Holder<Enchantment> h) { String k = id(h); if (on.remove(k)) { calc(); return; } for (var o : list) if (on.contains(id(o)) && !Enchantment.areCompatible(h, o)) on.remove(id(o)); if (on.size() < 10) on.add(k); calc(); }
    private int toolAt(double x, double y) { int i = (int) Math.floor((x - px - 12) / 28); return y >= py + 28 && y < py + 48 && i >= 0 && i < TOOLS.length && x - px - 12 - i * 28 < 24 ? i : -1; } private int at(double x, double y) { int i = (int) Math.floor((y - py - 56) / 15); return x >= px + 12 && x < px + 192 && i >= 0 && i < n && i + off < list.size() ? i + off : -1; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int t = toolAt(e.x(), e.y()); if (t >= 0) { tool = t; off = 0; rebuildWidgets(); return true; } int i = at(e.x(), e.y()); if (i >= 0) { flip(list.get(i)); return true; } return super.mouseClicked(e, d); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { int s = (int) Math.signum(v); if (x < px + 196) off = Mth.clamp(off - s, 0, Math.max(0, list.size() - n)); else offR = Mth.clamp(offR - s * 2, 0, Math.max(0, lines.size() - (ph - 92) / 10)); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); int ht = toolAt(mx, my); for (int i = 0; i < TOOLS.length; i++) { int x = px + 12 + i * 28; if (i == tool) Draw.grad(g, x, py + 28, 24, 20, Draw.ACCENT, Draw.ACCENT2); else Draw.round(g, x, py + 28, 24, 20, i == ht ? 0xFF39424F : 0xFF2A303A); g.renderItem(MenuScreen.stack(TOOLS[i]), x + 4, py + 30); } int h = at(mx, my);
        for (int i = 0; i < n && i + off < list.size(); i++) { var e = list.get(i + off); int y = py + 56 + i * 15; boolean a = on.contains(id(e)); if (a) Draw.grad(g, px + 12, y, 180, 14, Draw.dark(), Draw.dark2()); else Draw.round(g, px + 12, y, 180, 14, i + off == h ? 0x50FFFFFF : 0x20FFFFFF); g.drawString(font, font.plainSubstrByWidth(name(e), 168), px + 18, y + 3, a ? 0xFFFFFFFF : 0xFFC5CBD3, false); } if (list.size() > n) { int hh = n * 15 - 1, k = Math.max(8, hh * n / list.size()); g.fill(px + 193, py + 56 + (hh - k) * off / (list.size() - n), px + 195, py + 56 + (hh - k) * off / (list.size() - n) + k, Draw.ACCENT); }
        Draw.round(g, px + 200, py + 56, pw - 212, ph - 86, 0x60000000); for (int i = 0; i + offR < lines.size() && i < (ph - 92) / 10; i++) g.drawString(font, lines.get(i + offR), px + 206, py + 61 + i * 10, Draw.TEXT, false);
    }
}
