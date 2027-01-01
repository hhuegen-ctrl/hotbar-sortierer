package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
/** Kurze Einführung für alle, die die Mod zum ersten Mal haben. */
class Intro extends Panel {
    record Page(Item icon, String title, String text) {}
    static final Page[] PAGES = {new Page(Items.NETHERITE_SWORD, "Willkommen bei der PvP-Mod!", "Mit Taste J öffnest du das Menü. Links sind die Kategorien, rechts die Schalter. Unten links wechselst du das Design."), new Page(Items.GOLDEN_APPLE, "Alles im Blick", "Oben links siehst du Leben, Essen, Rüstung und FPS. Das große Herz zeigt, wie viel Leben du noch hast."), new Page(Items.NETHERITE_AXE, "Üben", "Unter „Kampf und Training“ gibt es eine eigene Welt mit Bots, Kits, Parkour und Minigolf. Dort kann nichts kaputt gehen."), new Page(Items.PLAYER_HEAD, "Freunde", "Unter „Freunde“ trägst du den Namen von deinem Freund ein. Er muss dich auch eintragen. Dann seht ihr eure Werte und könnt schreiben."), new Page(Items.COMPASS, "Orte merken", "Taste B startet die Drohne. Damit markierst du Orte, zum Beispiel deine Basis. Auf HugoSMP ist sie gesperrt."), new Page(Items.SHIELD, "Immer fair", "Die Mod schlägt nie von selbst zu. Achte auf die Regeln vom Server. Viel Spaß!")};
    private int i; Intro(Screen p) { super(p, "Einführung", 320, 190); }
    @Override protected void init() { place(); if (i > 0) addRenderableWidget(new Ui.Button(px + 12, py + ph - 28, 90, 18, "Zurück", () -> { i--; rebuildWidgets(); })); addRenderableWidget(new Ui.Button(px + pw - 112, py + ph - 28, 100, 18, i == PAGES.length - 1 ? "Los geht es!" : "Weiter", () -> { if (++i >= PAGES.length) { i = PAGES.length - 1; onClose(); } else rebuildWidgets(); }).accent()); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); Page p = PAGES[i]; g.pose().pushMatrix(); g.pose().translate(px + 16, py + 40); g.pose().scale(3, 3); g.renderItem(MenuScreen.stack(p.icon), 0, 0); g.pose().popMatrix(); g.drawString(font, p.title, px + 78, py + 38, Draw.ACCENT, false); int y = py + 54; for (var l : font.split(Component.literal(p.text), pw - 94)) { g.drawString(font, l, px + 78, y, Draw.TEXT, false); y += 12; } for (int k = 0; k < PAGES.length; k++) Draw.round(g, px + pw / 2 - PAGES.length * 5 + k * 10, py + ph - 21, 6, 6, k == i ? Draw.ACCENT : 0x50808080); }
}
