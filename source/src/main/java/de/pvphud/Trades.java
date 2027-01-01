package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import java.util.*;
/** Merkt sich, was Dorfbewohner verkaufen, sobald man mit ihnen handelt. */
class Trades extends Panel {
    static class Deal { String a, b, r, text = ""; int an, bn, rn; } static class Seller { String id, job = "", dim = ""; int x, y, z; List<Deal> deals = new ArrayList<>(); } static class Data { List<Seller> list = new ArrayList<>(); }
    private static Data data = new Data(); private static String world; private static Entity last; private static Object seen;
    private static java.nio.file.Path file() { return Config.DIR.resolve("dorf").resolve(world + ".json"); }
    static List<Seller> list() { String k = Waypoints.worldKey(); if (!Objects.equals(k, world)) { world = k; data = k == null ? new Data() : Config.read(file(), Data.class); if (data == null || data.list == null) data = new Data(); data.list.removeIf(s -> s == null || s.id == null || s.deals == null || s.dim == null); for (Seller s : data.list) s.deals.removeIf(d -> d == null || d.a == null || d.r == null); } return data.list; }
    static void use(Entity e) { if (e instanceof AbstractVillager) last = e; }
    static void tick(Minecraft mc) {
        if (!(mc.screen instanceof MerchantScreen s)) { seen = null; return; } var of = s.getMenu().getOffers(); if (!Config.get().trades || last == null || of.isEmpty() || seen == of) return; seen = of; Seller v = new Seller(); v.id = last.getUUID().toString(); v.job = last.getDisplayName().getString(); v.dim = Waypoints.dim(); v.x = last.getBlockX(); v.y = last.getBlockY(); v.z = last.getBlockZ();
        for (var o : of) { Deal d = new Deal(); d.a = Shop.key(o.getCostA().getItem()); d.an = o.getCostA().getCount(); if (!o.getCostB().isEmpty()) { d.b = Shop.key(o.getCostB().getItem()); d.bn = o.getCostB().getCount(); } var r = o.getResult(); d.r = Shop.key(r.getItem()); d.rn = r.getCount(); d.text = text(r); v.deals.add(d); } list().removeIf(x -> x.id.equals(v.id)); data.list.add(v); while (data.list.size() > 500) data.list.remove(0); Config.write(file(), data);
    }
    private static String text(ItemStack s) { List<String> l = new ArrayList<>(); for (var c : List.of(DataComponents.STORED_ENCHANTMENTS, DataComponents.ENCHANTMENTS)) { ItemEnchantments e = s.get(c); if (e != null) for (var x : e.entrySet()) l.add(Enchantment.getFullname(x.getKey(), x.getIntValue()).getString()); } return l.isEmpty() ? s.getHoverName().getString() : s.is(Items.ENCHANTED_BOOK) ? "Buch: " + String.join(", ", l) : s.getHoverName().getString() + " (" + String.join(", ", l) + ")"; }
    static void forget() { list().clear(); Config.write(file(), data); }
    private record Row(Seller s, Deal d) {} private String query = ""; private int off, n;
    Trades(Screen p) { super(p, "Dorfbewohner", 360, 250); }
    List<Row> rows() { String q = query.strip().toLowerCase(Locale.ROOT); List<Row> l = new ArrayList<>(); for (Seller s : list()) for (Deal d : s.deals) if (q.isEmpty() || d.text.toLowerCase(Locale.ROOT).contains(q) || s.job.toLowerCase(Locale.ROOT).contains(q)) l.add(new Row(s, d)); var p = net.minecraft.client.Minecraft.getInstance().player; if (p != null) l.sort(Comparator.comparingDouble(r -> r.s.dim.equals(Waypoints.dim()) ? p.distanceToSqr(r.s.x, r.s.y, r.s.z) : 1e12)); return l; }
    @Override protected void init() { ph = Math.min(250, height - 4); place(); n = Math.max(1, (ph - 82) / 20); EditBox b = new EditBox(font, px + 12, py + 28, pw - 24, 18, Component.literal("Suchen")); b.setMaxLength(40); b.setValue(query); b.setHint(Component.literal("z. B. Reparatur oder Bibliothekar").withColor(0x6B7280)); b.setResponder(s -> { query = s; off = 0; }); addRenderableWidget(b); setInitialFocus(b); addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 100, 18, "Alle vergessen", () -> minecraft.setScreen(new SureScreen(this, "Alle vergessen?", "Ja, vergessen", Trades::forget, "Die gemerkten Angebote von diesem Ort", "werden gelöscht."))).danger()); addRenderableWidget(new Ui.Button(px + pw - 102, py + ph - 24, 90, 18, "Zurück", this::onClose).accent()); }
    private int at(double x, double y) { int i = (int) Math.floor((y - py - 52) / 20); return x >= px + 12 && x < px + pw - 12 && i >= 0 && i < n && i + off < rows().size() ? i + off : -1; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int i = at(e.x(), e.y()); if (i >= 0) { Seller s = rows().get(i).s; if (!s.dim.equals(Waypoints.dim())) { PvpMod.msg("Der ist in einer anderen Welt"); return true; } FriendEvent p = new FriendEvent(); p.dim = s.dim; p.x = s.x; p.y = s.y; p.z = s.z; Share.show(s.job, p); minecraft.setScreen(null); PvpMod.msg("Da ist er! Die Markierung bleibt eine Minute"); return true; } return super.mouseClicked(e, d); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off = Mth.clamp(off - (int) Math.signum(v) * 2, 0, Math.max(0, rows().size() - n)); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); var l = rows(); if (l.isEmpty()) { g.drawCenteredString(font, list().isEmpty() ? "Noch nichts gemerkt. Handle einmal" : "Nichts gefunden", px + pw / 2, py + 100, Draw.MUTED); if (list().isEmpty()) g.drawCenteredString(font, "mit einem Dorfbewohner.", px + pw / 2, py + 112, Draw.MUTED); return; } int h = at(mx, my); var p = minecraft.player;
        for (int i = 0; i < n && i + off < l.size(); i++) { Row r = l.get(i + off); int y = py + 52 + i * 20, x = px + 12; Draw.round(g, x, y, pw - 24, 18, 0x20FFFFFF); if (i + off == h) Draw.grad(g, x, y, pw - 24, 18, Draw.alpha(Draw.ACCENT, .4f), Draw.alpha(Draw.ACCENT2, .15f)); item(g, r.d.a, r.d.an, x + 3, y + 1); if (r.d.b != null) item(g, r.d.b, r.d.bn, x + 22, y + 1); g.drawString(font, "→", x + 42, y + 5, Draw.MUTED, false); item(g, r.d.r, r.d.rn, x + 54, y + 1); g.drawString(font, font.plainSubstrByWidth(r.d.text, 160), x + 75, y + 5, Draw.TEXT, false); String s = r.s.dim.equals(Waypoints.dim()) && p != null ? Math.round(Math.sqrt(p.distanceToSqr(r.s.x, r.s.y, r.s.z))) + " m" : "andere Welt"; g.drawString(font, s, px + pw - 18 - font.width(s), y + 5, 0xFFC5CBD3, false); }
    }
    private void item(GuiGraphics g, String id, int n, int x, int y) { var s = MenuScreen.stack(Chests.item(id)); g.renderItem(s, x, y); if (n > 1) g.renderItemDecorations(font, s, x, y, String.valueOf(n)); }
}
