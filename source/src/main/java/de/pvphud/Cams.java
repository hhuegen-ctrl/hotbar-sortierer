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
    static final int MAX = 10; static class Cam { String name = "", dim = "", id; double x, y, z; float yaw, pitch, zoom = 1; String group = ""; boolean lapse, guard; transient float dy, dp; transient Pic pic; transient Flat flat; transient boolean soft, covered, asked; transient long at, kept, softAt, tried; Vec3 pos() { return new Vec3(x, y, z); } } static class Data { List<Cam> list = new ArrayList<>(); }
    enum State { LIVE("LIVE"), FAR("Zu weit weg"), COVERED("Ein Block ist davor"), DIM("In einer anderen Welt"); final String text; State(String t) { text = t; } }
    private static Data data = new Data(); private static String world; private static Object level; private static int nr; private static float health;
    /** Aus: -2, alle abwechselnd: -1, sonst nur diese Kamera. */
    static int mode = -2; private static Cam now; private static int next, frames; private static long since; static int shots; static boolean fresh;
    /** Kopiert nur die Farben; im Nebel ist das Bild sonst durchsichtig. */
    private static final com.mojang.blaze3d.pipeline.RenderPipeline COPY = com.mojang.blaze3d.pipeline.RenderPipeline.builder().withLocation(PvpMod.id("pipeline/kamera")).withVertexShader("core/screenquad").withFragmentShader("core/blit_screen").withSampler("InSampler").withDepthWrite(false).withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST).withColorWrite(true, false).withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.EMPTY, com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES).build();
    private static final boolean FAST = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sodium");

    // ---- Wo erlaubt? ----
    /** HugoSMP und HugoPvP: fest gesperrt, dort hilft auch kein Schalter. */
    static boolean locked() { return Smp.HUGO.here() || Smp.HUGOPVP.here(); }
    static boolean allowed() { Minecraft mc = Minecraft.getInstance(); if (locked()) return false; if (Smp.test == null && mc.hasSingleplayerServer()) return true; String ip = ip(); return ip != null && Config.get().camServers.contains(ip); }
    static String testIp; static String ip() { return testIp != null ? testIp : Waypoints.serverIp(); }

    private static java.nio.file.Path file() { return Config.DIR.resolve("kameras").resolve(world + ".json"); }
    static List<Cam> list() { String k = Waypoints.worldKey(); if (!Objects.equals(k, world)) { clear(); world = k; data = k == null ? new Data() : Config.read(file(), Data.class); if (data == null || data.list == null) data = new Data(); for (Cam c : data.list) if (c != null && (c.id == null || !c.id.matches("[a-z0-9]{1,16}"))) c.id = newId(); data.list.removeIf(c -> c == null || c.dim == null || c.name == null || !Double.isFinite(c.x + c.y + c.z) || !Float.isFinite(c.yaw + c.pitch)); while (data.list.size() > MAX) data.list.remove(data.list.size() - 1); for (Cam c : data.list) { if (!(c.zoom >= 1 && c.zoom <= 8)) c.zoom = 1; if (c.group == null) c.group = ""; old(c); } } return data.list; }
    private static String newId() { return Long.toString(java.util.concurrent.ThreadLocalRandom.current().nextLong(1L << 50), 36); }
    private static java.nio.file.Path image(Cam c) { return Config.DIR.resolve("kameras").resolve(world).resolve(c.id + ".png"); }
    /** Das letzte Bild von der Festplatte, damit man auch nach einem Neustart etwas sieht. */
    private static void old(Cam c) { var p = image(c); if (!java.nio.file.Files.exists(p)) return; Util.nonCriticalIoPool().execute(() -> { try (var in = java.nio.file.Files.newInputStream(p)) { var i = com.mojang.blaze3d.platform.NativeImage.read(in); long t = java.nio.file.Files.getLastModifiedTime(p).toMillis(); Minecraft.getInstance().execute(() -> { if (c.pic != null || c.flat != null || !data.list.contains(c)) { i.close(); return; } flat(c, i, false); c.at = Util.getMillis() - Math.max(0, System.currentTimeMillis() - t); }); } catch (java.io.IOException | RuntimeException e) { PvpMod.LOG.warn("Altes Kamera-Bild nicht lesbar", e); } }); }
    private static void keep(Cam c, com.mojang.blaze3d.platform.NativeImage i, boolean close) { var p = image(c); c.kept = Util.getMillis(); var s = close ? i : copy(i); Util.nonCriticalIoPool().execute(() -> { var q = Shots.shrink(s, 640); try { java.nio.file.Files.createDirectories(p.getParent()); q.writeToFile(p); } catch (java.io.IOException | RuntimeException e) { PvpMod.LOG.warn("Kamera-Bild nicht gespeichert", e); } finally { q.close(); } }); }
    private static com.mojang.blaze3d.platform.NativeImage copy(com.mojang.blaze3d.platform.NativeImage a) { var b = new com.mojang.blaze3d.platform.NativeImage(a.getWidth(), a.getHeight(), false); b.copyFrom(a); return b; }
    /** Fertiges Bild einsetzen: selbst berechnet oder von der Festplatte. */
    static void flat(Cam c, com.mojang.blaze3d.platform.NativeImage i, boolean fresh) { var old = c.flat == null ? null : c.flat.getPixels(); if (fresh && old != null && old.getWidth() == i.getWidth() && old.getHeight() == i.getHeight()) { old.copyFrom(i); c.flat.upload(); c.soft = true; Cams.fresh = true; c.at = c.softAt = Util.getMillis(); if (c.at - c.kept > 20_000) keep(c, i, true); else i.close(); return; } if (c.flat != null) Minecraft.getInstance().getTextureManager().release(c.flat.id); c.flat = new Flat(PvpMod.id("kamera/" + nr++), i); Minecraft.getInstance().getTextureManager().register(c.flat.id, c.flat); c.soft = true; if (fresh) { c.at = c.softAt = Util.getMillis(); if (c.at - c.kept > 20_000) keep(c, i, false); } }
    static void save() { if (world != null) Config.write(file(), data); }
    /** Nur im Test: wie nach einem Neustart. */
    static void forget() { save(); clear(); world = null; }
    private static void clear() { for (Cam c : data.list) free(c); data = new Data(); now = null; mode = -2; }
    private static void free(Cam c) { if (c.flat != null) { Minecraft.getInstance().getTextureManager().release(c.flat.id); c.flat = null; } if (c.pic != null) { Minecraft.getInstance().getTextureManager().release(c.pic.id); c.pic = null; } }
    /** Stellt eine Kamera genau dorthin, wo man gerade steht und hinschaut. null, wenn es geklappt hat. */
    static String place(Minecraft mc) {
        var l = list(); if (l.size() >= MAX) return "Mehr als " + MAX + " Kameras gehen nicht."; Vec3 p = mc.player.getEyePosition(); return place(mc, p, mc.player.getYRot(), mc.player.getXRot());
    }
    /** Auch von der Drohne aus. */
    static String place(Minecraft mc, Vec3 p, float yaw, float pitch) {
        var l = list(); if (l.size() >= MAX) return "Mehr als " + MAX + " Kameras gehen nicht."; if (Marker.blocked(mc, p)) return "Hier ist zu wenig Platz."; Cam c = new Cam(); c.id = newId(); int n = 1; while (taken("Kamera " + n)) n++; c.name = "Kamera " + n; c.dim = Waypoints.dim(); c.x = p.x; c.y = p.y; c.z = p.z; c.yaw = Mth.wrapDegrees(yaw); c.pitch = pitch; l.add(c); save(); return null;
    }
    private static boolean taken(String s) { for (Cam c : list()) if (c.name.equals(s)) return true; return false; }
    static void remove(Cam c) { free(c); try { java.nio.file.Files.deleteIfExists(image(c)); } catch (java.io.IOException ignored) {} Film.drop(c); list().remove(c); if (now == c) now = null; save(); }
    static State state(Cam c) {
        Minecraft mc = Minecraft.getInstance(); if (!c.dim.equals(Waypoints.dim())) return State.DIM; var v = c.pos(); if (v.subtract(mc.player.position()).horizontalDistance() > mc.options.getEffectiveRenderDistance() * 16 || mc.level.getChunkSource().getChunk(Mth.floor(v.x) >> 4, Mth.floor(v.z) >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) == null) return State.FAR;
        // Steckt die Kamera in einem Block, gibt es kein Bild, sonst könnte man durch Wände sehen.
        return Marker.blocked(mc, v) ? State.COVERED : State.LIVE;
    }
    /** null, wenn das Bild gerade aktuell ist, sonst der Grund. */
    static String problem(Cam c) { State s = state(c); if (s == State.LIVE) return c.covered && c.soft ? State.COVERED.text : Util.getMillis() - c.at < 6000 || mode >= 0 ? null : tex(c) == null ? "Bild kommt gleich" : Fight.attacked() ? "Pause im Kampf" : "Gleich wieder da"; if (s == State.COVERED) return s.text; if (!SoftView.own()) return s.text; if (c.covered) return State.COVERED.text; return c.softAt > 0 && Util.getMillis() - c.softAt < 12_000 ? null : "Wird geladen"; }
    record Tex(Identifier id, int gl, boolean flip) {}
    /** Das neueste Bild, egal woher. flip: auf dem Kopf gespeichert. */
    static Tex tex(Cam c) { AbstractTexture t = c.soft && c.flat != null || c.pic == null ? c.flat : c.pic; if (t == null) return null; return new Tex(t == c.flat ? c.flat.id : c.pic.id, t.getTexture() instanceof com.mojang.blaze3d.opengl.GlTexture g ? g.glId() : 0, t == c.pic); }
    static final class Flat extends net.minecraft.client.renderer.texture.DynamicTexture { final Identifier id; Flat(Identifier id, com.mojang.blaze3d.platform.NativeImage i) { super(() -> "PvP-Mod Kamera", i); this.id = id; sampler = RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR); } }
    static void open(Minecraft mc) { if (mc.player == null) return; if (locked()) { PvpMod.msg("Kameras sind auf HugoSMP gesperrt"); return; } if (!allowed()) { if (ip() != null) mc.setScreen(new CamAllow(null, ip())); return; } mc.setScreen(new CamScreen(null)); }

    // ---- Zeichnen ----
    public static boolean looking() { return now != null; }
    /** Nachtsicht gibt es nur in der eigenen Welt. */
    public static boolean night() { return now != null && Config.get().camNight && SoftView.own(); }
    private static Cam extra; private static long lastPass; static int passes; private static java.lang.reflect.Method uncull; private static boolean searched;
    static final String[] TEMPO = {"Sparsam", "Flüssig", "Sehr flüssig"}; private static final int[] RATE = {10, 30, 60}; static int more, force = -1; private static long adapt;
    /** Zusätzliche Bilder aus den Kameras. Im Menü so viele, dass trotzdem etwa 60 FPS bleiben; im eigenen Fenster nach dem eingestellten Tempo, bei wenig FPS weniger und im Kampf gar nicht. */
    public static void pass(net.minecraft.client.renderer.GameRenderer r, net.minecraft.client.DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance(); if (!FAST || mc.player == null || !allowed()) return; if (!Film.want.isEmpty() && mode != -1 && !Marker.drone) { film(mc, r, d); } long t = Util.getMillis(); int fps = mc.getFps(), n;
        if (mode == -1) { int live = 0; for (Cam c : list()) if (state(c) == State.LIVE) live++; if (t - adapt > 1000) { adapt = t; if (fps > 75 || fps >= 58 && fps >= mc.options.framerateLimit().get() - 3) more++; else if (fps < 50) more--; } more = Math.max(0, Math.min(more, live - 1)); n = force >= 0 ? Math.min(force, live - 1) : more; }
        else { if (!CamWindow.on() || mode != -2 || Marker.drone || Fight.attacked()) return; int rate = Math.min(RATE[Config.get().camSpeed], fps < 40 ? 4 : fps < 60 ? 10 : 60); if (t - lastPass < 1000 / rate - 2) return; lastPass = t; n = 1; }
        if (n <= 0) return; Cam keep = now; int kf = frames; var l = list(); var o = mc.options.bobView(); Boolean bob = o.value; float f0 = r.fovModifier, f1 = r.oldFovModifier; boolean did = false;
        try { o.value = false; r.fovModifier = r.oldFovModifier = 1; for (int k = 0; k < n; k++) { Cam c = mode == -2 && CamWindow.big >= 0 ? CamWindow.big < l.size() && state(l.get(CamWindow.big)) == State.LIVE ? l.get(CamWindow.big) : null : pick(l, keep); if (c == null) break; did = true; visible(mc, c); extra = c; if (Config.get().camNight) r.lightTexture().updateLightTexture = true; r.updateCamera(d); uniform(mc, r, d); r.renderLevel(d); now = c; frames = 99; shot(); passes++; } }
        finally { extra = null; now = keep; frames = kf; if (did && Config.get().camNight) r.lightTexture().updateLightTexture = true; o.value = bob; r.fovModifier = f0; r.oldFovModifier = f1; if (did) { r.fogRenderer.endFrame(); r.updateCamera(d); uniform(mc, r, d); } }
    }
    /** Ein einzelnes Bild für Zeitraffer oder Besuch, ohne dass ein Kamera-Menü offen sein muss. */
    private static void film(Minecraft mc, net.minecraft.client.renderer.GameRenderer r, net.minecraft.client.DeltaTracker d) { Cam c = Film.want.iterator().next(); if (!list().contains(c) || state(c) != State.LIVE) { Film.want.remove(c); return; } Cam keep = now; int kf = frames; var o = mc.options.bobView(); Boolean bob = o.value; float f0 = r.fovModifier, f1 = r.oldFovModifier; try { o.value = false; r.fovModifier = r.oldFovModifier = 1; visible(mc, c); extra = c; if (Config.get().camNight) r.lightTexture().updateLightTexture = true; r.updateCamera(d); uniform(mc, r, d); r.renderLevel(d); now = c; frames = 99; shot(); if (c.pic != null) Film.store(c, c.pic.target); else Film.want.remove(c); } finally { extra = null; now = keep; frames = kf; if (Config.get().camNight) r.lightTexture().updateLightTexture = true; o.value = bob; r.fovModifier = f0; r.oldFovModifier = f1; r.fogRenderer.endFrame(); r.updateCamera(d); uniform(mc, r, d); } }
    private static Cam pick(List<Cam> l, Cam not) { for (int i = 0; i < l.size(); i++) { Cam c = l.get(next++ % l.size()); if (c != not && state(c) == State.LIVE) return c; } return null; }
    private static void uniform(Minecraft mc, net.minecraft.client.renderer.GameRenderer r, net.minecraft.client.DeltaTracker d) { r.globalSettingsUniform.update(mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.options.glintStrength().get(), mc.level.getGameTime(), d, mc.options.getMenuBackgroundBlurriness(), r.getMainCamera(), mc.options.textureFiltering().get() == net.minecraft.client.TextureFilteringMethod.RGSS); }
    /** Der Mod „Entity Culling“ versteckt, was der Spieler nicht sieht. Vor der Kamera soll es trotzdem da sein. */
    private static void visible(Minecraft mc, Cam c) { if (!searched) { searched = true; try { uncull = Class.forName("dev.tr7zw.entityculling.access.Cullable").getMethod("setCulled", boolean.class); } catch (ReflectiveOperationException | LinkageError ignored) {} } if (uncull == null) return; try { for (var e : mc.level.getEntities((net.minecraft.world.entity.Entity) null, new AABB(c.pos(), c.pos()).inflate(48))) uncull.invoke(e, false); } catch (ReflectiveOperationException | IllegalArgumentException e) { uncull = null; } }
    /** Bilder von weit entfernten Kameras in der eigenen Welt: reihum, immer nur eins auf einmal. */
    private static void far(Minecraft mc) { if (mode == -2 && !CamWindow.on() || !allowed() || !SoftView.own()) return; var l = list(); int one = mode >= 0 ? mode : mode == -2 ? CamWindow.big : -1; Cam best = null; for (int i = 0; i < l.size(); i++) { if (one >= 0 && i != one) continue; Cam c = l.get(i); State s = state(c); if (s != State.FAR && s != State.DIM && (FAST || mode != -2 || s != State.LIVE)) continue; if (Util.getMillis() - c.tried > (one >= 0 ? 40 : 250) && (best == null || c.tried < best.tried)) best = c; } if (best != null && SoftView.start(best, mc.getWindow().getWidth() / (float) Math.max(1, mc.getWindow().getHeight()))) best.tried = Util.getMillis(); }
    static void watch(int m) { mode = m; now = null; frames = 0; var p = Minecraft.getInstance().player; if (p != null) health = p.getHealth(); }
    static void stop() { mode = -2; now = null; }
    static void tick(Minecraft mc) {
        if (mc.player == null) { if (world != null) { clear(); world = null; } return; } if (mc.level != level) { level = mc.level; stop(); } if (locked()) CamWindow.close(); far(mc); if (mode == -2) return; float h = mc.player.getHealth();
        if (!(mc.screen instanceof CamScreen) && !(mc.screen instanceof CamView) || !allowed()) { stop(); return; } if (h < health - .01f) { stop(); mc.setScreen(null); PvpMod.msg("Du wirst angegriffen – Kameras zu!"); return; } health = h;
    }
    /** Vor jedem Bild: welche Kamera ist dran? */
    public static void frame() {
        if (extra != null) { now = extra; return; } Minecraft mc = Minecraft.getInstance(); if (mode == -2 || mc.level == null || mc.player == null || !allowed()) { now = null; return; } var l = list(); if (mode >= 0) { Cam c = mode < l.size() ? l.get(mode) : null; now = c != null && state(c) == State.LIVE ? c : null; return; }
        if (now != null && (FAST ? frames < 1 : frames < 4 || Util.getMillis() - since < 500) && l.contains(now) && state(now) == State.LIVE) return; now = null; for (int i = 0; i < l.size() && now == null; i++) { Cam c = l.get(next++ % l.size()); if (state(c) == State.LIVE) now = c; } frames = 0; since = Util.getMillis();
    }
    /** Zoom verkleinert den Blickwinkel. */
    public static float zoom(float fov) { return now == null || now.zoom <= 1 ? fov : zoomed(fov, now.zoom); } static float zoomed(float fov, float z) { return (float) Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(fov) / 2) / z)); }
    static List<String> groups() { var t = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER); for (Cam c : list()) if (!c.group.isBlank()) t.add(c.group); return List.copyOf(t); }
    public static Vec3 position() { return now.pos(); } public static float yaw() { return now.yaw + now.dy; } public static float pitch() { return Mth.clamp(now.pitch + now.dp, -90, 90); }
    /** Nach jedem Bild der Welt: abfotografieren. Erst das vierte, bis dahin hat sich nach dem Wechsel alles geladen. */
    public static void shot() {
        Cam c = now; if (c == null) return; frames++; if (mode >= 0 ? Util.getMillis() - c.at < 500 && !c.soft : frames < (FAST ? 1 : 4)) return; var main = Minecraft.getInstance().getMainRenderTarget(); int w = main.width, h = main.height; if (main.getColorTexture() == null) return;
        if (c.pic == null || c.pic.target.width != w || c.pic.target.height != h) { free(c); c.pic = new Pic(PvpMod.id("kamera/" + nr++), w, h); Minecraft.getInstance().getTextureManager().register(c.pic.id, c.pic); }
        var en = RenderSystem.getDevice().createCommandEncoder(); en.clearColorTexture(c.pic.target.getColorTexture(), 0xFF000000);
        try (var r = en.createRenderPass(() -> "PvP-Mod Kamera", c.pic.target.getColorTextureView(), OptionalInt.empty())) { r.setPipeline(COPY); RenderSystem.bindDefaultUniforms(r); r.bindTexture("InSampler", main.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.NEAREST)); r.draw(0, 3); } c.at = Util.getMillis(); c.soft = c.covered = false; shots++; fresh = true; if (c.at - c.kept > 20_000) { c.kept = c.at; net.minecraft.client.Screenshot.takeScreenshot(c.pic.target, i -> { if (data.list.contains(c)) keep(c, i, true); else i.close(); }); }
    }
    static final class Pic extends AbstractTexture {
        final TextureTarget target; final Identifier id; Pic(Identifier id, int w, int h) { this.id = id; target = new TextureTarget("PvP-Mod Kamera", w, h, false); texture = target.getColorTexture(); textureView = target.getColorTextureView(); sampler = RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR); }
        @Override public void close() { texture = null; textureView = null; target.destroyBuffers(); }
    }
    static void draw(GuiGraphics g, Cam c, int x, int y, int w, int h) { g.fill(x, y, x + w, y + h, 0xFF05070A); Tex t = tex(c); if (t != null) g.blit(t.id, x, y, x + w, y + h, 0, 1, t.flip ? 1 : 0, t.flip ? 0 : 1); if (t != null && Config.get().camNight && SoftView.own()) green(g, x, y, w, h); if (t != null) clock(g, x + w, y); }
    /** Grünes Nachtsicht-Bild mit feinen Zeilen wie bei einer echten Nachtkamera. */
    static void green(GuiGraphics g, int x, int y, int w, int h) { g.fill(x, y, x + w, y + h, 0x5018FF48); for (int i = (int) (Util.getMillis() / 120 % 3); i < h; i += 3) g.fill(x, y + i, x + w, y + i + 1, 0x20002000); }
    private static void clock(GuiGraphics g, int x, int y) { var f = Minecraft.getInstance().font; String s = java.time.LocalTime.now().withNano(0).toString(); if (s.length() < 8) s += ":00"; g.drawString(f, s, x - f.width(s) - 4, y + 4, 0xFFFFFFFF, true); }
    static String ago(Cam c) { if (tex(c) == null) return "Noch kein Bild"; long s = (Util.getMillis() - c.at) / 1000; return s < 60 ? "vor " + s + " Sek" : s < 7200 ? "vor " + s / 60 + " Min" : s < 172_800 ? "vor " + s / 3600 + " Std" : "vor " + s / 86_400 + " Tagen"; }
    /** Kleine Kamera in der Welt, damit man sie wiederfindet. Nicht durch Wände. */
    static void world(Minecraft mc) {
        if (looking() || mc.player == null || !allowed()) return; String d = Waypoints.dim(); for (Cam c : list()) { if (!c.dim.equals(d) || c.pos().distanceToSqr(mc.player.getEyePosition()) < 1 || c.pos().distanceToSqr(mc.player.position()) > 1600) continue; Vec3 p = c.pos(), v = Vec3.directionFromRotation(c.pitch, c.yaw); Gizmos.cuboid(AABB.ofSize(p, .3, .3, .3), GizmoStyle.strokeAndFill(Draw.ACCENT, 2, 0xC0181C24)); Gizmos.line(p, p.add(v.scale(.6)), Draw.ACCENT2, 4); }
    }
}
