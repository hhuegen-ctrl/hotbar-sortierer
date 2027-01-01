package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import java.util.*;
/** Brau-Anleitung. Die Wege kommen direkt aus den Regeln des Spiels, sie stimmen also immer. */
class Brew extends Panel {
    record Way(Holder<Potion> potion, List<Item> items) {} private static List<Way> ways; private static Object from; private int pick, off, n;
    Brew(Screen p) { super(p, "Brau-Anleitung", 380, 250); }
    /** Von der Wasserflasche aus alles durchprobieren: der kürzeste Weg zu jedem Trank. */
    static List<Way> ways(PotionBrewing b) {
        if (ways != null && from == b) return ways; from = b; List<Item> in = BuiltInRegistries.ITEM.stream().filter(i -> i != Items.AIR && b.isIngredient(new ItemStack(i))).toList(); Map<Holder<Potion>, List<Item>> m = new LinkedHashMap<>(); ArrayDeque<Holder<Potion>> q = new ArrayDeque<>(); m.put(Potions.WATER, List.of()); q.add(Potions.WATER);
        while (!q.isEmpty()) { var p = q.poll(); var s = PotionContents.createItemStack(Items.POTION, p); for (Item i : in) { var g = new ItemStack(i); if (!b.hasPotionMix(s, g)) continue; var r = b.mix(g, s).get(DataComponents.POTION_CONTENTS); if (r == null || r.potion().isEmpty()) continue; var t = r.potion().get(); if (m.containsKey(t)) continue; List<Item> l = new ArrayList<>(m.get(p)); l.add(i); m.put(t, l); q.add(t); } }
        List<Way> l = new ArrayList<>(); m.forEach((p, i) -> { if (!p.value().getEffects().isEmpty()) l.add(new Way(p, i)); }); l.sort(Comparator.comparing(Brew::name)); return ways = l;
    }
    static String name(Way w) { String k = w.potion.unwrapKey().map(x -> x.identifier().getPath()).orElse(""), s = PotionContents.createItemStack(Items.POTION, w.potion).getHoverName().getString(); return s + (k.startsWith("long_") ? " (lang)" : k.startsWith("strong_") ? " (stark)" : ""); }
    @Override protected void init() { ph = Math.min(250, height - 4); place(); n = Math.max(1, (ph - 58) / 15); addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Zurück", this::onClose).accent()); }
    private List<Way> list() { return ways(minecraft.level.potionBrewing()); } private int at(double x, double y) { int i = (int) Math.floor((y - py - 30) / 15); return x >= px + 12 && x < px + 182 && i >= 0 && i < n && i + off < list().size() ? i + off : -1; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int i = at(e.x(), e.y()); if (i >= 0) { pick = i; return true; } return super.mouseClicked(e, d); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off = Mth.clamp(off - (int) Math.signum(v) * 2, 0, Math.max(0, list().size() - n)); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); var l = list(); if (l.isEmpty()) return; pick = Math.min(pick, l.size() - 1); int h = at(mx, my); for (int i = 0; i < n && i + off < l.size(); i++) { int y = py + 30 + i * 15; if (i + off == pick) Draw.grad(g, px + 12, y, 170, 14, Draw.dark(), Draw.dark2()); else Draw.round(g, px + 12, y, 170, 14, i + off == h ? 0x50FFFFFF : 0x20FFFFFF); g.drawString(font, font.plainSubstrByWidth(name(l.get(i + off)), 160), px + 17, y + 3, i + off == pick ? 0xFFFFFFFF : 0xFFC5CBD3, false); } int hh = n * 15 - 1, k = Math.max(8, hh * n / l.size()); if (l.size() > n) g.fill(px + 183, py + 30 + (hh - k) * off / (l.size() - n), px + 185, py + 30 + (hh - k) * off / (l.size() - n) + k, Draw.ACCENT);
        Way w = l.get(pick); int x = px + 192, y = py + 30; Draw.round(g, x - 2, y, pw - 202, ph - 60, 0x60000000); g.renderItem(MenuScreen.stack(Items.BLAZE_POWDER), x + 2, y + 3); g.drawString(font, "Lohenstaub als Brennstoff", x + 22, y + 7, Draw.MUTED, false); y += 22; g.renderItem(PotionContents.createItemStack(Items.POTION, Potions.WATER), x + 2, y); g.drawString(font, "3 Wasserflaschen", x + 22, y + 4, Draw.TEXT, false); y += 19; for (int i = 0; i < w.items.size(); i++) { g.renderItem(MenuScreen.stack(w.items.get(i)), x + 2, y); g.drawString(font, font.plainSubstrByWidth(i + 1 + ". " + new ItemStack(w.items.get(i)).getHoverName().getString(), pw - 232), x + 22, y + 4, Draw.ACCENT, false); y += 18; }
        y = py + ph - 74; g.drawString(font, "Danach, wenn du willst:", x + 2, y, 0xFFC5CBD3, false); g.renderItem(MenuScreen.stack(Items.GUNPOWDER), x + 2, y + 10); g.drawString(font, "Wurftrank", x + 20, y + 14, Draw.TEXT, false); g.renderItem(MenuScreen.stack(Items.DRAGON_BREATH), x + 80, y + 10); g.drawString(font, "Wolke", x + 98, y + 14, Draw.TEXT, false); if (ph > 245) g.drawString(font, "(Wolke: erst Wurftrank brauen)", x + 2, y + 29, Draw.MUTED, false);
    }
}
