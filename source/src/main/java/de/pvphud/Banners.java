package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.banner.BannerFlagModel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.*;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.*;
import java.util.*;
/** Banner gestalten und danach Schritt für Schritt am Webstuhl nachbauen. */
class Banners extends Panel {
    static class Layer { String id = ""; int color; } static class Banner { int base; List<Layer> layers = new ArrayList<>(); } static class Data { List<Banner> list = new ArrayList<>(); int pick; }
    static final int SLOTS = 6, MAX = 6, CW = 15, CH = 24; private static final java.nio.file.Path FILE = Config.DIR.resolve("banner.json"); private static Data data; private static int color = DyeColor.WHITE.getId(); static boolean steps; private BannerFlagModel flag; private List<Holder<BannerPattern>> all = List.of(); private int row; private float off;
    static Data data() { if (data == null) { data = Config.read(FILE, Data.class); if (data == null || data.list == null) data = new Data(); data.list.removeIf(b -> b == null || b.layers == null); while (data.list.size() < SLOTS) { Banner b = new Banner(); b.base = new int[]{14, 11, 15, 0, 5, 4}[data.list.size()]; data.list.add(b); } data.pick = Mth.clamp(data.pick, 0, SLOTS - 1); } return data; } static void save() { Config.write(FILE, data()); }
    private static final Map<TagKey<BannerPattern>, Item> ITEM = new LinkedHashMap<>(); static { ITEM.put(BannerPatternTags.PATTERN_ITEM_FLOWER, Items.FLOWER_BANNER_PATTERN); ITEM.put(BannerPatternTags.PATTERN_ITEM_CREEPER, Items.CREEPER_BANNER_PATTERN); ITEM.put(BannerPatternTags.PATTERN_ITEM_SKULL, Items.SKULL_BANNER_PATTERN); ITEM.put(BannerPatternTags.PATTERN_ITEM_MOJANG, Items.MOJANG_BANNER_PATTERN); ITEM.put(BannerPatternTags.PATTERN_ITEM_GLOBE, Items.GLOBE_BANNER_PATTERN); ITEM.put(BannerPatternTags.PATTERN_ITEM_PIGLIN, Items.PIGLIN_BANNER_PATTERN); ITEM.put(BannerPatternTags.PATTERN_ITEM_FLOW, Items.FLOW_BANNER_PATTERN); ITEM.put(BannerPatternTags.PATTERN_ITEM_GUSTER, Items.GUSTER_BANNER_PATTERN); ITEM.put(BannerPatternTags.PATTERN_ITEM_FIELD_MASONED, Items.FIELD_MASONED_BANNER_PATTERN); ITEM.put(BannerPatternTags.PATTERN_ITEM_BORDURE_INDENTED, Items.BORDURE_INDENTED_BANNER_PATTERN); }
    /** Woher man die Vorlage bekommt. */
    static String source(Item i) { return i == Items.FLOWER_BANNER_PATTERN ? "Papier + Margerite" : i == Items.CREEPER_BANNER_PATTERN ? "Papier + Creeper-Kopf" : i == Items.SKULL_BANNER_PATTERN ? "Papier + Witherskelett-Schädel" : i == Items.MOJANG_BANNER_PATTERN ? "Papier + verzauberter goldener Apfel" : i == Items.GLOBE_BANNER_PATTERN ? "vom Kartografen (Meister)" : i == Items.PIGLIN_BANNER_PATTERN ? "aus Kisten in Bastionen" : i == Items.FIELD_MASONED_BANNER_PATTERN ? "Papier + Ziegelsteine" : i == Items.BORDURE_INDENTED_BANNER_PATTERN ? "Papier + Ranken" : "aus Tresoren in Prüfungskammern"; }
    static Item item(Holder<BannerPattern> h) { for (var e : ITEM.entrySet()) if (h.is(e.getKey())) return e.getValue(); return null; }
    static String name(Holder<BannerPattern> h, int c) { return Component.translatable(h.value().translationKey() + "." + DyeColor.byId(c).getName()).getString(); }
    Banners(Screen p) { super(p, "Banner-Editor", 400, 270); }
    Banner cur() { return data().list.get(data().pick); }
    private Holder<BannerPattern> find(String id) { for (var h : all) if (h.getRegisteredName().equals(id)) return h; return null; }
    private BannerPatternLayers layers(List<Layer> l, int n) { var b = new BannerPatternLayers.Builder(); for (int i = 0; i < n; i++) { var h = find(l.get(i).id); if (h != null) b.add(h, DyeColor.byId(l.get(i).color)); } return b.build(); }
    static Item dye(int c) { return DyeItem.byColor(DyeColor.byId(c)); } static Item wool(int c) { return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(DyeColor.byId(c).getName() + "_wool")); }
    private static String nm(Item i) { return new ItemStack(i).getHoverName().getString(); }
    @Override protected void init() {
        pw = Math.min(400, width - 8); ph = Math.min(270, height - 4); place(); flag = new BannerFlagModel(minecraft.getEntityModels().bakeLayer(ModelLayers.STANDING_BANNER_FLAG)); if (minecraft.level != null && all.isEmpty()) { var r = minecraft.level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN); List<Holder<BannerPattern>> l = new ArrayList<>(); r.getTagOrEmpty(BannerPatternTags.NO_ITEM_REQUIRED).forEach(l::add); for (var t : ITEM.keySet()) r.getTagOrEmpty(t).forEach(l::add); all = l; for (Banner b : data().list) b.layers.removeIf(x -> x == null || find(x.id) == null); }
        int y = py + ph - 24; for (int i = 0; i < SLOTS; i++) { int k = i; var b = new Ui.Button(px + 12 + i * 20, y, 18, 18, String.valueOf(i + 1), () -> { data().pick = k; save(); rebuildWidgets(); }); addRenderableWidget(data().pick == i ? b.accent() : b); }
        addRenderableWidget(new Ui.Button(px + 142, y, 66, 18, steps ? "Gestalten" : "Anleitung", () -> { steps = !steps; off = 0; rebuildWidgets(); }).accent()); if (!steps) { addRenderableWidget(new Ui.Button(px + 212, y, 62, 18, "Rückgängig", () -> { var l = cur().layers; if (!l.isEmpty()) l.remove(l.size() - 1); save(); })); addRenderableWidget(new Ui.Button(px + 278, y, 36, 18, "Leer", () -> { cur().layers.clear(); save(); }).danger()); } addRenderableWidget(new Ui.Button(px + pw - 76, y, 64, 18, "Fertig", this::onClose));
    }
    private int gx() { return px + 160; } private int gy() { return py + 74; } private int cols() { return (pw - 178) / CW; } private int rows() { return Math.max(1, (ph - 104) / CH); }
    private int at(double x, double y) { int c = (int) Math.floor((x - gx()) / CW), r = (int) Math.floor((y - gy()) / CH); int i = (r + row) * cols() + c; return c >= 0 && c < cols() && r >= 0 && r < rows() && i < all.size() ? i : -1; }
    private int swatch(double x, double y) { int c = (int) Math.floor((x - gx()) / 27), r = (int) Math.floor((y - py - 42) / 14); return c >= 0 && c < 8 && r >= 0 && r < 2 ? r * 8 + c : -1; }
    /** null, wenn es geklappt hat. */
    String add(int i) { if (cur().layers.size() >= MAX) return "Mehr als 6 Muster gehen am Webstuhl nicht."; Layer l = new Layer(); l.id = all.get(i).getRegisteredName(); l.color = color; cur().layers.add(l); save(); return null; } private String info = "";
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { if (!steps && !all.isEmpty()) { int s = swatch(e.x(), e.y()); if (s >= 0) { if (e.button() == 1) { cur().base = s; save(); } else color = s; info = ""; return true; } int i = at(e.x(), e.y()); if (i >= 0) { String x = add(i); info = x == null ? "" : x; return true; } } return super.mouseClicked(e, d); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { if (steps) off = Math.max(0, off - (float) v * 20); else row = Mth.clamp(row - (int) Math.signum(v), 0, Math.max(0, (all.size() + cols() - 1) / cols() - rows())); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); if (all.isEmpty()) { g.drawCenteredString(font, "Geht nur, wenn du in einer Welt bist.", px + pw / 2, py + 120, Draw.MUTED); return; } Banner b = cur(); int bw = Math.min(104, (ph - 72) / 2), x0 = px + 24, y0 = py + 34; Draw.round(g, px + 12, py + 28, bw + 24, bw * 2 + 10, 0x40000000); g.submitBannerPatternRenderState(flag, DyeColor.byId(b.base), layers(b.layers, b.layers.size()), x0, y0, x0 + bw, y0 + bw * 2);
        if (steps) { guide(g, b); return; } g.drawString(font, info.isEmpty() ? "Linksklick: Musterfarbe   Rechtsklick: Banner" : info, gx(), py + 30, info.isEmpty() ? Draw.MUTED : 0xFFFF8A8A, false);
        for (int i = 0; i < 16; i++) { int x = gx() + i % 8 * 27, y = py + 42 + i / 8 * 14; if (i == color) Draw.round(g, x - 1, y - 1, 27, 14, 0xFFFFFFFF); Draw.round(g, x, y, 25, 12, 0xFF000000 | DyeColor.byId(i).getTextureDiffuseColor()); if (i == b.base) g.renderOutline(x + 8, y + 3, 9, 6, 0xFF101318); }
        int hot = at(mx, my); for (int r = 0; r < rows(); r++) for (int c = 0; c < cols(); c++) { int i = (r + row) * cols() + c; if (i >= all.size()) break; int x = gx() + c * CW, y = gy() + r * CH; Draw.round(g, x, y, CW - 1, CH - 1, i == hot ? Draw.alpha(Draw.ACCENT, .8f) : 0x28FFFFFF); var s = g.getSprite(Sheets.getBannerMaterial(all.get(i))); float u = s.getU0(), u1 = u + (s.getU1() - u) * 21 / 64, h = s.getV1() - s.getV0(), v = s.getV0() + h / 64, v1 = v + h * 40 / 64; g.fill(x + 2, y + 2, x + 12, y + 21, 0xFF4A5058); g.blit(s.atlasLocation(), x + 2, y + 2, x + 12, y + 21, u, u1, v, v1); if (item(all.get(i)) != null) g.fill(x + 10, y + 1, x + 13, y + 4, 0xFFFFD54F); }
        if (hot >= 0) { Item q = item(all.get(hot)); List<Component> l = new ArrayList<>(List.of(Component.literal(name(all.get(hot), color)))); if (q != null) l.add(Component.literal("Braucht eine Vorlage: " + source(q)).withColor(0xFFD54F)); g.setComponentTooltipForNextFrame(font, l, mx, my); }
    }
    /** Jede Zeile ein Schritt am Webstuhl. */
    record Step(ItemStack a, ItemStack b, String text, String more, int n) {}
    List<Step> guide() { Banner b = cur(); List<Step> l = new ArrayList<>(); l.add(new Step(new ItemStack(wool(b.base), 6), new ItemStack(Items.STICK), "6x " + nm(wool(b.base)) + " + 1 Stock", "An der Werkbank: 3x2 Wolle, Stock darunter", 0)); for (int i = 0; i < b.layers.size(); i++) { Layer y = b.layers.get(i); var h = find(y.id); if (h == null) continue; Item q = item(h); l.add(new Step(new ItemStack(dye(y.color)), q == null ? ItemStack.EMPTY : new ItemStack(q), name(h, y.color), "Webstuhl: " + nm(dye(y.color)) + (q == null ? "" : " + Vorlage (" + source(q) + ")"), i + 1)); } return l; }
    private void guide(GuiGraphics g, Banner b) { int x = px + 160, w = pw - 172, top = py + 28, h = ph - 58; var l = guide(); off = Math.min(off, Math.max(0, l.size() * 40 - h)); g.enableScissor(x, top, x + w, top + h); for (int i = 0; i < l.size(); i++) { Step s = l.get(i); int y = top + i * 40 - Math.round(off); Draw.round(g, x, y, w, 37, 0x20FFFFFF); g.submitBannerPatternRenderState(flag, DyeColor.byId(b.base), layers(b.layers, s.n), x + 4, y + 3, x + 19, y + 33); g.renderItem(s.a, x + 24, y + 2); g.renderItemDecorations(font, s.a, x + 24, y + 2); if (!s.b.isEmpty()) g.renderItem(s.b, x + 24, y + 19); g.drawString(font, font.plainSubstrByWidth(i + 1 + ". " + s.text, w - 50), x + 46, y + 4, Draw.TEXT, false); int k = 0; for (var z : font.split(Component.literal(s.more), w - 50)) if (k++ < 2) g.drawString(font, z, x + 46, y + 5 + k * 10, Draw.MUTED, false); } g.disableScissor(); }
}
