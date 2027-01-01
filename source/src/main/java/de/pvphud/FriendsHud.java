package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import java.util.*;
/** Kleine Kästen mit Leben, Rüstung und Händen der Freunde. */
final class FriendsHud {
    static final int W = 166, ROWS = 3; private static int H = 53;
    private static ItemStack APPLE, EAPPLE;
    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); Config c = Config.get(); if (!c.friends || mc.player == null || mc.options.hideGui || mc.debugEntries.isOverlayVisible()) return;
        List<FriendState> l = new ArrayList<>(); for (var f : Friends.data().list) if (f.show) { FriendState s = Friends.state(f); if (s != null) l.add(s); }
        if (l.isEmpty() && mc.screen instanceof LayoutScreen) { FriendState s = Friends.mine(mc); s.n = "Dein_Freund"; l.add(s); }
        if (l.isEmpty()) return;
        H = 53; for (FriendState s : l) if (c.friendApples && s.ega > 0 || c.friendFx && s.fx != null && s.fx.length > 0) H = 66;
        int cols = (l.size() + ROWS - 1) / ROWS; c.friendPos.begin(g, cols * (W + 3) - 3, Math.min(ROWS, l.size()) * (H + 3) - 3, 0);
        for (int i = 0; i < l.size(); i++) { g.pose().pushMatrix(); g.pose().translate(i / ROWS * (W + 3), 0); one(g, mc, l.get(i), i % ROWS * (H + 3)); g.pose().popMatrix(); }
        g.pose().popMatrix();
    }
    private static void one(GuiGraphics g, Minecraft mc, FriendState s, int y) {
        Font f = mc.font; if (Config.get().helpAlarm && Friends.low(s)) { float q = .5f + .5f * net.minecraft.util.Mth.sin(net.minecraft.util.Util.getMillis() % 1200 / 1200f * net.minecraft.util.Mth.TWO_PI); Draw.round(g, -1, y - 1, W + 2, H + 2, Draw.alpha(0xFF3B3B, .45f + .45f * q)); Draw.round(g, 0, y, W, H, 0xD0300C10); } else Draw.round(g, 0, y, W, H, Draw.PANEL); g.drawString(f, s.n, 5, y + 4, Draw.TEXT, true);
        String hp = s.hp <= 0 ? "tot" : PvpHud.heartText(s.hp + s.abs); float r = s.hp / s.max; int col = r > .6f ? Draw.GOOD : r > .3f ? 0xFFFFD54F : 0xFFFF5C5C;
        int x = W - 5 - f.width(hp); g.drawString(f, hp, x, y + 4, s.abs > 0 ? 0xFFFFD54F : col, true); g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("hud/heart/full"), x - 11, y + 3, 9, 9);
        String where = null; boolean same = Friends.sameServer(s);
        if (!same) where = "woanders"; else if (!Objects.equals(s.dim, Waypoints.dim())) where = switch (s.dim == null ? "" : s.dim) { case "minecraft:overworld" -> "Oberwelt"; case "minecraft:the_nether" -> "Nether"; case "minecraft:the_end" -> "End"; default -> "andere Welt"; }; else if (s.pos != null) where = Math.round(Math.sqrt(mc.player.distanceToSqr(s.pos[0] + .5, s.pos[1], s.pos[2] + .5))) + " m";
        int from = 5 + f.width(s.n) + 5; where = Rec.mask(where == null ? "" : where); if (!where.isEmpty() && from + f.width(where) < x - 13) g.drawString(f, where, from, y + 4, Draw.MUTED, true);
        g.fill(5, y + 14, W - 5, y + 15, 0x40FFFFFF); g.fill(5, y + 14, 5 + Math.round((W - 10) * Math.min(1, r)), y + 15, col);
        String[] n = {"X", "Y", "Z"}; if (s.pos == null) g.drawString(f, "Koordinaten aus", 5, y + 18, 0xFF6B7280, true);
        else { int cx = 5; for (int i = 0; i < 3; i++) { g.drawString(f, n[i], cx, y + 18, Draw.ACCENT, true); cx += f.width(n[i]) + 2; String v = Rec.mask(String.valueOf(s.pos[i])); g.drawString(f, v, cx, y + 18, Draw.TEXT, true); cx += f.width(v) + 5; } }
        for (int i = 0; i < 4; i++) item(g, f, s.a[i], 5 + i * 22, y + 28); item(g, f, s.m, 95, y + 28); item(g, f, s.o, 118, y + 28);
        Config c = Config.get(); if (c.friendApples && s.v >= 2) { if (APPLE == null) { APPLE = new ItemStack(Items.GOLDEN_APPLE); EAPPLE = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE); } g.renderItem(APPLE, 144, y + 27); Draw.center(g, f, "×" + s.ga, 152, y + 43, s.ga == 0 ? 0xFFFF5C5C : 0xFFFFD54F); }
        if (c.friendFx && s.fx != null) for (int i = 0; i < s.fx.length; i++) {
            var e = s.fx[i]; var h = e.holder(); int left = s.left(e), ex = 5 + i * 41; if (h == null || left == 0) continue;
            g.blitSprite(RenderPipelines.GUI_TEXTURED, Gui.getMobEffectSprite(h), ex, y + 53, 10, 10); g.drawString(f, left < 0 ? "∞" : left >= 3600 ? left / 3600 + " h" : String.format("%d:%02d", left / 60, left % 60), ex + 12, y + 54, left >= 0 && left <= 10 ? 0xFFFF5C5C : left >= 0 && left <= 30 ? 0xFFFFD54F : h.value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL ? 0xFFFF9F5A : Draw.GOOD, true);
        }
        if (c.friendApples && s.ega > 0) { g.pose().pushMatrix(); g.pose().translate(131, y + 52); g.pose().scale(.7f, .7f); g.renderItem(EAPPLE, 0, 0); g.pose().popMatrix(); g.drawString(f, "×" + s.ega, 143, y + 54, 0xFFBA68C8, true); }
    }
    private static void item(GuiGraphics g, Font f, FriendState.Item i, int x, int y) {
        if (i == null || i.stack().isEmpty()) { Draw.center(g, f, "–", x + 11, y + 5, 0xFF6B7280); return; }
        g.renderItem(i.stack(), x + 3, y - 1); String t = i.max > 0 ? String.valueOf(i.left) : "×" + i.c; float r = i.max > 0 ? i.left / (float) i.max : 1;
        Draw.center(g, f, t, x + 11, y + 15, i.max == 0 ? Draw.TEXT : r > .6f ? Draw.GOOD : r > .3f ? 0xFFFFD54F : r > .12f ? 0xFFFF9F5A : 0xFFFF5C5C);
    }
}
