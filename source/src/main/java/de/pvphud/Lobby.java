package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.*;
/** Menü der Trainingswelt: Kampf, Kit, Übungen oder verlassen. */
class Lobby extends Panel {
    enum Spot { KAMPF("Kampf starten", Items.NETHERITE_SWORD), KIT("Kit auswählen", Items.NETHERITE_CHESTPLATE), UEBEN("Übungen", Items.BOW), WEG("Welt verlassen", Items.RED_DYE); final String title; final Item icon; Spot(String t, Item i) { title = t; icon = i; } }
    private final boolean train; private static final Item[] IC = {Items.ARMOR_STAND, Items.ENDER_PEARL, Items.BOW, Items.SHIELD, Items.END_CRYSTAL, Items.BLAZE_POWDER};
    Lobby(Screen p, boolean train) { super(p, train ? "Übungen" : "Trainingswelt", 300, train ? 226 : 176); this.train = train; }
    static void open(Spot s) { var mc = Minecraft.getInstance(); mc.setScreen(switch (s) { case KAMPF -> new ArenaScreen(null); case KIT -> new KitPick(null); case UEBEN -> new Lobby(null, true); case WEG -> new SureScreen(null, "Welt verlassen?", "Ja, verlassen", Arena::leave, "Du kommst zum Startbildschirm."); }); }
    @Override protected void init() {
        ph = Math.min(ph, height - 4); place(); if (train) { for (int i = 0; i < 6; i++) { var m = Arena.Mode.values()[3 + i]; addRenderableWidget(new Ui.Button(px + 36, py + 30 + i * 28, 130, 20, m.title, () -> Arena.play(new Arena.Setup(m))).accent()); } } else for (Spot s : Spot.values()) { var b = new Ui.Button(px + 36, py + 30 + s.ordinal() * 28, pw - 48, 20, s == Spot.KIT ? "Kit: " + Loadout.name(Loadout.pick()) : s.title, () -> open(s)); addRenderableWidget(s == Spot.WEG ? b.danger() : b.accent()); } addRenderableWidget(new Ui.Button(px + pw - 92, py + ph - 24, 80, 18, train ? "Zurück" : "Schließen", this::onClose));
    }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); for (int i = 0; i < (train ? 6 : 4); i++) g.renderItem(MenuScreen.stack(train ? IC[i] : Spot.values()[i].icon), px + 14, py + 32 + i * 28); if (train) for (int i = 0; i < 6; i++) g.drawString(font, i == 5 ? "Drei am Stück" : "Bestwert: " + Training.best(Arena.Mode.values()[3 + i]), px + 174, py + 36 + i * 28, Draw.MUTED, false); }
}
