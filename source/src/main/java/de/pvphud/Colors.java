package de.pvphud;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import java.util.*;
/** Farb-Helfer: Welche Blöcke passen zu einem Block? Vergleicht die Durchschnittsfarben der echten Bilder. */
class Colors extends Panel {
    record Tone(Item item, float l, float a, float b, int rgb) {} private static List<Tone> all; private static Item pick = Items.STONE; private String query = ""; private List<Tone> near = List.of(), line = List.of(), other = List.of();
    Colors(Screen p) { super(p, "Farb-Helfer", 340, 250); if (minecraft() != null && minecraft().player != null && minecraft().player.getMainHandItem().getItem() instanceof BlockItem b && tone(b) != null) pick = b; }
    private static Minecraft minecraft() { return Minecraft.getInstance(); }
    static List<Tone> all() {
        if (all != null) return all; List<Tone> l = new ArrayList<>(); var sh = minecraft().getBlockRenderer().getBlockModelShaper(); for (Block b : BuiltInRegistries.BLOCK) { var s = b.defaultBlockState(); if (!(b.asItem() instanceof BlockItem i) || !s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || !s.canOcclude()) continue; String k = BuiltInRegistries.BLOCK.getKey(b).getPath(); if (k.startsWith("infested") || k.contains("command_block") || k.contains("structure") || k.equals("jigsaw") || k.startsWith("waxed") || k.contains("test_") || k.equals("barrier") || k.contains("spawner")) continue;
            var c = sh.getParticleIcon(s).contents(); NativeImage im = c.originalImage; long r = 0, g = 0, bl = 0, n = 0; try { for (int y = 0; y < c.height(); y++) for (int x = 0; x < c.width(); x++) { int p = im.getPixel(x, y); if (p >>> 24 < 128) continue; r += p >> 16 & 255; g += p >> 8 & 255; bl += p & 255; n++; } } catch (RuntimeException e) { continue; } if (n == 0) continue; int q = (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (bl / n); float[] v = lab(q); l.add(new Tone(i, v[0], v[1], v[2], q)); } return all = l;
    }
    static float[] lab(int c) { double[] v = {(c >> 16 & 255) / 255.0, (c >> 8 & 255) / 255.0, (c & 255) / 255.0}; for (int i = 0; i < 3; i++) v[i] = v[i] > .04045 ? Math.pow((v[i] + .055) / 1.055, 2.4) : v[i] / 12.92; double x = f((.4124 * v[0] + .3576 * v[1] + .1805 * v[2]) / .9505), y = f(.2126 * v[0] + .7152 * v[1] + .0722 * v[2]), z = f((.0193 * v[0] + .1192 * v[1] + .9505 * v[2]) / 1.089); return new float[]{(float) (116 * y - 16), (float) (500 * (x - y)), (float) (200 * (y - z))}; }
    private static double f(double t) { return t > .008856 ? Math.cbrt(t) : 7.787 * t + 16 / 116.0; }
    static Tone tone(Item i) { for (Tone t : all()) if (t.item == i) return t; return null; }
    private static List<Tone> close(float l, float a, float b, int n, Set<Item> not) { return all().stream().filter(t -> !not.contains(t.item)).sorted(Comparator.comparingDouble(t -> sq(t.l - l) + sq(t.a - a) + sq(t.b - b))).limit(n).toList(); } private static double sq(double d) { return d * d; }
    static List<Tone> similar(Item i) { Tone t = tone(i); return close(t.l, t.a, t.b, 14, Set.of(i)); }
    /** Von dunkel nach hell im selben Farbton. */
    static List<Tone> shades(Item i) { Tone t = tone(i); List<Tone> l = new ArrayList<>(); Set<Item> used = new HashSet<>(Set.of(i)); for (int k = -4; k <= 4; k++) { if (k == 0) { l.add(t); continue; } float w = t.l + k * 9; if (w < 4 || w > 99) continue; var c = close(w, t.a, t.b, 1, used).get(0); l.add(c); used.add(c.item); } l.sort(Comparator.comparingDouble(Tone::l)); return l; }
    static List<Tone> contrast(Item i) { Tone t = tone(i); double c = Math.hypot(t.a, t.b); return c < 8 ? close(t.l > 50 ? 25 : 80, 30, 40, 7, Set.of(i)) : close(t.l > 50 ? t.l - 20 : t.l + 20, -t.a, -t.b, 7, Set.of(i)); }
    private void update() { near = similar(pick); line = shades(pick); other = contrast(pick); }
    @Override protected void init() { ph = Math.min(250, height - 4); place(); if (tone(pick) == null) pick = Items.STONE; update(); EditBox b = new EditBox(font, px + 12, py + 28, pw - 24, 18, Component.literal("Block")); b.setMaxLength(40); b.setValue(query); b.setHint(Component.literal("Block suchen oder unten anklicken").withColor(0x6B7280)); b.setResponder(s -> query = s); addRenderableWidget(b); setInitialFocus(b); addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Zurück", this::onClose).accent()); }
    private List<Tone> hits() { String q = query.strip().toLowerCase(Locale.ROOT); return q.isEmpty() ? List.of() : all().stream().filter(t -> new ItemStack(t.item).getHoverName().getString().toLowerCase(Locale.ROOT).contains(q) || Shop.key(t.item).replace('_', ' ').contains(q)).limit(14).toList(); }
    private record Cell(Tone t, int x, int y) {}
    private List<Cell> cells() { List<Cell> l = new ArrayList<>(); var h = hits(); if (!h.isEmpty()) { for (int i = 0; i < h.size(); i++) l.add(new Cell(h.get(i), px + 14 + i % 14 * 22, py + 64)); return l; } for (int i = 0; i < near.size(); i++) l.add(new Cell(near.get(i), px + 14 + i % 14 * 22, py + 98)); for (int i = 0; i < line.size(); i++) l.add(new Cell(line.get(i), px + 14 + i * 22, py + 138)); for (int i = 0; i < other.size(); i++) l.add(new Cell(other.get(i), px + 14 + i * 22, py + 178)); return l; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { for (Cell c : cells()) if (e.x() >= c.x && e.x() < c.x + 20 && e.y() >= c.y && e.y() < c.y + 20) { pick = c.t.item; query = ""; rebuildWidgets(); return true; } return super.mouseClicked(e, d); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); Tone p = tone(pick); if (hits().isEmpty()) { g.fill(px + 14, py + 54, px + 34, py + 74, 0xFF000000 | p.rgb); g.renderItem(MenuScreen.stack(pick), px + 16, py + 56); g.drawString(font, new ItemStack(pick).getHoverName(), px + 42, py + 60, Draw.TEXT, false); String[] s = {"Sieht ähnlich aus", "Farbverlauf von dunkel nach hell", "Gegensatz, zum Beispiel für Ränder"}; for (int i = 0; i < 3; i++) g.drawString(font, s[i], px + 14, py + 86 + i * 40, Draw.ACCENT, false); } else g.drawString(font, "Klick auf einen Block:", px + 14, py + 52, Draw.ACCENT, false); String name = null;
        for (Cell c : cells()) { boolean h = mx >= c.x && mx < c.x + 20 && my >= c.y && my < c.y + 20; g.fill(c.x, c.y, c.x + 20, c.y + 20, h ? 0xFFFFFFFF : 0xFF000000 | c.t.rgb); g.renderItem(MenuScreen.stack(c.t.item), c.x + 2, c.y + 2); if (h) name = new ItemStack(c.t.item).getHoverName().getString(); } g.drawCenteredString(font, name == null ? "Klick auf einen Block, um damit weiterzusuchen" : name, px + pw / 2, py + 207, name == null ? Draw.MUTED : Draw.TEXT);
    }
}
