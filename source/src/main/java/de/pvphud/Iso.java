package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;
/** Zeichnet einen Bauplan schräg von oben, aus lauter kleinen Block-Bildern. */
final class Iso {
    private record Q(float x, float y, ItemStack s) {} private static Plan.Bp last; private static int turn; private static List<Q> list = List.of(); private static float[] size;
    static boolean solid(Plan.Bp p, int x, int y, int z) { if (x < 0 || y < 0 || z < 0 || x >= p.w() || y >= p.h() || z >= p.d()) return false; BlockState b = p.at(x, y, z); return !b.isAir() && b != Gen.DIG && b.isSolidRender(); }
    static void draw(GuiGraphics g, Plan.Bp src, int rot, int x, int y, int w, int h) {
        if (src != last || rot != turn) { last = src; turn = rot; Plan.Bp p = src; for (int i = 0; i < rot; i++) p = Plan.turn(p); List<Q> l = new ArrayList<>(); float[] q = {9999, 9999, -9999, -9999}; Map<BlockState, ItemStack> c = new HashMap<>();
            for (int b = 0; b < p.h(); b++) for (int s = 0; s < p.w() + p.d() - 1; s++) for (int a = Math.max(0, s - p.d() + 1); a <= Math.min(s, p.w() - 1); a++) { int z = s - a; BlockState k = p.at(a, b, z); if (k.isAir() || k == Gen.DIG || solid(p, a + 1, b, z) && solid(p, a, b + 1, z) && solid(p, a, b, z + 1)) continue; ItemStack i = c.computeIfAbsent(k, v -> MenuScreen.stack(Plan.item(v))); if (i.isEmpty()) continue; float u = (a - z) * 7.07f, v = (a + z) * 3.54f - b * 8.66f; l.add(new Q(u, v, i)); q[0] = Math.min(q[0], u); q[1] = Math.min(q[1], v); q[2] = Math.max(q[2], u + 16); q[3] = Math.max(q[3], v + 16); }
            int max = 2200; if (l.size() > max) { List<Q> t = new ArrayList<>(); for (int i = 0; i < l.size(); i++) if ((long) i * max / l.size() != (long) (i - 1) * max / l.size()) t.add(l.get(i)); l = t; } list = l; size = q; }
        if (list.isEmpty()) return; float s = Math.min(2.5f, Math.min(w / (size[2] - size[0]), h / (size[3] - size[1]))); g.enableScissor(x, y, x + w, y + h); g.pose().pushMatrix(); g.pose().translate(x + (w - (size[2] - size[0]) * s) / 2, y + (h - (size[3] - size[1]) * s) / 2); g.pose().scale(s, s); g.pose().translate(-size[0], -size[1]); for (Q q : list) { g.pose().pushMatrix(); g.pose().translate(q.x, q.y); g.renderItem(q.s, 0, 0); g.pose().popMatrix(); } g.pose().popMatrix(); g.disableScissor();
    }
}
