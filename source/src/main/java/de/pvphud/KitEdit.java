package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import java.util.*;
/** Kit bauen wie im Kreativmenü: links Reiter mit allen Items, rechts das Inventar, darunter Schalter für Verzauberungen. */
class KitEdit extends Panel {
    private record Tab(String name, ItemStack icon, List<ItemStack> items) {} private static int tab;
    /** Was gerade rechts zu sehen ist: das Kit, die Ender-Truhe oder ein Shulker. */
    ItemStack[] slots; private final ItemStack[] main, ender; static final int ENDER = 99; int box = -1; private final Kits.Kit kit; ItemStack held = ItemStack.EMPTY; int sel = -1; private final List<Tab> tabs = new ArrayList<>(); List<ItemStack> shown = List.of(); private String query = ""; private int row, erow; List<Holder<Enchantment>> ench = List.of(); private EditBox find;
    KitEdit(Screen p, int i) {
        super(p, "Kit " + (i + 1) + " bauen", 420, 272); var mc = net.minecraft.client.Minecraft.getInstance(); kit = Loadout.own().get(i); var r = mc.level.registryAccess(); main = slots = Loadout.load(kit, r); ender = Loadout.ender(kit, r); CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(), false, r); tabs.add(new Tab("PvP, schon verzaubert", new ItemStack(Items.NETHERITE_SWORD), Loadout.palette(r)));
        List<CreativeModeTab> l = new ArrayList<>(CreativeModeTabs.tabs()); l.sort(Comparator.comparingInt(t -> { int k = List.of(Items.NETHERITE_SWORD, Items.GOLDEN_APPLE, Items.DIAMOND_PICKAXE).indexOf(t.getIconItem().getItem()); return k < 0 ? 9 : k; })); for (var t : l) if (t.getType() == CreativeModeTab.Type.CATEGORY && !t.getIconItem().is(Items.CREEPER_SPAWN_EGG) && !t.getDisplayItems().isEmpty()) tabs.add(new Tab(t.getDisplayName().getString(), t.getIconItem(), List.copyOf(t.getDisplayItems()))); tabs.add(new Tab("Alles durchsuchen", new ItemStack(Items.COMPASS), List.copyOf(CreativeModeTabs.searchTab().getDisplayItems()))); tab = Mth.clamp(tab, 0, tabs.size() - 1);
    }
    private int gx() { return px + 12; } private int gy() { return py + 72; } private int rows() { return Math.max(1, (ph - 100) / 20); } private int ix() { return px + 226; } private int iy() { return py + 48; } private int ey() { return iy() + 120; } private int erows() { return Math.max(1, (py + ph - 28 - ey()) / 15); }
    private void filter() { String q = query.strip().toLowerCase(Locale.ROOT); var t = tabs.get(q.isEmpty() ? tab : tabs.size() - 1); shown = q.isEmpty() ? t.items : t.items.stream().filter(s -> s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)).toList(); row = Mth.clamp(row, 0, maxRow()); } private int maxRow() { return Math.max(0, (shown.size() + 9) / 10 - rows()); }
    void open(int t) { tab = Mth.clamp(t, 0, tabs.size() - 1); query = ""; row = 0; if (find != null) find.setValue(""); filter(); } int tabs() { return tabs.size(); } void search(String s) { query = s; row = 0; filter(); }
    @Override protected void init() {
        pw = Math.min(420, width - 4); ph = Math.min(272, height - 4); place(); find = new EditBox(font, px + 12, py + 51, 200, 16, Component.literal("Suchen")); find.setMaxLength(30); find.setValue(query); find.setHint(Component.literal("Item suchen …").withColor(0x6B7280)); find.setResponder(this::search); addRenderableWidget(find); EditBox b = new EditBox(font, px + 226, py + 29, 180, 15, Component.literal("Name")); b.setMaxLength(14); b.setValue(kit.name); b.setResponder(s -> kit.name = FriendEvent.text(s, 14)); addRenderableWidget(b);
        addRenderableWidget(new Ui.Button(px + 12, py + ph - 23, 86, 18, "Alles leeren", () -> minecraft.setScreen(new SureScreen(this, "Kit leeren?", "Ja, leeren", () -> { Arrays.fill(slots, ItemStack.EMPTY); select(-1); }, "Alle Sachen aus diesem Kit verschwinden."))).danger()); addRenderableWidget(new Ui.Button(px + pw - 102, py + ph - 23, 90, 18, "Speichern", this::onClose).accent()); addRenderableWidget(new Ui.Button(px + 106, py + ph - 23, 130, 18, box >= 200 ? "Zurück zur Ender-Truhe" : box >= 0 ? "Zurück zum Kit" : "Ender-Truhe füllen", () -> look(box >= 200 ? ENDER : box >= 0 ? -1 : ENDER))); fill = new Ui.Button(ix(), ey(), 180, 18, "Shulker füllen", () -> look(box == ENDER ? 200 + sel : sel)); addRenderableWidget(fill); filter(); select(sel);
    }
    /** Speichert immer beim Schließen. */
    @Override public void removed() { if (minecraft.level != null) { flush(); Loadout.put(kit, main, ender, minecraft.level.registryAccess()); if (kit.name.isBlank()) kit.name = "Kit " + (Loadout.own().indexOf(kit) + 1); Loadout.save(); } super.removed(); }

    /** Shulker-Inhalt ins Item zurücklegen. */
    private void flush() { if (box >= 200) ender[box - 200] = Loadout.close(ender[box - 200], slots); else if (box >= 0 && box != ENDER) main[box] = Loadout.close(main[box], slots); } private ItemStack shell() { return box >= 200 ? ender[box - 200] : main[box]; }
    /** ENDER öffnet die Ender-Truhe, 0 bis 40 den Shulker in diesem Fach, -1 zurück zum Kit. */
    void look(int i) { flush(); held = ItemStack.EMPTY; int old = box; box = i; slots = i < 0 ? main : i == ENDER ? ender : Loadout.open(i >= 200 ? ender[i - 200] : main[i]); sel = i < 0 && old >= 0 && old < ENDER ? old : i == ENDER && old >= 200 ? old - 200 : -1; rebuildWidgets(); }
    private boolean can(int i, ItemStack s) { return box < 0 ? fits(i, s) : i >= 9 && i < 36 && (box == ENDER || s.isEmpty() || s.getItem().canFitInsideContainerItems()); }
    private Ui.Button fill;

    // ---- Verzauberungen ----
    void select(int i) { sel = i >= 0 && !slots[i].isEmpty() ? i : -1; erow = 0; if (fill != null) fill.visible = (box < 0 || box == ENDER) && sel >= 0 && Loadout.box(slots[sel]); if (sel < 0) { ench = List.of(); return; } List<Holder<Enchantment>> l = new ArrayList<>(); for (var h : minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().toList()) if (h.value().canEnchant(slots[sel])) l.add(h); l.sort(Comparator.comparing((Holder<Enchantment> h) -> h.is(net.minecraft.tags.EnchantmentTags.CURSE)).thenComparing(h -> h.value().definition().supportedItems().size()).thenComparing(h -> h.value().description().getString())); ench = l; }
    int level(Holder<Enchantment> h) { return slots[sel].getEnchantments().getLevel(h); }
    /** Schaltet auf die höchste Stufe oder aus; was sich nicht verträgt, geht dabei aus. */
    void toggle(Holder<Enchantment> h) { set(h, level(h) > 0 ? 0 : h.value().getMaxLevel()); } void set(Holder<Enchantment> h, int l) { ItemStack s = slots[sel].copy(); EnchantmentHelper.updateEnchantments(s, m -> { if (l > 0) for (var o : Set.copyOf(m.keySet())) if (!o.equals(h) && !Enchantment.areCompatible(o, h)) m.set(o, 0); m.set(h, l); }); slots[sel] = s; }

    // ---- Maus und Tasten wie im Kreativmenü ----
    private int tabAt(double x, double y) { int i = (int) Math.floor((x - gx()) / 18.4); return y >= py + 28 && y < py + 48 && i >= 0 && i < tabs.size() ? i : -1; } private int item(double x, double y) { int c = (int) Math.floor((x - gx()) / 20), r = (int) Math.floor((y - gy()) / 20), i = (r + row) * 10 + c; return c >= 0 && c < 10 && r >= 0 && r < rows() && i < shown.size() ? i : -1; }
    private int slot(double x, double y) { for (int i = box < 0 ? 0 : 9; i < (box < 0 ? 41 : 36); i++) { int[] p = KitPick.pos(i, ix(), iy()); if (x >= p[0] && y >= p[1] && x < p[0] + 20 && y < p[1] + 20) return i; } return -1; } private int en(double x, double y) { int r = (int) Math.floor((y - ey()) / 15), i = (r + erow); return x >= ix() && x < ix() + 180 && r >= 0 && r < erows() && i < ench.size() ? i : -1; }
    private static boolean fits(int i, ItemStack s) { return i < 36 || i == 40 || s.isEmpty() || Loadout.armorSlot(s) == i; } private static ItemStack full(ItemStack s) { ItemStack r = s.copy(); r.setCount(r.getMaxStackSize()); return r; }
    /** Umschalt-Klick: Rüstung wird gleich angezogen, alles andere kommt ins nächste freie Fach. */
    void add(ItemStack s) { int a = Loadout.armorSlot(s), k = -1; if (box < 0 && a >= 0 && slots[a].isEmpty()) k = a; for (int i = box < 0 ? 0 : 9; i < 36 && k < 0; i++) if (slots[i].isEmpty() && can(i, s)) k = i; if (k >= 0) { slots[k] = full(s); select(k); } }
    void click(int i, int button, boolean shift) {
        if (shift && held.isEmpty()) { slots[i] = ItemStack.EMPTY; select(-1); return; } if (button == 1 && held.isEmpty()) { slots[i] = ItemStack.EMPTY; select(-1); return; }
        if (held.isEmpty()) { if (sel == i || slots[i].isEmpty()) { held = slots[i]; slots[i] = ItemStack.EMPTY; select(-1); } else select(i); return; } if (!can(i, held)) return; ItemStack o = slots[i]; slots[i] = held; held = o; select(i);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) {
        double x = e.x(), y = e.y(); int t = tabAt(x, y), k = item(x, y), s = slot(x, y), q = en(x, y); if (t >= 0) { open(t); return true; } if (k >= 0) { if (!held.isEmpty()) held = ItemStack.EMPTY; else if (e.hasShiftDown()) add(shown.get(k)); else { held = full(shown.get(k)); if (e.button() == 1) held.setCount(1); } return true; }
        if (s >= 0) { click(s, e.button(), e.hasShiftDown()); return true; } if (q >= 0) { var h = ench.get(q); if (e.button() == 1) set(h, level(h) <= 0 ? h.value().getMaxLevel() : level(h) - 1); else toggle(h); return true; } if (x < px || x > px + pw || y < py || y > py + ph) { held = ItemStack.EMPTY; return true; } return super.mouseClicked(e, d);
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { int n = (int) Math.signum(v), i = slot(x, y); if (i >= 0) { if (!slots[i].isEmpty()) slots[i].setCount(Mth.clamp(slots[i].getCount() + n, 1, slots[i].getMaxStackSize())); } else if (x >= ix() && y >= ey()) erow = Mth.clamp(erow - n, 0, Math.max(0, ench.size() - erows())); else row = Mth.clamp(row - n, 0, maxRow()); return true; }
    /** 1 bis 9 legt das Item unter der Maus in die Hotbar, wie im Kreativmenü. */
    @Override public boolean keyPressed(KeyEvent e) { if (box < 0 && !(getFocused() instanceof EditBox) && e.key() >= 49 && e.key() <= 57) { double x = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()), y = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()); int k = item(x, y), s = slot(x, y), n = e.key() - 49; if (k >= 0) { slots[n] = full(shown.get(k)); select(n); return true; } if (s >= 0 && fits(s, slots[n])) { ItemStack o = slots[n]; slots[n] = slots[s]; slots[s] = o; select(n); return true; } } return super.keyPressed(e); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); String name = query.isBlank() ? tabs.get(tab).name : "Suche"; g.drawString(font, name, px + 212 - font.width(name), py + 10, 0xFFC5CBD3, false); int ht = tabAt(mx, my); for (int i = 0; i < tabs.size(); i++) { int x = gx() + (int) (i * 18.4); if (i == tab && query.isBlank()) Draw.grad(g, x, py + 28, 18, 20, Draw.dark(), Draw.dark2()); else Draw.round(g, x, py + 28, 18, 20, i == ht ? 0x50FFFFFF : 0x20FFFFFF); g.renderItem(tabs.get(i).icon, x + 1, py + 30); } if (ht >= 0) g.setTooltipForNextFrame(font, Component.literal(tabs.get(ht).name), mx, my);
        int hot = item(mx, my); for (int i = 0; i < rows() * 10; i++) { int k = row * 10 + i; if (k >= shown.size()) break; int x = gx() + i % 10 * 20, y = gy() + i / 10 * 20; Draw.round(g, x, y, 18, 18, k == hot ? Draw.alpha(Draw.ACCENT, .5f) : 0x1CFFFFFF); g.renderItem(shown.get(k), x + 1, y + 1); g.renderItemDecorations(font, shown.get(k), x + 1, y + 1); } if (shown.isEmpty()) g.drawCenteredString(font, "Nichts gefunden", gx() + 100, gy() + 30, Draw.MUTED); if (hot >= 0 && held.isEmpty()) g.setTooltipForNextFrame(font, shown.get(hot), mx, my);
        if (maxRow() > 0) { int h = rows() * 20 - 2, n = Math.max(14, h * rows() / (rows() + maxRow())), y = gy() + (h - n) * row / maxRow(); g.fill(gx() + 201, gy(), gx() + 203, gy() + h, 0x22FFFFFF); g.fillGradient(gx() + 201, y, gx() + 203, y + n, Draw.ACCENT, Draw.ACCENT2); }
        KitPick.draw(g, font, slots, ix(), iy(), mx, my, sel, box < 0 ? 0 : 9, box < 0 ? 41 : 36); if (box >= 0) { g.renderItem(box == ENDER ? MenuScreen.stack(Items.ENDER_CHEST) : shell(), ix(), iy()); g.drawString(font, box == ENDER ? "In deiner Ender-Truhe:" : "In diesem Shulker:", ix() + 22, iy() + 4, Draw.ACCENT, false); } int y0 = ey(); g.drawString(font, sel < 0 ? "Klick ein Item an, um es zu verzaubern." : Loadout.box(slots[sel]) ? box < 0 || box == ENDER ? "Was soll hinein?" : "" : ench.isEmpty() ? "Das kann man nicht verzaubern." : "Verzaubern:", ix(), y0 - 11, Draw.MUTED, false); int he = en(mx, my);
        if (sel < 0) { String[] h = {"Links: nehmen und hinlegen", "Umschalt + Klick: sofort ins Kit", "Rechts: wegnehmen", "Mausrad: Anzahl"}; for (int i = 0; i < 4 && i < erows(); i++) g.drawString(font, h[i], ix(), y0 + 3 + i * 12, 0xFF6B7280, false); }
        for (int i = 0; i < erows() && i + erow < ench.size(); i++) { var h = ench.get(i + erow); int l = level(h), y = y0 + i * 15, sx = ix() + 154; Draw.round(g, ix(), y, 180, 14, i + erow == he ? 0x38FFFFFF : 0x18FFFFFF); g.drawString(font, (l > 0 ? Enchantment.getFullname(h, l) : h.value().description()).getString(), ix() + 5, y + 3, l > 0 ? Draw.TEXT : 0xFF9AA3AF, false); if (l > 0) Draw.grad(g, sx, y + 2, 22, 10, Draw.hover2(), Draw.hover()); else Draw.round(g, sx, y + 2, 22, 10, 0xFF4B5563); Draw.round(g, sx + (l > 0 ? 13 : 1), y + 3, 8, 8, 0xFFFFFFFF); }
        if (ench.size() > erows()) { int h = erows() * 15 - 1, n = Math.max(10, h * erows() / ench.size()), y = y0 + (h - n) * erow / (ench.size() - erows()); g.fill(ix() + 182, y0, ix() + 184, y0 + h, 0x22FFFFFF); g.fillGradient(ix() + 182, y, ix() + 184, y + n, Draw.ACCENT, Draw.ACCENT2); }
    }
    /** Das gehaltene Item liegt über allem. */
    @Override public void render(GuiGraphics g, int mx, int my, float t) { super.render(g, mx, my, t); if (!held.isEmpty()) { g.nextStratum(); g.renderItem(held, mx - 8, my - 8); g.renderItemDecorations(font, held, mx - 8, my - 8); } }
}
