package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import java.util.*;
/** Checkliste vor dem Duell: prüft selbst, was man dabeihat; eigene Punkte hakt man von Hand ab. */
class Ready extends Panel {
    record Point(Item icon, String text, String info, boolean ok) {} private final Set<String> ticked = new HashSet<>(); private long at; private List<Point> auto = List.of();
    Ready(Screen p) { super(p, "Checkliste vor dem Duell", 340, 262); }
    static List<Point> points() {
        var p = Minecraft.getInstance().player; if (p == null) return List.of(); var inv = p.getInventory(); List<Point> l = new ArrayList<>(); int worn = 0, low = 100; for (EquipmentSlot s : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) { ItemStack i = p.getItemBySlot(s); if (i.isEmpty()) continue; worn++; if (i.isDamageableItem()) low = Math.min(low, 100 * (i.getMaxDamage() - i.getDamageValue()) / i.getMaxDamage()); }
        l.add(new Point(Items.NETHERITE_CHESTPLATE, "Ganze Rüstung an", worn == 4 ? "schwächstes Teil: " + low + " %" : worn + " von 4 Teilen", worn == 4 && low >= 30)); boolean off = p.getOffhandItem().is(Items.TOTEM_OF_UNDYING), sh = p.getOffhandItem().is(Items.SHIELD); l.add(new Point(Items.TOTEM_OF_UNDYING, "Totem oder Schild in der Nebenhand", off ? "Totem" : sh ? "Schild" : "nichts davon", off || sh)); int tot = inv.countItem(Items.TOTEM_OF_UNDYING); l.add(new Point(Items.TOTEM_OF_UNDYING, "Ersatz-Totems", tot + " dabei", tot >= 2));
        int ap = inv.countItem(Items.GOLDEN_APPLE) + inv.countItem(Items.ENCHANTED_GOLDEN_APPLE); l.add(new Point(Items.GOLDEN_APPLE, "Goldene Äpfel", ap + " dabei", ap >= 8)); int pe = inv.countItem(Items.ENDER_PEARL); l.add(new Point(Items.ENDER_PEARL, "Enderperlen", pe + " dabei", pe >= 4)); int cr = inv.countItem(Items.END_CRYSTAL), ob = inv.countItem(Items.OBSIDIAN); l.add(new Point(Items.END_CRYSTAL, "Crystals und Obsidian", cr + " und " + ob, cr >= 16 && ob >= 16));
        boolean w = false; for (int i = 0; i < 9; i++) { ItemStack s = inv.getItem(i); w |= s.is(net.minecraft.tags.ItemTags.SWORDS) || s.is(net.minecraft.tags.ItemTags.AXES) || s.is(Items.MACE); } l.add(new Point(Items.NETHERITE_SWORD, "Waffe in der Hotbar", w ? "ja" : "nein", w)); l.add(new Point(Items.COOKED_BEEF, "Voll Leben und satt", Math.round(p.getHealth() / 2 * 10) / 10f + " Herzen, Hunger " + p.getFoodData().getFoodLevel() / 2f, p.getHealth() >= p.getMaxHealth() - 1 && p.getFoodData().getFoodLevel() >= 18)); return l;
    }
    @Override protected void init() {
        ph = Math.min(262, height - 4); place(); var own = Config.get().checks; addRenderableWidget(new Ui.Button(px + 12, py + ph - 24, 130, 18, "Eigener Punkt", () -> minecraft.setScreen(new AskScreen(this, "Eigener Punkt", "Woran willst du denken?", "z. B. Tür zu, Musik aus", 40, List.of(), new AskScreen.Act("Speichern", t -> { String s = FriendEvent.text(t, 40); if (s.isBlank()) return "Schreib etwas hinein."; if (own.size() >= 6) return "Mehr als 6 eigene Punkte gehen nicht."; if (!own.contains(s)) own.add(s); Config.save(); return null; }))))); addRenderableWidget(new Ui.Button(px + pw - 112, py + ph - 24, 100, 18, "Fertig", this::onClose).accent());
    }
    private int rowH() { return Math.min(19, (ph - 62) / Math.max(1, 8 + Config.get().checks.size())); } private int at(double x, double y) { int i = (int) Math.floor((y - py - 32) / rowH()) - 8; return x > px + 12 && x < px + pw - 12 && i >= 0 && i < Config.get().checks.size() ? i : -1; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int i = at(e.x(), e.y()); if (i >= 0) { String s = Config.get().checks.get(i); if (e.button() == 1) { Config.get().checks.remove(i); Config.save(); } else if (!ticked.remove(s)) ticked.add(s); return true; } return super.mouseClicked(e, d); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); if (System.currentTimeMillis() - at > 300) { at = System.currentTimeMillis(); auto = points(); } if (auto.isEmpty()) { g.drawCenteredString(font, "Geht nur, wenn du in einer Welt bist.", px + pw / 2, py + 100, Draw.MUTED); return; } int h = rowH(), y = py + 32, ok = 0, all = auto.size() + Config.get().checks.size();
        for (Point p : auto) { row(g, y, h, MenuScreen.stack(p.icon), p.text, p.info, p.ok); if (p.ok) ok++; y += h; } for (String s : Config.get().checks) { boolean o = ticked.contains(s); row(g, y, h, MenuScreen.stack(Items.PAPER), s, o ? "erledigt" : "anklicken, Rechtsklick löscht", o); if (o) ok++; y += h; } String s = ok == all ? "Alles bereit!" : ok + " von " + all; g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, ok == all ? 0xFF7BE38B : 0xFFFFD54F, false);
    }
    private void row(GuiGraphics g, int y, int h, ItemStack i, String t, String n, boolean ok) { Draw.round(g, px + 12, y, pw - 24, h - 2, ok ? 0x227BE38B : 0x22FF6B6B); int m = y + (h - 2 - 8) / 2; g.pose().pushMatrix(); g.pose().translate(px + 16, m - 2); g.pose().scale(.75f, .75f); g.renderItem(i, 0, 0); g.pose().popMatrix(); g.drawString(font, t, px + 34, m, Draw.TEXT, false); g.drawString(font, n, px + pw - 32 - font.width(n), m, 0xFFC5CBD3, false); int x = px + pw - 26, c = ok ? 0xFF7BE38B : 0xFFFF6B6B; if (ok) for (int k = 0; k < 7; k++) { int a = k < 3 ? k : 4 - k; g.fill(x + k, m + 3 + a, x + k + 1, m + 5 + a, c); } else for (int k = 0; k < 7; k++) { g.fill(x + k, m + k, x + k + 1, m + k + 1, c); g.fill(x + 6 - k, m + k, x + 7 - k, m + k + 1, c); } }
}
