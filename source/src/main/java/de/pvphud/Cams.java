package de.pvphud;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.gizmos.*;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.phys.*;
import java.util.*;
/** Fest aufgestellte Kameras. Solange das Kamera-Menü offen ist, zeichnet das Spiel die Welt abwechselnd aus jeder Kamera statt aus der eigenen Sicht. */
public final class Cams {
    static final int MAX = 10; static class Cam { String name = "", dim = ""; double x, y, z; float yaw, pitch; transient float dy, dp; transient Pic pic; transient long at; Vec3 pos() { return new Vec3(x, y, z); } } static class Data { List<Cam> list = new ArrayList<>(); }
    enum State { LIVE("LIVE"), FAR("Zu weit weg"), COVERED("Ein Block ist davor"), DIM("In einer anderen Welt"); final String text; State(String t) { text = t; } }
    private static Data data = new Data(); private static String world; private static Object level; private static int nr; private static float health;
    /** Aus: -2, alle abwechselnd: -1, sonst nur diese Kamera. */
    static int mode = -2; private static Cam now; private static int next, frames; private static long since; static int shots;
    /** Kopiert nur die Farben; im Nebel ist das Bild sonst durchsichtig. */
    private static final com.mojang.blaze3d.pipeline.RenderPipeline COPY = com.mojang.blaze3d.pipeline.RenderPipeline.builder().withLocation(PvpMod.id("pipeline/kamera")).withVertexShader("core/screenquad").withFragmentShader("core/blit_screen").withSampler("InSampler").withDepthWrite(false).withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST).withColorWrite(true, false).withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.EMPTY, com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES).build();
    private static final boolean FAST = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sodium");

    // ---- Wo erlaubt? ----
    /** HugoSMP und HugoPvP: fest gesperrt, dort hilft auch kein Schalter. */
    static boolean locked() { return Smp.HUGO.here() || Smp.HUGOPVP.here(); }
    static boolean allowed() { Minecraft mc = Minecraft.getInstance(); if (locked()) return false; if (Smp.test == null && mc.hasSingleplayerServer()) return true; String ip = ip(); return ip != null && Config.get().camServers.contains(ip); }
    static String testIp; static String ip() { return testIp != null ? testIp : Waypoints.serverIp(); }

    private static java.nio.file.Path file() { return Config.DIR.resolve("kameras").resolve(world + ".json"); }
    static List<Cam> list() { String k = Waypoints.worldKey(); if (!Objects.equals(k, world)) { clear(); world = k; data = k == null ? new Data() : Config.read(file(), Data.class); if (data == null || data.list == null) data = new Data(); data.list.removeIf(c -> c == null || c.dim == null || c.name == null || !Double.isFinite(c.x + c.y + c.z) || !Float.isFinite(c.yaw + c.pitch)); while (data.list.size() > MAX) data.list.remove(data.list.size() - 1); } return data.list; }
    static void save() { if (world != null) Config.write(file(), data); }
    private static void clear() { for (Cam c : data.list) free(c); data = new Data(); now = null; mode = -2; }
    private static void free(Cam c) { if (c.pic != null) { Minecraft.getInstance().getTextureManager().release(c.pic.id); c.pic = null; } }
    /** Stellt eine Kamera genau dorthin, wo man gerade steht und hinschaut. null, wenn es geklappt hat. */
    static String place(Minecraft mc) {
        var l = list(); if (l.size() >= MAX) return "Mehr als " + MAX + " Kameras gehen nicht."; Vec3 p = mc.player.getEyePosition(); if (Marker.blocked(mc, p)) return "Hier ist zu wenig Platz."; Cam c = new Cam(); int n = 1; while (taken("Kamera " + n)) n++; c.name = "Kamera " + n; c.dim = Waypoints.dim(); c.x = p.x; c.y = p.y; c.z = p.z; c.yaw = Mth.wrapDegrees(mc.player.getYRot()); c.pitch = mc.player.getXRot(); l.add(c); save(); return null;
    }
    private static boolean taken(String s) { for (Cam c : list()) if (c.name.equals(s)) return true; return false; }
    static void remove(Cam c) { free(c); list().remove(c); if (now == c) now = null; save(); }
    static State state(Cam c) {
        Minecraft mc = Minecraft.getInstance(); if (!c.dim.equals(Waypoints.dim())) return State.DIM; var v = c.pos(); if (v.subtract(mc.player.position()).horizontalDistance() > mc.options.getEffectiveRenderDistance() * 16 || mc.level.getChunkSource().getChunk(Mth.floor(v.x) >> 4, Mth.floor(v.z) >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) == null) return State.FAR;
        // Steckt die Kamera in einem Block, gibt es kein Bild, sonst könnte man durch Wände sehen.
        return Marker.blocked(mc, v) ? State.COVERED : State.LIVE;
    }
    static void open(Minecraft mc) { if (mc.player == null) return; if (locked()) { PvpMod.msg("Kameras sind auf HugoSMP gesperrt"); return; } if (!allowed()) { if (ip() != null) mc.setScreen(new CamAllow(null, ip())); return; } mc.setScreen(new CamScreen(null)); }

    // ---- Zeichnen ----
    public static boolean looking() { return now != null; }
    static void watch(int m) { mode = m; now = null; frames = 0; var p = Minecraft.getInstance().player; if (p != null) health = p.getHealth(); }
    static void stop() { mode = -2; now = null; }
    static void tick(Minecraft mc) {
        if (mc.player == null) { if (world != null) { clear(); world = null; } return; } if (mc.level != level) { level = mc.level; stop(); } if (mode == -2) return; float h = mc.player.getHealth();
        if (!(mc.screen instanceof CamScreen) && !(mc.screen instanceof CamView) || !allowed()) { stop(); return; } if (h < health - .01f) { stop(); mc.setScreen(null); PvpMod.msg("Du wirst angegriffen – Kameras zu!"); return; } health = h;
    }
    /** Vor jedem Bild: welche Kamera ist dran? */
    public static void frame() {
        Minecraft mc = Minecraft.getInstance(); if (mode == -2 || mc.level == null || mc.player == null || !allowed()) { now = null; return; } var l = list(); if (mode >= 0) { Cam c = mode < l.size() ? l.get(mode) : null; now = c != null && state(c) == State.LIVE ? c : null; return; }
        if (now != null && (frames < 4 || Util.getMillis() - since < (FAST ? 60 : 500)) && l.contains(now) && state(now) == State.LIVE) return; now = null; for (int i = 0; i < l.size() && now == null; i++) { Cam c = l.get(next++ % l.size()); if (state(c) == State.LIVE) now = c; } frames = 0; since = Util.getMillis();
    }
    public static Vec3 position() { return now.pos(); } public static float yaw() { return now.yaw + now.dy; } public static float pitch() { return Mth.clamp(now.pitch + now.dp, -90, 90); }
    /** Nach jedem Bild der Welt: abfotografieren. Erst das vierte, bis dahin hat sich nach dem Wechsel alles geladen. */
    public static void shot() {
        Cam c = now; if (c == null) return; frames++; if (mode >= 0 ? Util.getMillis() - c.at < 500 : frames < 4) return; var main = Minecraft.getInstance().getMainRenderTarget(); int w = main.width, h = main.height; if (main.getColorTexture() == null) return;
        if (c.pic == null || c.pic.target.width != w || c.pic.target.height != h) { free(c); c.pic = new Pic(PvpMod.id("kamera/" + nr++), w, h); Minecraft.getInstance().getTextureManager().register(c.pic.id, c.pic); }
        var en = RenderSystem.getDevice().createCommandEncoder(); en.clearColorTexture(c.pic.target.getColorTexture(), 0xFF000000);
        try (var r = en.createRenderPass(() -> "PvP-Mod Kamera", c.pic.target.getColorTextureView(), OptionalInt.empty())) { r.setPipeline(COPY); RenderSystem.bindDefaultUniforms(r); r.bindTexture("InSampler", main.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.NEAREST)); r.draw(0, 3); } c.at = Util.getMillis(); shots++;
    }
    static final class Pic extends AbstractTexture {
        final TextureTarget target; final Identifier id; Pic(Identifier id, int w, int h) { this.id = id; target = new TextureTarget("PvP-Mod Kamera", w, h, false); texture = target.getColorTexture(); textureView = target.getColorTextureView(); sampler = RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR); }
        @Override public void close() { texture = null; textureView = null; target.destroyBuffers(); }
    }
    static void draw(GuiGraphics g, Cam c, int x, int y, int w, int h) { g.fill(x, y, x + w, y + h, 0xFF05070A); if (c.pic != null) g.blit(c.pic.id, x, y, x + w, y + h, 0, 1, 1, 0); }
    static String ago(Cam c) { if (c.pic == null) return "Noch kein Bild"; long s = (Util.getMillis() - c.at) / 1000; return s < 60 ? "vor " + s + " Sek" : "vor " + s / 60 + " Min"; }
    /** Kleine Kamera in der Welt, damit man sie wiederfindet. Nicht durch Wände. */
    static void world(Minecraft mc) {
        if (looking() || mc.player == null || !allowed()) return; String d = Waypoints.dim(); for (Cam c : list()) { if (!c.dim.equals(d) || c.pos().distanceToSqr(mc.player.getEyePosition()) < 1 || c.pos().distanceToSqr(mc.player.position()) > 1600) continue; Vec3 p = c.pos(), v = Vec3.directionFromRotation(c.pitch, c.yaw); Gizmos.cuboid(AABB.ofSize(p, .3, .3, .3), GizmoStyle.strokeAndFill(Draw.ACCENT, 2, 0xC0181C24)); Gizmos.line(p, p.add(v.scale(.6)), Draw.ACCENT2, 4); }
    }
}
