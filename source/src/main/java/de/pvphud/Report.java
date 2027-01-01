package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import java.util.*;
/** Kampf-Bericht: wie lange, wie viele Treffer, wie viele Äpfel. Zählt nur mit. */
class Report extends Panel {
    static class Fought { String who = ""; boolean win; long t; int sec, hits, taken, apples, totems, pearls; } static class Data { List<Fought> list = new ArrayList<>(); }
    private static final java.nio.file.Path FILE = Config.DIR.resolve("berichte.json"); private static Data data; private static Fought now; private static long start, seen; private static int hits0, hurt, eating, pearls = -1;
    static List<Fought> list() { if (data == null) { data = Config.read(FILE, Data.class); if (data == null || data.list == null) data = new Data(); data.list.removeIf(f -> f == null || f.who == null); } return data.list; }
    static void begin(String who) { long t = System.currentTimeMillis(); if (now == null || t - seen > 20_000) { now = new Fought(); start = t; hits0 = Tones.hits; Foes.remind(who); } seen = t; }
    static void totem() { if (now != null) now.totems++; }
    static void tick(Minecraft mc) {
        if (mc.player == null) { now = null; hurt = 0; return; } var p = mc.player; int h = p.hurtTime; if (now != null && h > hurt) now.taken++; hurt = h;
        boolean eat = p.isUsingItem() && (p.getUseItem().is(Items.GOLDEN_APPLE) || p.getUseItem().is(Items.ENCHANTED_GOLDEN_APPLE)); int left = eat ? p.getUseItemRemainingTicks() : 0; if (!eat && eating > 0 && eating <= 2 && now != null) now.apples++; eating = left;
        int n = p.getInventory().countItem(Items.ENDER_PEARL); if (now != null && pearls > n && p.getCooldowns().isOnCooldown(new ItemStack(Items.ENDER_PEARL))) now.pearls++; pearls = n; if (now != null && System.currentTimeMillis() - seen > 60_000) now = null;
    }
    static void end(String who, boolean win) {
        if (now == null) return; Fought f = now; now = null; f.who = who; f.win = win; f.t = System.currentTimeMillis(); f.sec = (int) ((f.t - start) / 1000); f.hits = Tones.hits - hits0; list().add(0, f); while (list().size() > 60) list().remove(60); Config.write(FILE, data);
        if (Config.get().fightReport) PvpMod.chat((win ? "Sieg" : "Niederlage") + " gegen " + who + ": " + text(f));
    }
    static String text(Fought f) { return time(f) + " Min, " + f.hits + " Treffer, " + f.taken + " eingesteckt, " + f.apples + (f.apples == 1 ? " Apfel" : " Äpfel") + (f.totems > 0 ? ", " + f.totems + (f.totems == 1 ? " Totem" : " Totems") : ""); }
    private static String time(Fought f) { return f.sec / 60 + ":" + String.format("%02d", f.sec % 60); }
    private int off; Report(Screen p) { super(p, "Kampf-Berichte", 372, 248); }
    @Override protected void init() { ph = Math.min(248, height - 4); place(); addRenderableWidget(new Ui.Button(px + pw - 112, py + ph - 24, 100, 18, "Zurück", this::onClose).accent()); addRenderableWidget(new Ui.Toggle(px + 8, py + ph - 23, 200, "Nach dem Kampf im Chat", 0, () -> Config.get().fightReport, v -> Config.get().fightReport = v)); }
    private int lines() { return Math.max(1, (ph - 72) / 17); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off = Mth.clamp(off - (int) Math.signum(v), 0, Math.max(0, list().size() - lines())); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); String[] h = {"Gegner", "Dauer", "Treffer", "Kassiert", "Äpfel", "Totems", "Perlen"}; int[] x = {18, 128, 162, 204, 250, 286, 326}; for (int i = 0; i < 7; i++) g.drawString(font, h[i], px + x[i], py + 30, Draw.MUTED, false); if (list().isEmpty()) { g.drawCenteredString(font, "Nach deinem nächsten Kampf steht hier der erste Bericht.", px + pw / 2, py + 110, Draw.MUTED); return; }
        for (int i = 0; i < lines() && i + off < list().size(); i++) { Fought f = list().get(i + off); int y = py + 42 + i * 17; Draw.round(g, px + 12, y, pw - 24, 15, 0x18FFFFFF); g.fill(px + 12, y + 2, px + 14, y + 13, f.win ? 0xFF7BE38B : 0xFFFF6B6B); String[] v = {f.who, time(f), f.hits + "", f.taken + "", f.apples + "", f.totems + "", f.pearls + ""}; for (int k = 0; k < 7; k++) g.drawString(font, v[k], px + x[k], y + 4, k == 0 ? f.win ? 0xFF7BE38B : 0xFFFF8A8A : Draw.TEXT, false); }
    }
}
