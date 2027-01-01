package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
/** Bild und Notiz für einen Home-Knopf. */
class HomeScreen extends Panel {
    static final Item[] ICONS = {Items.RED_BED, Items.CHEST, Items.ENDER_CHEST, Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.WHEAT, Items.SUGAR_CANE, Items.SPAWNER, Items.SHULKER_BOX, Items.TNT, Items.OBSIDIAN, Items.BEACON, Items.SKELETON_SKULL, Items.HOPPER, Items.OAK_SAPLING, Items.COW_SPAWN_EGG, Items.NETHERRACK, Items.END_STONE, Items.COMPASS};
    final Smp smp; final String home; String text; Item icon;
    HomeScreen(Screen p, Smp s, String home) { super(p, "Home „" + home + "“", 260, 172); smp = s; this.home = home; var n = s.knobs().notes.get(home); text = n == null ? "" : n.text; icon = icon(n); }
    static Item icon(Smp.Note n) { if (n == null || n.icon == null) return ICONS[0]; Identifier i = Identifier.tryParse(n.icon); Item x = i == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(i); return x == Items.AIR ? ICONS[0] : x; }
    @Override protected void init() {
        place(); EditBox b = new EditBox(font, px + 12, py + 42, pw - 24, 18, Component.literal("Notiz")); b.setMaxLength(60); b.setValue(text); b.setHint(Component.literal("z. B. Farm, hier liegen Totems").withColor(0x6B7280)); b.setResponder(s -> text = s); addRenderableWidget(b); setInitialFocus(b);
        addRenderableWidget(new Ui.Button(px + 12, py + ph - 28, 74, 18, "Speichern", this::store).accent()); addRenderableWidget(new Ui.Button(px + 93, py + ph - 28, 74, 18, "Löschen", () -> { smp.knobs().homes.remove(home); smp.knobs().notes.remove(home); Config.save(); onClose(); }).danger()); addRenderableWidget(new Ui.Button(px + 174, py + ph - 28, 74, 18, "Zurück", this::onClose));
    }
    void store() { Smp.Note n = new Smp.Note(); n.text = FriendEvent.text(text, 60); n.icon = BuiltInRegistries.ITEM.getKey(icon).toString(); smp.knobs().notes.put(home, n); Config.save(); onClose(); }
    private int at(double x, double y) { for (int i = 0; i < ICONS.length; i++) { int a = px + 13 + i % 12 * 19, b = py + 82 + i / 12 * 20; if (x >= a && x < a + 18 && y >= b && y < b + 18) return i; } return -1; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int i = at(e.x(), e.y()); if (i >= 0 && e.button() == 0) { icon = ICONS[i]; return true; } return super.mouseClicked(e, d); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); g.drawString(font, "Notiz", px + 12, py + 30, 0xFFC5CBD3, false); g.drawString(font, "Bild", px + 12, py + 69, 0xFFC5CBD3, false); int h = at(mx, my);
        for (int i = 0; i < ICONS.length; i++) { int a = px + 13 + i % 12 * 19, b = py + 82 + i / 12 * 20; if (ICONS[i] == icon) Draw.grad(g, a, b, 18, 18, Draw.ACCENT, Draw.ACCENT2); else Draw.round(g, a, b, 18, 18, i == h ? 0x50FFFFFF : 0x20FFFFFF); g.renderItem(MenuScreen.stack(ICONS[i]), a + 1, b + 1); }
    }
}
