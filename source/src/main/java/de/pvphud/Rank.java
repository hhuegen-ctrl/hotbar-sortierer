package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.*;
/** Rang von Bronze bis Netherite. Rechnet nur mit dem Duell-Tagebuch und der besten Combo. */
class Rank extends Panel {
    enum R { BRONZE("Bronze", 0, 0xCD7F4E, Items.COPPER_INGOT), SILBER("Silber", 100, 0xD7DEE6, Items.IRON_INGOT), GOLD("Gold", 250, 0xFFD54F, Items.GOLD_INGOT), SMARAGD("Smaragd", 500, 0x4CE07A, Items.EMERALD), DIAMANT("Diamant", 900, 0x5FE6E0, Items.DIAMOND), NETHERITE("Netherite", 1500, 0xB79BB5, Items.NETHERITE_INGOT); final String title; final int from, color; final Item icon; R(String t, int f, int c, Item i) { title = t; from = f; color = c; icon = i; } }
    static int points() { var t = Duels.total(); return Math.max(0, t.win() * 25 - t.loss() * 10) + Math.min(200, Config.get().comboBest * 5); }
    static R of(int p) { R r = R.BRONZE; for (R x : R.values()) if (p >= x.from) r = x; return r; } static R now() { return of(points()); }
    /** Meldet einen Aufstieg. */
    static void check() { int n = now().ordinal(), o = Config.get().rank; if (n == o) return; Config.get().rank = n; Config.save(); if (n > o) { R r = now(); Alerts.show("Neuer Rang: " + r.title + "!", r.color, 4000); Alerts.sound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, .8f, 1); } }
    Rank(Screen p) { super(p, "Dein Rang", 300, 236); }
    @Override protected void init() { ph = Math.min(236, height - 4); place(); addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Zurück", this::onClose).accent()); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); int p = points(); R r = now(); R[] all = R.values(); g.pose().pushMatrix(); g.pose().translate(px + 16, py + 30); g.pose().scale(2, 2); g.renderItem(MenuScreen.stack(r.icon), 0, 0); g.pose().popMatrix(); g.pose().pushMatrix(); g.pose().translate(px + 56, py + 32); g.pose().scale(1.5f, 1.5f); g.drawString(font, r.title, 0, 0, 0xFF000000 | r.color, true); g.pose().popMatrix(); R n = r.ordinal() + 1 < all.length ? all[r.ordinal() + 1] : null;
        g.drawString(font, n == null ? p + " Punkte. Höher geht es nicht!" : p + " Punkte, noch " + (n.from - p) + " bis " + n.title, px + 56, py + 50, 0xFFC5CBD3, false); int w = pw - 24; Draw.round(g, px + 12, py + 68, w, 8, 0xFF2A303A); float f = n == null ? 1 : (p - r.from) / (float) (n.from - r.from); if (f > .03f) Draw.grad(g, px + 12, py + 68, Math.round(w * f), 8, 0xFF000000 | r.color, n == null ? 0xFF000000 | r.color : 0xFF000000 | n.color);
        for (int i = 0; i < all.length; i++) { int y = py + 84 + i * 18; boolean got = p >= all[i].from; if (all[i] == r) Draw.grad(g, px + 12, y, w, 16, Draw.alpha(Draw.ACCENT, .35f), Draw.alpha(Draw.ACCENT2, .1f)); g.renderItem(MenuScreen.stack(all[i].icon), px + 15, y); g.drawString(font, all[i].title, px + 36, y + 4, got ? 0xFF000000 | all[i].color : 0xFF6B7280, false); String s = "ab " + all[i].from; g.drawString(font, s, px + pw - 18 - font.width(s), y + 4, got ? Draw.TEXT : 0xFF6B7280, false); }
        if (ph > 220) g.drawCenteredString(font, "Sieg +25, Niederlage -10, beste Combo x5", px + pw / 2, py + 196, Draw.MUTED);
    }
}
