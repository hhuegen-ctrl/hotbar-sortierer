package de.pvphud;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.*;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import com.mojang.math.Axis;
import java.util.*;
/** Hüte, Flügel, Heiligenschein, Fußspuren, Tänze und Namen in Farbe. Sehen nur man selbst und Freunde mit der Mod. */
public final class Deco {
    static final String[] HAT = {"Kein Hut", "Zylinder", "Krone", "Weihnachtsmütze", "Hexenhut", "Hasenohren", "Kappe", "Wikinger-Helm", "Diamant-Krone"}, WING = {"Keine Flügel", "Engel", "Drache", "Fee"}, HALO = {"Kein Schein", "Gold", "Regenbogen"}, STEP = {"Keine Spuren", "Weiß", "Im Design", "Regenbogen"}, TRAIL = {"Keine Partikel", "Herzen", "Flammen", "Noten", "Blaues Feuer", "Kirschblüten", "Sterne"}, BADGE = {"Kein Zeichen", "★", "♥", "⚔", "☠", "♛", "✔", "⚡"}, CAPE = {"Ruhig", "Wellen", "Funkeln", "Regenbogen"}, DANCE = {"Winken", "Disco", "Roboter", "Hüpfen", "Welle", "Jubeln", "Verschränkt", "Sitzen", "Held", "Salutieren"};
    static final int[] NAME = {-1, 0xFF5A5A, 0xFF9F43, 0xFFE04D, 0x5CE06A, 0x3DE0FF, 0x5C8DF6, 0xB46BFF, 0xFF6BD0, -2};
    /** Was jemand trägt. */
    public static class Set { int hat, wings, halo, steps, trail, name, badge, cape; boolean none() { return hat + wings + halo + steps + trail + name + badge + cape == 0; }
        String pack() { return hat + "," + wings + "," + halo + "," + steps + "," + trail + "," + name + "," + badge + "," + cape; }
        static Set of(String s) { if (s == null || !s.matches("\\d{1,2}(,\\d{1,2}){7}")) return null; int[] v = Arrays.stream(s.split(",")).mapToInt(Integer::parseInt).toArray(); Set d = new Set(); d.hat = v[0]; d.wings = v[1]; d.halo = v[2]; d.steps = v[3]; d.trail = v[4]; d.name = v[5]; d.badge = v[6]; d.cape = v[7]; return d.ok() ? d : null; }
        boolean ok() { return in(hat, HAT.length) && in(wings, WING.length) && in(halo, HALO.length) && in(steps, STEP.length) && in(trail, TRAIL.length) && in(name, NAME.length) && in(badge, BADGE.length) && in(cape, CAPE.length); } private static boolean in(int i, int n) { return i >= 0 && i < n; } }
    private static final Map<String, Set> worn = new HashMap<>(); private static final Map<String, long[]> dance = new HashMap<>(); private static final Map<String, String> sent = new HashMap<>(); private static long lastSend; private static int tick; private static String mine = "";
    static Set me() { Config c = Config.get(); if (c.deco == null || !c.deco.ok()) c.deco = new Set(); if (c.deco.hat == 8 && !c.secret) c.deco.hat = 0; return c.deco; }
    private static String key(String n) { return n.toLowerCase(Locale.ROOT); } private static String self() { return key(Minecraft.getInstance().getUser().getName()); }
    static Set of(Entity e) { if (!(e instanceof Player p)) return null; if (p == Minecraft.getInstance().player) return me(); String n = key(p.getGameProfile().name()); if (n.equals("pvpmod_probe")) return me(); return Config.get().friendDeco ? worn.get(n) : null; }
    static Set friend(String name) { return worn.get(key(name)); } static void forget(String name) { worn.remove(key(name)); dance.remove(key(name)); }
    // ---- Zeichnen ----
    private static final Identifier WHITE = PvpMod.id("deko/weiss"); private static boolean ready;
    private static void texture() { if (ready) return; ready = true; var i = new com.mojang.blaze3d.platform.NativeImage(4, 4, false); for (int k = 0; k < 16; k++) i.setPixel(k % 4, k / 4, 0xFFFFFFFF); Minecraft.getInstance().getTextureManager().register(WHITE, new net.minecraft.client.renderer.texture.DynamicTexture(() -> "PvP-Mod Deko", i)); }
    static void init() { net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((t, r, h, c) -> { if (r instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> a) { @SuppressWarnings({"unchecked", "rawtypes"}) RenderLayer<AvatarRenderState, PlayerModel> l = new Layer((RenderLayerParent) a); h.register(l); } }); }
    static class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> p) { super(p); }
        @Override public void submit(PoseStack p, SubmitNodeCollector c, int light, AvatarRenderState s, float yaw, float pitch) {
            var mc = Minecraft.getInstance(); if (mc.level == null || s.isInvisible || s.isSpectator) return; Entity e = s.id == -77 ? mc.player : mc.level.getEntity(s.id); Set d = of(e); if (d == null) return; texture(); PlayerModel m = getParentModel(); float t = Util.getMillis() % 1_000_000 / 1000f;
            if (d.hat > 0 || d.halo > 0) { p.pushPose(); m.root().translateAndRotate(p); m.head.translateAndRotate(p); if (d.hat > 0) draw(p, c, light, hat(d.hat)); if (d.halo > 0) { p.translate(0, -.72f - .03f * Mth.sin(t * 2), 0); p.mulPose(Axis.YP.rotation(t)); draw(p, c, 15728880, halo(d.halo, t)); } p.popPose(); }
            if (d.wings > 0 && !s.isFallFlying) { float f = s.walkAnimationSpeed > .6f ? 9 : 3.2f, a = .55f + .3f * Mth.sin(t * f); for (int q = -1; q <= 1; q += 2) { p.pushPose(); m.root().translateAndRotate(p); m.body.translateAndRotate(p); p.translate(q * .09f, .12f, .15f); p.mulPose(Axis.YP.rotation(q * a)); draw(p, c, d.wings == 3 ? 15728880 : light, wing(d.wings, q)); p.popPose(); } }
        }
    }
    /** x, y, z, Breite, Höhe, Tiefe in Pixeln, Farbe. */
    private record B(float x, float y, float z, float w, float h, float d, int c) {}
    private static void draw(PoseStack p, SubmitNodeCollector c, int light, List<B> l) { c.submitCustomGeometry(p, RenderTypes.entityCutoutNoCull(WHITE), (o, v) -> { for (B b : l) box(o, v, light, b); }); }
    private static void box(PoseStack.Pose o, VertexConsumer v, int l, B b) { float a = b.x / 16, e = b.y / 16, f = b.z / 16, x = a + b.w / 16, y = e + b.h / 16, z = f + b.d / 16; quad(o, v, l, b.c, 0, 0, -1, a, e, f, x, e, f, x, y, f, a, y, f); quad(o, v, l, b.c, 0, 0, 1, x, e, z, a, e, z, a, y, z, x, y, z); quad(o, v, l, b.c, -1, 0, 0, a, e, z, a, e, f, a, y, f, a, y, z); quad(o, v, l, b.c, 1, 0, 0, x, e, f, x, e, z, x, y, z, x, y, f); quad(o, v, l, b.c, 0, -1, 0, a, e, z, x, e, z, x, e, f, a, e, f); quad(o, v, l, b.c, 0, 1, 0, a, y, f, x, y, f, x, y, z, a, y, z); }
    private static void quad(PoseStack.Pose o, VertexConsumer v, int l, int c, float nx, float ny, float nz, float... q) { for (int i = 0; i < 4; i++) v.addVertex(o, q[i * 3], q[i * 3 + 1], q[i * 3 + 2]).setColor(0xFF000000 | c).setUv(i == 1 || i == 2 ? 1 : 0, i > 1 ? 1 : 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(o, nx, ny, nz); }
    static List<B> hat(int k) {
        List<B> l = new ArrayList<>(); switch (k) {
            case 1 -> { l.add(new B(-6, -9, -6, 12, 1, 12, 0x15181D)); l.add(new B(-4, -17, -4, 8, 8, 8, 0x1E222A)); l.add(new B(-4.2f, -11, -4.2f, 8.4f, 1.6f, 8.4f, 0xC0303A)); }
            case 2, 8 -> { int a = k == 2 ? 0xFFC93C : 0x5FE8F0, b = k == 2 ? 0xE03A4A : 0xFFFFFF; for (int i = 0; i < 4; i++) { boolean x = i < 2; float s = i % 2 == 0 ? -4.8f : 4; l.add(x ? new B(-4.8f, -10, s, 9.6f, 2.5f, .8f, a) : new B(s, -10, -4.8f, .8f, 2.5f, 9.6f, a)); } for (int i = 0; i < 8; i++) { double w = i * Math.PI / 4; float x = (float) Mth.clamp(Math.cos(w) * 6, -4.4, 4.4), z = (float) Mth.clamp(Math.sin(w) * 6, -4.4, 4.4); l.add(new B(x - .7f, -12.5f, z - .7f, 1.4f, 2.6f, 1.4f, i % 2 == 0 ? a : b)); } }
            case 3 -> { l.add(new B(-4.8f, -10, -4.8f, 9.6f, 2, 9.6f, 0xF4F6FA)); l.add(new B(-4, -13, -4, 8, 3, 8, 0xD3222E)); l.add(new B(-2.5f, -15.5f, -2, 6, 2.5f, 5, 0xC81E2A)); l.add(new B(1, -16.5f, -1, 4.5f, 2, 3, 0xBD1A26)); l.add(new B(4.5f, -15.5f, -1.2f, 2.8f, 2.8f, 2.8f, 0xFFFFFF)); }
            case 4 -> { l.add(new B(-7, -9, -7, 14, 1, 14, 0x2A1838)); l.add(new B(-4, -12, -4, 8, 3, 8, 0x341E46)); l.add(new B(-4.2f, -10, -4.2f, 8.4f, 1, 8.4f, 0xFF8A1F)); l.add(new B(-2.8f, -15, -2.4f, 5.6f, 3, 5.6f, 0x3A214E)); l.add(new B(-1.6f, -18, -.6f, 3.2f, 3, 3.2f, 0x402556)); l.add(new B(-.8f, -19.6f, 1, 1.8f, 1.8f, 1.8f, 0x46295E)); }
            case 5 -> { for (int q = -1; q <= 1; q += 2) { l.add(new B(q * 2.4f - 1.2f, -16, -1, 2.4f, 8, 1.4f, 0xF2EDEA)); l.add(new B(q * 2.4f - .6f, -15, -1.3f, 1.2f, 6, .4f, 0xFFB3C7)); } }
            case 6 -> { l.add(new B(-4.5f, -10.5f, -4.5f, 9, 3.5f, 9, 0x2F6BFF)); l.add(new B(-4, -8, -8.5f, 8, 1, 4.2f, 0x2458D8)); l.add(new B(-.7f, -11.1f, -.7f, 1.4f, .8f, 1.4f, 0xFFFFFF)); l.add(new B(-1.6f, -10, -4.8f, 3.2f, 2, .4f, 0xFFFFFF)); }
            case 7 -> { l.add(new B(-4.6f, -10.5f, -4.6f, 9.2f, 4.5f, 9.2f, 0x8A919E)); l.add(new B(-4.9f, -7, -4.9f, 9.8f, 1.2f, 9.8f, 0xC79A3A)); l.add(new B(-.7f, -11, -5, 1.4f, 5, 10, 0xC79A3A)); for (int q = -1; q <= 1; q += 2) { l.add(new B(q > 0 ? 4.6f : -7.6f, -9.5f, -1.2f, 3, 2.4f, 2.4f, 0xF0E6D2)); l.add(new B(q > 0 ? 6.4f : -8.2f, -12.5f, -.9f, 1.8f, 4, 1.8f, 0xE6D9BF)); l.add(new B(q > 0 ? 6.8f : -8f, -14.5f, -.6f, 1.2f, 2.2f, 1.2f, 0xD9C9A8)); } }
            default -> {} } return l;
    }
    static List<B> halo(int k, float t) { List<B> l = new ArrayList<>(); for (int i = 0; i < 20; i++) { double w = i * Math.PI / 10; l.add(new B((float) Math.cos(w) * 5 - .9f, -.5f, (float) Math.sin(w) * 5 - .9f, 1.8f, 1, 1.8f, k == 1 ? i % 2 == 0 ? 0xFFE27A : 0xFFD23C : Mth.hsvToRgb((i / 20f + t * .2f) % 1, .7f, 1) & 0xFFFFFF)); } return l; }
    /** Ein Flügel, q = -1 links, 1 rechts. */
    static List<B> wing(int k, int q) { List<B> l = new ArrayList<>(); int n = k == 1 ? 7 : k == 2 ? 6 : 5; for (int i = 0; i < n; i++) { float x = i * 2.1f, top = k == 1 ? -4 - i * 1.1f + (i > 4 ? (i - 4) * 1.6f : 0) : k == 2 ? -5 - i * .9f : -6 - 3 * Mth.sin(i / 4f * Mth.PI), h = k == 1 ? 13 - i * .9f : k == 2 ? 11 - i * 1.5f + (i % 2 == 0 ? 2.5f : 0) : 9 + 5 * Mth.sin(i / 4f * Mth.PI); int c = k == 1 ? Draw.mix(0xFFFFFF, 0xCFDCF2, i / 6f) : k == 2 ? Draw.mix(0x3A1028, 0x8E2140, i / 5f) : Draw.mix(Draw.ACCENT & 0xFFFFFF, Draw.ACCENT2 & 0xFFFFFF, i / 4f); l.add(new B(q > 0 ? x : -x - 2.1f, top, 0, 2.1f, h, k == 3 ? .25f : .7f, c & 0xFFFFFF)); if (k == 2) l.add(new B(q > 0 ? x : -x - 2.1f, top - .8f, -.2f, 2.1f, 1, 1.2f, 0x1A0A12)); } return l; }
    // ---- Name ----
    public static Component name(Entity e, Component c) { if (c == null || !(e instanceof Player p) || p == Minecraft.getInstance().player && false) return c; Set d = of(e); if (d == null || d.name == 0 && d.badge == 0) return c; MutableComponent n = d.name == 0 ? c.copy() : paint(c.getString(), d.name); return d.badge == 0 ? n : Component.literal(BADGE[d.badge] + " ").withColor(d.name == 0 ? 0xFFD54F : tone(d.name, 0)).append(n); }
    private static int tone(int k, int i) { return NAME[k] == -2 ? Mth.hsvToRgb((i * .07f + Util.getMillis() % 4000 / 4000f) % 1, .6f, 1) & 0xFFFFFF : NAME[k]; }
    static MutableComponent paint(String s, int k) { if (NAME[k] != -2) return Component.literal(s).withColor(NAME[k]); MutableComponent r = Component.empty(); for (int i = 0; i < s.length(); i++) r.append(Component.literal(s.substring(i, i + 1)).withColor(tone(k, i))); return r; }
    // ---- Tanzen und Posen ----
    private static CameraType before;
    static void start(int k) { var mc = Minecraft.getInstance(); if (mc.player == null) return; dance.put(self(), new long[]{k, Util.getMillis()}); if (before == null) before = mc.options.getCameraType(); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); tell(k + 1); }
    static void stop() { var mc = Minecraft.getInstance(); if (dance.remove(self()) == null) return; if (before != null) { mc.options.setCameraType(before); before = null; } tell(0); }
    static boolean dancing() { return dance.containsKey(self()); }
    private static void tell(int k) { for (var f : Friends.data().list) if (Friends.state(f) != null) { FriendEvent e = new FriendEvent(); e.k = "tanz"; e.x = k; Friends.event(f.code, e); } }
    /** Nach der normalen Bewegung: Arme, Beine und Kopf in die Pose bringen. */
    public static void pose(PlayerModel m, AvatarRenderState s) {
        if (dance.isEmpty()) return; var mc = Minecraft.getInstance(); Entity e = mc.level == null ? null : mc.level.getEntity(s.id); if (!(e instanceof Player p)) return; long[] d = dance.get(key(p.getGameProfile().name())); if (d == null) return; float t = (Util.getMillis() - d[1]) / 1000f, b = t * 6.5f, pi = Mth.PI; var ra = m.rightArm; var la = m.leftArm; var rl = m.rightLeg; var ll = m.leftLeg;
        switch ((int) d[0]) {
            case 0 -> { ra.zRot = 2.5f + .35f * Mth.sin(b * 1.4f); ra.xRot = 0; la.xRot = la.zRot = 0; }
            case 1 -> { boolean r = (int) (t * 2) % 2 == 0; ra.zRot = r ? 2.4f : .5f; ra.xRot = r ? 0 : -.6f; la.zRot = r ? -.5f : -2.4f; la.xRot = r ? -.6f : 0; m.body.zRot = .08f * Mth.sin(b); rl.zRot = .15f; ll.zRot = -.15f; rl.xRot = .25f * Mth.sin(b); ll.xRot = -.25f * Mth.sin(b); m.head.zRot = .15f * Mth.sin(b); }
            case 2 -> { int q = (int) (t * 2.5f) % 4; ra.xRot = q < 2 ? -pi / 2 : 0; ra.zRot = q % 2 == 0 ? 0 : 1.2f; la.xRot = q < 2 ? 0 : -pi / 2; la.zRot = q % 2 == 0 ? -1.2f : 0; m.head.yRot = (q - 1.5f) * .4f; }
            case 3 -> { float h = Math.abs(Mth.sin(b)); ra.zRot = .4f + 2 * h; la.zRot = -.4f - 2 * h; ra.xRot = la.xRot = 0; rl.zRot = .35f * h; ll.zRot = -.35f * h; rl.xRot = ll.xRot = 0; }
            case 4 -> { ra.zRot = pi / 2 + .5f * Mth.sin(b); la.zRot = -pi / 2 + .5f * Mth.sin(b + 1.4f); ra.xRot = la.xRot = 0; m.head.zRot = .2f * Mth.sin(b + .7f); }
            case 5 -> { ra.zRot = 2.6f; la.zRot = -2.6f; ra.xRot = la.xRot = 0; }
            case 6 -> { ra.xRot = -1.25f; ra.yRot = -.75f; ra.zRot = 0; la.xRot = -1.05f; la.yRot = .75f; la.zRot = 0; }
            case 7 -> { rl.xRot = ll.xRot = -1.45f; rl.yRot = .3f; ll.yRot = -.3f; ra.xRot = la.xRot = -.55f; }
            case 8 -> { ra.zRot = .75f; la.zRot = -.75f; ra.xRot = la.xRot = .25f; ra.yRot = la.yRot = 0; rl.zRot = .12f; ll.zRot = -.12f; m.head.xRot = -.25f; }
            default -> { ra.xRot = -2.2f; ra.yRot = -.55f; ra.zRot = .35f; la.xRot = la.zRot = 0; rl.xRot = ll.xRot = 0; }
        }
    }
    /** Figur auf dem Startbildschirm: winkt alle paar Sekunden. */
    static void wave(PlayerModel m) { float t = Util.getMillis() % 9000 / 1000f; boolean on = t < 2.4f && Config.get().anim; float k = on ? Mth.sin(t / 2.4f * Mth.PI) : 0; m.rightArm.zRot = k * (2.5f + .35f * Mth.sin(t * 11)); m.leftArm.zRot = -.03f; m.rightArm.xRot = 0; m.head.zRot = .08f * k; }
    // ---- Spuren, Partikel und Freunde ----
    private static final Map<UUID, double[]> walk = new HashMap<>();
    static void tick(Minecraft mc) {
        if (mc.player == null) { if (!dance.isEmpty()) { dance.clear(); if (before != null) { mc.options.setCameraType(before); before = null; } } walk.clear(); return; } tick++; var o = mc.options; long[] d = dance.get(self());
        if (d != null && (mc.player.hurtTime > 0 || Util.getMillis() - d[1] > (d[0] < 5 ? 15_000 : 60_000) || Util.getMillis() - d[1] > 400 && mc.screen == null && (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown() || o.keyAttack.isDown()))) stop(); dance.entrySet().removeIf(e -> !e.getKey().equals(self()) && Util.getMillis() - e.getValue()[1] > 60_000);
        for (var p : mc.level.players()) { Set q = of(p); if (q == null || q.steps == 0 && q.trail == 0 || p.isInvisible() || p.isSpectator()) continue; if (p == mc.player && o.getCameraType().isFirstPerson() && q.trail > 0 && q.steps == 0 && tick % 3 != 0) continue; double[] w = walk.computeIfAbsent(p.getUUID(), k -> new double[]{p.getX(), p.getZ(), 0}); double dx = p.getX() - w[0], dz = p.getZ() - w[1], n = Math.hypot(dx, dz); if (n > 5) { w[0] = p.getX(); w[1] = p.getZ(); continue; } if (n < .75) continue; w[0] = p.getX(); w[1] = p.getZ(); w[2]++;
            if (q.steps > 0 && p.onGround()) { int c = q.steps == 1 ? 0xFFFFFF : q.steps == 2 ? ((int) w[2] % 2 == 0 ? Draw.ACCENT : Draw.ACCENT2) & 0xFFFFFF : Mth.hsvToRgb((float) (w[2] * .09 % 1), .7f, 1) & 0xFFFFFF; double sx = -dz / n * .16 * ((int) w[2] % 2 == 0 ? 1 : -1), sz = dx / n * .16 * ((int) w[2] % 2 == 0 ? 1 : -1); for (int i = 0; i < 4; i++) mc.level.addParticle(new DustParticleOptions(c, .7f), p.getX() + sx + dx / n * (i - 1.5) * .07, p.getY() + .03, p.getZ() + sz + dz / n * (i - 1.5) * .07, 0, 0, 0); }
            if (q.trail > 0) { ParticleOptions x = switch (q.trail) { case 1 -> ParticleTypes.HEART; case 2 -> ParticleTypes.FLAME; case 3 -> ParticleTypes.NOTE; case 4 -> ParticleTypes.SOUL_FIRE_FLAME; case 5 -> ParticleTypes.CHERRY_LEAVES; default -> ParticleTypes.END_ROD; }; var r = mc.level.random; mc.level.addParticle(x, p.getX() - dx * .8 + (r.nextDouble() - .5) * .4, p.getY() + .2 + r.nextDouble() * .7, p.getZ() - dz * .8 + (r.nextDouble() - .5) * .4, q.trail == 3 ? r.nextDouble() : 0, .01, 0); } }
        if (tick % 20 != 0 || !Friends.connected()) return; long now = System.currentTimeMillis(); String s = me().pack(); if (!s.equals(mine)) { mine = s; lastSend = now; return; } if (now - lastSend < 2500) return; for (var f : Friends.data().list) { if (Friends.state(f) == null) { sent.remove(f.code); continue; } String x = sent.get(f.code); if (s.equals(x) || x == null && me().none()) continue; sent.put(f.code, s); FriendEvent e = new FriendEvent(); e.k = "deko"; e.data = s; Friends.event(f.code, e); lastSend = now; }
    }
    static void receive(Friends.Friend f, FriendEvent e) { if (f.name.isEmpty()) return; String n = key(f.name); if (n.equals(self())) return; if (e.k.equals("deko")) { Set d = Set.of(e.data); if (d != null) worn.put(n, d); return; } if (e.x <= 0) dance.remove(n); else dance.put(n, new long[]{e.x - 1, Util.getMillis()}); }
}
