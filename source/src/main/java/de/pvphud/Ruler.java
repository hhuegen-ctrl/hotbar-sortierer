package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.*;
import net.minecraft.world.phys.*;
/** Maßband: Taste drücken für Punkt 1, nochmal für Punkt 2, nochmal räumt auf. */
final class Ruler {
    static BlockPos a, b; private static Object level;
    private static BlockPos look(Minecraft mc) { return mc.player.pick(100, 1, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK ? h.getBlockPos().immutable() : null; }
    static void key(Minecraft mc) { if (b != null) { stop(); PvpMod.msg("Maßband weggeräumt"); return; } BlockPos p = look(mc); if (p == null) { PvpMod.msg("Schau auf einen Block"); return; } if (a == null) { a = p; level = mc.level; PvpMod.msg("Punkt 1 gesetzt. Nochmal " + PvpMod.name(PvpMod.RULE) + " für Punkt 2"); } else b = p; }
    static void stop() { a = b = null; }
    static BlockPos end(Minecraft mc) { return b != null ? b : look(mc); }
    static int[] size(BlockPos p, BlockPos q) { return new int[]{Math.abs(p.getX() - q.getX()) + 1, Math.abs(p.getY() - q.getY()) + 1, Math.abs(p.getZ() - q.getZ()) + 1}; }
    static void world(Minecraft mc) { Plan.world(mc); if (a == null) return; if (mc.level != level) { stop(); return; } BlockPos e = end(mc); if (e == null) e = a; AABB x = new AABB(a).minmax(new AABB(e)).inflate(.01); Gizmos.cuboid(x, GizmoStyle.strokeAndFill(Draw.ACCENT, 2.5f, Draw.alpha(Draw.ACCENT, .12f))); Gizmos.line(Vec3.atCenterOf(a), Vec3.atCenterOf(e), 0xFFFFD54F, 4).setAlwaysOnTop(); }
    static String text(BlockPos p, BlockPos q) { int[] s = size(p, q); return s[0] + " x " + s[1] + " x " + s[2] + "  •  Luftlinie " + String.format(java.util.Locale.GERMANY, "%.1f", Math.sqrt(p.distSqr(q))) + "  •  " + (long) s[0] * s[1] * s[2] + " Blöcke"; }
    static void render(GuiGraphics g) { Minecraft mc = Minecraft.getInstance(); if (a == null || mc.player == null || mc.level != level || mc.options.hideGui) return; BlockPos e = end(mc); String s = e == null ? "Schau auf einen Block" : text(a, e), h = b == null ? PvpMod.name(PvpMod.RULE) + ": Punkt 2 setzen" : "Breite X, Höhe Y, Tiefe Z  •  " + PvpMod.name(PvpMod.RULE) + ": weg"; int w = Math.max(mc.font.width(s), mc.font.width(h)) + 16, x = g.guiWidth() / 2 - w / 2, y = g.guiHeight() - 100; Draw.round(g, x, y, w, 28, Draw.PANEL); Draw.center(g, mc.font, s, g.guiWidth() / 2, y + 5, Draw.ACCENT); Draw.center(g, mc.font, h, g.guiWidth() / 2, y + 16, Draw.MUTED); }
}
