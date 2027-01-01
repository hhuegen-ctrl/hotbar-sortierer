package de.pvphud;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.gizmos.*;
import net.minecraft.world.phys.*;
import java.util.*;
public final class WaypointView {
    /** Kästen in der Welt. */
    public static void world() {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return;
        Config c = Config.get(); Vec3 cam = mc.gameRenderer.getMainCamera().position();
        if (c.waypoints) for (Waypoint w : Waypoints.shown()) if (w.visible && dist(w.box(), cam) < 256 && w.inRange(mc.player.position())) box(w.box(), w.color, c.throughWalls, .20f);
        if (Cams.looking()) return; Chests.world(mc); Ruler.world(mc); Cams.world(mc);
        if (!Marker.active) return;
        Marker.aim();
        if (Marker.first != null) {
            Waypoint s = Waypoint.of(Marker.first, Marker.target == null ? Marker.first : Marker.target, "");
            box(s.box(), 0xFFFFFF, true, .16f);
        } else if (Marker.target != null) box(new AABB(Marker.target), 0xFFFFFF, false, .14f);
    }
    private static void box(AABB b, int rgb, boolean walls, float fill) {
        AABB o = b.inflate(.004);
        Gizmos.cuboid(o, GizmoStyle.strokeAndFill(Draw.alpha(rgb, 1), 2.5f, Draw.alpha(rgb, fill)));
        if (walls) Gizmos.cuboid(o, GizmoStyle.strokeAndFill(Draw.alpha(rgb, .35f), 1.5f, Draw.alpha(rgb, .05f))).setAlwaysOnTop();
    }
    private static double dist(AABB b, Vec3 p) { return Math.sqrt(b.distanceToSqr(p)); }
    private record Label(Waypoint w, double d, int x, int y, boolean focus) {}
    static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null || mc.options.hideGui) return;
        Config c = Config.get();
        List<FriendMarks.Mark> fr = FriendMarks.list(mc); boolean own = c.waypoints && c.labels;
        List<Share.Ping> ping = new ArrayList<>(); for (var p : Share.pings) if (p.dim().equals(Waypoints.dim())) ping.add(p);
        List<Finder.Found> st = new ArrayList<>(); if (Finder.active()) for (var k : Finder.Kind.values()) { var f = k.on() ? Finder.here(k) : null; if (f != null && f.box() != null) st.add(f); }
        if (own || !fr.isEmpty() || !ping.isEmpty() || !st.isEmpty() || Chests.item != null) {
            Vec3 cam = mc.gameRenderer.getMainCamera().position(); var fwd = mc.gameRenderer.getMainCamera().forwardVector();
            int W = g.guiWidth(), H = g.guiHeight(); List<Label> ls = new ArrayList<>();
            if (own) for (Waypoint w : Waypoints.shown()) {
                if (!w.visible || !w.inRange(mc.player.position()) || !c.throughWalls && hidden(mc, w, cam)) continue;
                add(mc, ls, w, w.top(), dist(w.box(), cam), cam, fwd, W, H);
            }
            for (var p : ping) { Waypoint w = new Waypoint(); w.name = p.who() + (p.foe() ? ": Gegner!" : ": Hier"); w.color = p.foe() ? 0xFF5C5C : 0xFFD54F; w.friend = true; add(mc, ls, w, p.pos().add(0, .5, 0), p.pos().distanceTo(mc.player.position()), cam, fwd, W, H); }
            if (Chests.item != null && !Chests.spots.isEmpty() && Config.get().chestGlow) { Vec3 at = Vec3.atCenterOf(Chests.spots.get(Chests.index).pos()).add(0, .9, 0); add(mc, ls, Chests.label(), at, at.distanceTo(mc.player.position()), cam, fwd, W, H); }
            for (var f : st) { Waypoint w = new Waypoint(); w.name = f.kind().title; w.color = f.kind().color; w.friend = true; Vec3 at = Finder.spot(mc, f, cam); add(mc, ls, w, at, f.kind().deep ? at.distanceTo(mc.player.position()) : f.dist(mc.player.getX(), mc.player.getZ()), cam, fwd, W, H); }
            for (var m : fr) add(mc, ls, m.w(), m.pos().add(0, 2.35, 0), m.pos().distanceTo(mc.player.position()), cam, fwd, W, H);
            ls.sort(Comparator.comparing(Label::focus).thenComparing(Comparator.comparingDouble(Label::d).reversed()));
            List<int[]> used = new ArrayList<>();
            for (int i = ls.size() - 1; i >= 0; i--) {
                Label l = ls.get(i); int[] z = size(mc.font, l); int x = l.x - z[0] / 2, y = l.y - z[1];
                for (int n = 0; n < 12; n++) { int[] hit = null; for (int[] u : used) if (x < u[0] + u[2] && x + z[0] > u[0] && y < u[1] + u[3] && y + z[1] > u[1]) hit = u; if (hit == null) break; y = hit[1] - z[1] - 1; }
                used.add(new int[]{x, y, z[0], z[1]}); ls.set(i, new Label(l.w, l.d, l.x, y + z[1], l.focus));
            }
            for (Label l : ls) { g.nextStratum(); label(g, mc.font, l); }
        }
        if (Marker.active) help(g, mc);
    }
    private static boolean hidden(Minecraft mc, Waypoint w, Vec3 cam) {
        var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(cam, w.top().add(0, -.4, 0), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.BLOCK && !w.contains(hit.getBlockPos());
    }
    private static void add(Minecraft mc, List<Label> ls, Waypoint w, Vec3 p, double d, Vec3 cam, org.joml.Vector3fc fwd, int W, int H) {
        Vec3 r = p.subtract(cam); if (r.x * fwd.x() + r.y * fwd.y() + r.z * fwd.z() < .1) return;
        // Sehr weite Punkte auf dem Sichtstrahl heranholen, damit nichts hinter der Sichtweite verschwindet.
        if (r.length() > 64) p = cam.add(r.normalize().scale(64));
        Vec3 s = mc.gameRenderer.projectPointToScreen(p); if (Math.abs(s.x) > 1.1 || Math.abs(s.y) > 1.1) return;
        int x = (int) Math.round((s.x + 1) / 2 * W), y = (int) Math.round((1 - s.y) / 2 * H);
        ls.add(new Label(w, d, x, y, Math.abs(x - W / 2) < 45 && Math.abs(y - H / 2) < 28));
    }
    private static String distText(Label l) { return (l.d < 1000 ? Math.round(l.d) + " m" : String.format(Locale.GERMANY, "%.1f km", l.d / 1000)) + l.w.extra; }
    private static List<String> note(Font f, Label l) {
        List<String> r = new ArrayList<>(); if (!l.focus) return r;
        String rest = l.w.note.strip();
        while (!rest.isEmpty() && r.size() < 5) {
            String part = f.plainSubstrByWidth(rest, 170); if (part.isEmpty()) break;
            if (part.length() < rest.length()) { int sp = part.lastIndexOf(' '); if (sp > 0) part = part.substring(0, sp); }
            r.add(part); rest = rest.substring(part.length()).stripLeading();
        }
        return r;
    }
    private static float scale(Label l) { return l.focus || l.d < 24 ? 1f : .75f; }
    private static int[] box(Font f, Label l) {
        List<String> n = note(f, l); int w = f.width(l.w.name) + 6 + f.width(distText(l)); for (String s : n) w = Math.max(w, f.width(s));
        return new int[]{w + 13, 16 + n.size() * 10};
    }
    private static int[] size(Font f, Label l) { int[] b = box(f, l); return new int[]{Math.round(b[0] * scale(l)), Math.round(b[1] * scale(l))}; }
    private static void label(GuiGraphics g, Font f, Label l) {
        String d = distText(l); List<String> note = note(f, l); int[] b = box(f, l); int bw = b[0], bh = b[1], x = -bw / 2, y = -bh;
        float a = l.focus ? 1 : .8f, sc = scale(l);
        g.pose().pushMatrix(); g.pose().translate(l.x, l.y); g.pose().scale(sc, sc);
        Draw.round(g, x, y, bw, bh, Draw.alpha(0x101318, a * .72f));
        g.fill(x + 3, y + 4, x + 5, y + bh - 4, Draw.alpha(l.w.color, a));
        g.drawString(f, l.w.name, x + 8, y + 4, Draw.alpha(0xF2F4F7, a), false);
        g.drawString(f, d, x + 8 + f.width(l.w.name) + 6, y + 4, Draw.alpha(0x9AA3AF, a), false);
        if (l.w.friend) for (int i = 0; i < 4; i++) g.fill(-4 + i, i, 4 - i, i + 1, Draw.alpha(l.w.color, a));
        for (int i = 0; i < note.size(); i++) g.drawString(f, note.get(i), x + 8, y + 14 + i * 10, 0xFFC5CBD3, false);
        g.pose().popMatrix();
    }
    private static void help(GuiGraphics g, Minecraft mc) {
        Font f = mc.font; String t, h;
        if (Marker.first == null) { t = Marker.drone ? "Drohne" : "Markieren"; h = "Linksklick: Ecke setzen  •  Rechtsklick: einen Block beschriften  •  " + PvpMod.name(PvpMod.MARK) + ": Ende"; }
        else {
            Waypoint s = Waypoint.of(Marker.first, Marker.target == null ? Marker.first : Marker.target, "");
            t = "Auswahl: " + s.size(); h = "Linksklick: zweite Ecke  •  Rechtsklick: nur dieser Block  •  Mausrad-Klick: abbrechen";
        }
        String info = Marker.drone ? "WASD fliegen  •  Leertaste/Schleichen: hoch/runter  •  Mausrad: Tempo " + Math.round(Marker.speed) + (Cams.allowed() ? "  •  " + PvpMod.name(PvpMod.CAM) + ": Kamera aufstellen" : "") : null;
        int w = Math.max(f.width(t), Math.max(f.width(h), info == null ? 0 : f.width(info))) + 16, H = info == null ? 30 : 40;
        int cx = g.guiWidth() / 2, y = g.guiHeight() - (Config.get().hud ? 40 : 56) - H; float sc = Math.min(1, (g.guiWidth() - 8f) / w);
        g.nextStratum(); g.pose().pushMatrix(); g.pose().translate(cx, y); g.pose().scale(sc, sc);
        Draw.round(g, -w / 2, 0, w, H, Draw.PANEL);
        g.drawCenteredString(f, t, 0, 6, Draw.ACCENT); g.drawCenteredString(f, h, 0, 17, Draw.TEXT);
        if (info != null) g.drawCenteredString(f, info, 0, 28, Draw.MUTED);
        g.pose().popMatrix();
    }
}
