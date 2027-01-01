package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.*;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import java.util.List;
import java.util.function.Consumer;
/** Schnell-Rad: eine Taste, acht Knöpfe. Rechtsklick tauscht einen Knopf. */
class Wheel extends Panel {
    record Act(String name, Item icon, Consumer<Minecraft> run) {} private static void flip(String n, boolean b) { Config.save(); PvpMod.msg(n + ": " + (b ? "AN" : "AUS")); }
    static final List<Act> ACTS = List.of(new Act("Menü", Items.NETHERITE_SWORD, mc -> mc.setScreen(new MenuScreen())), new Act("Einkaufsliste", Items.GOLD_INGOT, mc -> mc.setScreen(new ShopScreen(null))), new Act("Kameras", Items.ENDER_EYE, Cams::open), new Act("Minimap", Items.FILLED_MAP, mc -> flip("Minimap", Config.get().map = !Config.get().map)), new Act("Waypoints", Items.COMPASS, mc -> flip("Waypoints", Config.get().waypoints = !Config.get().waypoints)), new Act("Kampf-Modus", Items.SHIELD, mc -> { Config c = Config.get(); c.focus = (c.focus + 1) % 3; Config.save(); PvpMod.msg("Kampf-Modus: " + Focus.NAMES[c.focus]); }), new Act("Stoppuhr", Items.CLOCK, mc -> { Fun.toggle(); PvpMod.msg(Fun.since > 0 ? "Stoppuhr läuft" : "Stoppuhr: " + Fun.clock(Fun.time())); }), new Act("Tanzen", Items.JUKEBOX, mc -> { if (Deco.dancing()) Deco.stop(); else Deco.start(Tools.RND.nextInt(5)); }),
        new Act("Notizen", Items.WRITABLE_BOOK, mc -> mc.setScreen(new Notes(null))), new Act("Lexikon", Items.KNOWLEDGE_BOOK, mc -> mc.setScreen(new Lexicon(null, false))), new Act("Aufgaben", Items.PAPER, mc -> mc.setScreen(new Tools(null, Tools.T.AUFGABEN))), new Act("Rechner", Items.COMPARATOR, mc -> mc.setScreen(new Tools(null, Tools.T.RECHNER))), new Act("Würfel", Items.QUARTZ_BLOCK, mc -> { var t = new Tools(null, Tools.T.ZUFALL); mc.setScreen(t); t.roll(0); }), new Act("Screenshots", Items.ITEM_FRAME, mc -> mc.setScreen(new ShotScreen(null))), new Act("Training", Items.DIAMOND_AXE, mc -> mc.setScreen(new ArenaScreen(null))), new Act("FPS-Boost", Items.FIREWORK_ROCKET, mc -> { Boost.set((Boost.level() + 1) % 4); PvpMod.msg("FPS-Boost: " + Boost.NAMES[Boost.level()]); }), new Act("Jubeln", Items.TOTEM_OF_UNDYING, mc -> Deco.start(5)), new Act("Hüte und Flügel", Items.ELYTRA, mc -> mc.setScreen(new DecoScreen(null))));
    Wheel() { super(null, "Schnell-Rad", 240, 240); } @Override protected void init() { place(); }
    static int[] slots() { Config c = Config.get(); if (c.wheel == null || c.wheel.length != 8) c.wheel = new int[]{0, 1, 2, 3, 4, 5, 6, 7}; for (int i = 0; i < 8; i++) c.wheel[i] = Math.floorMod(c.wheel[i], ACTS.size()); return c.wheel; }
    int at(double x, double y) { double dx = x - width / 2.0, dy = y - height / 2.0, d = Math.hypot(dx, dy); return d < 22 ? -1 : (int) Math.floorMod(Math.round((Math.atan2(dy, dx) + Math.PI / 2) / (Math.PI / 4)), 8L); }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int i = at(e.x(), e.y()); if (i < 0) { onClose(); return true; } if (e.button() == 1) { slots()[i] = (slots()[i] + 1) % ACTS.size(); Config.save(); return true; } go(i); return true; }
    void go(int i) { var mc = minecraft; mc.setScreen(null); ACTS.get(slots()[i]).run.accept(mc); }
    @Override public boolean keyPressed(KeyEvent e) { if (e.key() >= 49 && e.key() <= 56) { go(e.key() - 49); return true; } if (PvpMod.WHEEL.matches(e)) { onClose(); return true; } return super.keyPressed(e); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        int cx = width / 2, cy = height / 2, h = at(mx, my), r = 78; for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4 - Math.PI / 2; int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r), z = i == h ? 27 : 23; if (i == h) Draw.grad(g, x - z, y - z, 2 * z, 2 * z, Draw.hover(), Draw.hover2()); else Draw.round(g, x - z, y - z, 2 * z, 2 * z, 0xE0101318); Act q = ACTS.get(slots()[i]); g.pose().pushMatrix(); g.pose().translate(x, y - 5); float s = i == h ? 1.7f : 1.35f; g.pose().scale(s, s); g.renderItem(MenuScreen.stack(q.icon), -8, -8); g.pose().popMatrix(); float w = Math.min(1, (2 * z - 4f) / font.width(q.name)); g.pose().pushMatrix(); g.pose().translate(x, y + z - 7); g.pose().scale(w, w); Draw.center(g, font, q.name, 0, -4, 0xFFF2F4F7); g.pose().popMatrix(); g.drawString(font, "" + (i + 1), x - z + 3, y - z + 3, 0x90FFFFFF, false); }
        Draw.round(g, cx - 20, cy - 20, 40, 40, 0xE0101318); Draw.center(g, font, h < 0 ? "Zu" : ACTS.get(slots()[h]).name.split("[ -]")[0], cx, cy - 4, Draw.ACCENT); Draw.center(g, font, "Klick oder Taste 1 bis 8, Rechtsklick tauscht den Knopf", cx, Math.min(height - 12, cy + r + 34), 0xFFC5CBD3);
    }
}
