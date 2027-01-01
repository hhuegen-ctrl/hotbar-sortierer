package de.pvphud;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.phys.*;
import org.joml.Vector3fc;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
/** Bild einer weit entfernten Kamera in der eigenen Welt. Minecraft selbst kann dort nichts zeichnen, deshalb wird es Punkt für Punkt aus den Weltdaten berechnet, im Hintergrund. */
final class SoftView {
    private static final int R = 4, VIEW = 68; private static final TicketType TICKET = new TicketType(160, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
    /** Eine Fläche: Ecke, zwei Kanten, Bildstelle, Farbe. */
    private record Face(float px, float py, float pz, float ax, float ay, float az, float bx, float by, float bz, float nx, float ny, float nz, NativeImage img, int w, int h, float u0, float v0, float ua, float va, float ub, float vb, int tint, float shade, boolean glow) {}
    private record Mat(Face[] faces, int fluid, float height) {} private record Mob(AABB box, int color) {}
    private static final Mat NONE = new Mat(new Face[0], 0, 0); private static final Map<BlockState, Mat> mats = new ConcurrentHashMap<>(); static volatile boolean busy; private static long since; static int made; static volatile int seen; static long ms;
    static boolean own() { Minecraft mc = Minecraft.getInstance(); return mc.getSingleplayerServer() != null; }
    /** Startet ein neues Bild, wenn gerade keins in Arbeit ist. */
    static boolean start(Cams.Cam c, float aspect) {
        Minecraft mc = Minecraft.getInstance(); var sv = mc.getSingleplayerServer(); if (sv == null) return false; if (busy && Util.getMillis() - since < 15_000) return false; busy = true; since = Util.getMillis();
        float yaw = c.yaw + c.dy, pitch = Mth.clamp(c.pitch + c.dp, -90, 90), fov = Cams.zoomed(mc.options.fov().get(), Math.max(1, c.zoom)); Vec3 p = c.pos(); String dim = c.dim;
        sv.execute(() -> { try { ServerLevel lv = null; for (ServerLevel l : sv.getAllLevels()) if (l.dimension().identifier().toString().equals(dim)) lv = l; if (lv == null) { busy = false; return; } Scene s = new Scene(lv, p, mc); if (!s.ready) { busy = false; return; }
            Util.backgroundExecutor().execute(() -> { NativeImage im = null; boolean covered = false; try { long t = Util.getNanos(); covered = s.covered(); if (!covered) im = s.render(yaw, pitch, fov, aspect); ms = (Util.getNanos() - t) / 1_000_000; } catch (RuntimeException e) { mats.clear(); PvpMod.LOG.warn("Kamera-Bild nicht berechnet", e); } NativeImage o = im; boolean cv = covered; mc.execute(() -> { busy = false; c.covered = cv; if (o == null) return; if (!Cams.list().contains(c)) { o.close(); return; } made++; Cams.flat(c, o, true); }); });
        } catch (RuntimeException e) { busy = false; PvpMod.LOG.warn("Kamera-Bild nicht berechnet", e); } }); return true;
    }
    static final class Scene {
        final PalettedContainer<BlockState>[] blocks; final DataLayer[] sky, lamp; final int R, cx, cy, cz, n, dark; final boolean model; private int cut = 100_000; final Vec3 eye; final boolean nether, end, hasSky; final List<Mob> mobs = new ArrayList<>(); boolean ready, night = Config.get().camNight; final Minecraft mc;
        /** Kopiert die Umgebung im Server-Thread, damit beim Rechnen nichts durcheinander kommt. */
        Scene(ServerLevel lv, Vec3 p, Minecraft mc) { this(lv, p, mc, SoftView.R, false); }
        @SuppressWarnings("unchecked") Scene(ServerLevel lv, Vec3 p, Minecraft mc, int radius, boolean model) {
            R = radius; n = R * 2 + 1; this.model = model;
            this.mc = mc; eye = p; cx = Mth.floor(p.x) >> 4; cy = Mth.floor(p.y) >> 4; cz = Mth.floor(p.z) >> 4; var src = lv.getChunkSource(); if (!model) src.addTicketWithRadius(TICKET, new ChunkPos(cx, cz), R + 1); blocks = new PalettedContainer[n * n * n]; sky = new DataLayer[n * n * n]; lamp = new DataLayer[n * n * n]; dark = model ? 0 : lv.getSkyDarken(); nether = lv.dimension() == Level.NETHER; end = lv.dimension() == Level.END; hasSky = lv.dimensionType().hasSkyLight(); int got = 0; var le = lv.getLightEngine();
            for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) { LevelChunk ch = src.getChunkNow(cx + x, cz + z); if (ch == null) continue; got++; for (int y = -R; y <= R; y++) { int i = lv.getSectionIndexFromSectionY(cy + y); int k = at(x + R, y + R, z + R); SectionPos sp = SectionPos.of(cx + x, cy + y, cz + z); var a = le.getLayerListener(LightLayer.SKY).getDataLayerData(sp); var b = le.getLayerListener(LightLayer.BLOCK).getDataLayerData(sp); if (a != null) sky[k] = a.copy(); if (b != null) lamp[k] = b.copy(); if (i < 0 || i >= ch.getSectionsCount()) continue; var s = ch.getSection(i); if (!s.hasOnlyAir()) blocks[k] = s.getStates().copy(); } }
            ready = got >= 25; for (Entity e : lv.getEntities((Entity) null, new AABB(p, p).inflate(56), e -> e instanceof LivingEntity && !e.isInvisible() && !e.isSpectator())) { int c = e instanceof Player ? 0x2BA6A6 : e.getType().getCategory() == MobCategory.MONSTER ? 0x5E8A4A : e.getType().getCategory() == MobCategory.CREATURE ? 0xD9C2A8 : 0x9A6A48; mobs.add(new Mob(e.getBoundingBox(), c)); } seen = mobs.size();
        }
        int at(int x, int y, int z) { return (x * n + y) * n + z; }
        BlockState get(int x, int y, int z) { if (y > cut) return null; int a = (x >> 4) - cx + R, b = (y >> 4) - cy + R, c = (z >> 4) - cz + R; if (a < 0 || b < 0 || c < 0 || a >= n || b >= n || c >= n) return null; var s = blocks[at(a, b, c)]; return s == null ? null : s.get(x & 15, y & 15, z & 15); }
        float light(int x, int y, int z) { int a = (x >> 4) - cx + R, b = (y >> 4) - cy + R, c = (z >> 4) - cz + R, s = hasSky ? 15 : 0, l = 0; if (a >= 0 && b >= 0 && c >= 0 && a < n && b < n && c < n) { int k = at(a, b, c); if (hasSky && sky[k] != null) s = sky[k].get(x & 15, y & 15, z & 15); if (lamp[k] != null) l = lamp[k].get(x & 15, y & 15, z & 15); } float v = Math.max(s - dark, l) / 15f; v = v / (4 - 3 * v); if (model) return .42f + .58f * v; if (night) return .6f + .4f * v; return nether ? .3f + .7f * v : end ? .35f + .65f * v : .08f + .92f * v; }
        boolean covered() { BlockState s = get(Mth.floor(eye.x), Mth.floor(eye.y), Mth.floor(eye.z)); return s != null && s.isSolidRender(); }
        int sky(float dy) { if (nether) return 0x3A0F0C; if (end) return 0x120C1C; float d = 1 - dark / 11f, t = Mth.clamp(dy * 2.2f, 0, 1); int day = mix(0xBCD5FF, 0x79A8FF, t), night = mix(0x0C1224, 0x04060F, t); return mix(night, day, d); }
        NativeImage render(float yaw, float pitch, float fov, float aspect) {
            int w = 360, h = Math.max(120, Math.min(360, Math.round(w / aspect))); NativeImage im = new NativeImage(w, h, false); Vec3 f = Vec3.directionFromRotation(pitch, yaw), r = Vec3.directionFromRotation(0, yaw + 90), u = r.cross(f); double t = Math.tan(Math.toRadians(fov) / 2);
            java.util.stream.IntStream.range(0, h).parallel().forEach(y -> { for (int x = 0; x < w; x++) { double a = ((x + .5) / w * 2 - 1) * t * aspect, b = (1 - (y + .5) / h * 2) * t; Vec3 d = f.add(r.scale(a)).add(u.scale(b)).normalize(); im.setPixel(x, y, 0xFF000000 | ray((float) d.x, (float) d.y, (float) d.z)); } }); return im;
        }
        int low() { int y = cy - R << 4; for (int a = 0; a < n; a++) for (int b = 0; b < n; b++) for (int c = 0; c < n; c++) if (blocks[at(a, b, c)] != null) return (cy - R + lowest() << 4); return y; }
        private int lowest() { for (int b = 0; b < n; b++) for (int a = 0; a < n; a++) for (int c = 0; c < n; c++) if (blocks[at(a, b, c)] != null) return b; return 0; }
        int top() { for (int b = n - 1; b >= 0; b--) for (int a = 0; a < n; a++) for (int c = 0; c < n; c++) if (blocks[at(a, b, c)] != null) return (cy - R + b << 4) + 15; return cy << 4; }
        /** Blick von außen auf den ganzen Ausschnitt. */
        NativeImage model(float yaw, float pitch, float dist, int w, float aspect, int cut) {
            this.cut = cut; int h = Math.max(60, Math.round(w / aspect)); NativeImage im = new NativeImage(w, h, true); Vec3 f = Vec3.directionFromRotation(pitch, yaw), r = Vec3.directionFromRotation(0, yaw + 90), u = r.cross(f), o = new Vec3((cx << 4) + 8, Math.min(eye.y, cut), (cz << 4) + 8).subtract(f.scale(dist)); double t = Math.tan(Math.toRadians(50) / 2), x0 = cx - R << 4, y0 = cy - R + lowest() << 4, z0 = cz - R << 4, x1 = cx + R + 1 << 4, y1 = Math.min(top() + 1, cut + 1), z1 = cz + R + 1 << 4;
            java.util.stream.IntStream.range(0, h).parallel().forEach(y -> { for (int x = 0; x < w; x++) { double a = ((x + .5) / w * 2 - 1) * t * aspect, b = (1 - (y + .5) / h * 2) * t; Vec3 d = f.add(r.scale(a)).add(u.scale(b)).normalize(); double in = 0, out = 1e9; double[] p = {o.x, o.y, o.z}, q = {d.x, d.y, d.z}, lo = {x0, y0, z0}, hi = {x1, y1, z1}; for (int k = 0; k < 3; k++) { if (Math.abs(q[k]) < 1e-9) { if (p[k] < lo[k] || p[k] > hi[k]) out = -1; continue; } double m = (lo[k] - p[k]) / q[k], n = (hi[k] - p[k]) / q[k]; in = Math.max(in, Math.min(m, n)); out = Math.min(out, Math.max(m, n)); } if (in >= out) continue; int c = ray((float) d.x, (float) d.y, (float) d.z, o.x + d.x * (in + 1e-4), o.y + d.y * (in + 1e-4), o.z + d.z * (in + 1e-4), out - in); if (c != -1) im.setPixel(x, y, 0xFF000000 | c); } }); return im;
        }
        int ray(float dx, float dy, float dz) { return ray(dx, dy, dz, eye.x, eye.y, eye.z, VIEW); }
        int ray(float dx, float dy, float dz, double ox, double oy, double oz, double VIEW) {
            Vec3 eye = new Vec3(ox, oy, oz); int x = Mth.floor(ox), y = Mth.floor(oy), z = Mth.floor(oz), sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1; double tx = Math.abs(1 / dx), ty = Math.abs(1 / dy), tz = Math.abs(1 / dz), nx = (dx > 0 ? x + 1 - ox : ox - x) * tx, ny = (dy > 0 ? y + 1 - oy : oy - y) * ty, nz = (dz > 0 ? z + 1 - oz : oz - z) * tz, t = 0;
            // Nächstes Tier, Monster oder Spieler auf dem Strahl
            double mt = 1e9; int mc = 0; for (Mob m : mobs) { var hit = m.box.clip(eye, new Vec3(ox + dx * VIEW, oy + dy * VIEW, oz + dz * VIEW)); if (hit.isEmpty()) continue; Vec3 q = hit.get(); double d = q.distanceTo(eye); if (d >= mt) continue; mt = d; float rel = (float) ((q.y - m.box.minY) / (m.box.maxY - m.box.minY)), sh = q.y > m.box.maxY - .01 ? 1 : Math.abs(q.x - m.box.minX) < .01 || Math.abs(q.x - m.box.maxX) < .01 ? .65f : .82f; mc = dim(rel > .76f ? mix(m.color, 0xFFFFFF, .22f) : rel > .36f ? m.color : mix(m.color, 0, .35f), sh * light(Mth.floor(q.x), Mth.floor(q.y), Mth.floor(q.z))); }
            int acc = 0; float left = 1; boolean water = false; int skyc = model ? 0x1B2230 : sky(dy);
            while (t < VIEW) {
                BlockState s = get(x, y, z); if (s != null && !s.isAir()) { Mat m = mats.computeIfAbsent(s, k -> build(k, this.mc)); double te = Math.min(nx, Math.min(ny, nz));
                    Face best = null; float bt = (float) Math.min(te + .01, mt); int bc = 0; float lx = (float) (ox - x), ly = (float) (oy - y), lz = (float) (oz - z); for (Face q : m.faces) { float dn = dx * q.nx + dy * q.ny + dz * q.nz; if (Math.abs(dn) < 1e-6f) continue; float k = ((q.px - lx) * q.nx + (q.py - ly) * q.ny + (q.pz - lz) * q.nz) / dn; if (k < t - .01 || k > bt + 1e-4f) continue; float hx = lx + dx * k - q.px, hy = ly + dy * k - q.py, hz = lz + dz * k - q.pz, a = (hx * q.ax + hy * q.ay + hz * q.az) / (q.ax * q.ax + q.ay * q.ay + q.az * q.az), b = (hx * q.bx + hy * q.by + hz * q.bz) / (q.bx * q.bx + q.by * q.by + q.bz * q.bz); if (a < -1e-4f || b < -1e-4f || a > 1.0001f || b > 1.0001f) continue; int pu = Mth.clamp((int) ((q.u0 + a * q.ua + b * q.ub) * q.w), 0, q.w - 1), pv = Mth.clamp((int) ((q.v0 + a * q.va + b * q.vb) * q.h), 0, q.h - 1), c = q.img.getPixel(pu, pv); if (c >>> 24 < 100) continue; if (q.tint >= 0) c = mul(c, q.tint); best = q; bt = k; bc = c; }
                    if (m.fluid != 0) { double ft = -1; if (t == 0 || ly + dy * t <= m.height) ft = t; else if (dy < 0) { double k = (m.height - ly) / dy; if (k <= te) ft = k; } if (ft >= 0 && ft < bt && ft < mt) { float l = light(x, y + 1, z); if (m.fluid == 2) return blend(acc, left, fog(0xE0661A, skyc, ft)); if (!water) { water = true; acc = add(acc, dim(0x3455C8, l), left * .6f); left *= .4f; } } }
                    if (best != null) { boolean out = dx * best.nx + dy * best.ny + dz * best.nz > 0; int fx = Math.round(out ? -best.nx : best.nx), fy = Math.round(out ? -best.ny : best.ny), fz = Math.round(out ? -best.nz : best.nz); boolean full = s.isSolidRender(); float l = best.glow ? 1 : Math.max(light(x, y, z), full ? light(x + fx, y + fy, z + fz) : 0); if (s.getLightEmission() > 7) l = Math.max(l, .9f); if (full && l < .1f) l = light(x, y + 1, z); return blend(acc, left, fog(dim(bc, l * best.shade), skyc, bt)); } }
                double e = Math.min(nx, Math.min(ny, nz)); if (mt <= e) return blend(acc, left, fog(mc, skyc, mt)); t = e; if (nx <= ny && nx <= nz) { x += sx; nx += tx; } else if (ny <= nz) { y += sy; ny += ty; } else { z += sz; nz += tz; }
            }
            return model && left >= 1 ? -1 : blend(acc, left, skyc);
        }
        int fog(int c, int s, double t) { if (model) return c & 0xFFFFFF; float f = (float) Mth.clamp((t - VIEW * .6) / (VIEW * .4), 0, 1); return mix(c & 0xFFFFFF, s, f * f); }
    }
    private static int mix(int a, int b, float t) { return Draw.mix(a & 0xFFFFFF, b & 0xFFFFFF, Mth.clamp(t, 0, 1)) & 0xFFFFFF; } private static int dim(int c, float f) { return mix(0, c, f); } private static int mul(int a, int b) { return a & 0xFF000000 | (a >> 16 & 255) * (b >> 16 & 255) / 255 << 16 | (a >> 8 & 255) * (b >> 8 & 255) / 255 << 8 | (a & 255) * (b & 255) / 255; }
    private static int add(int acc, int c, float k) { int r = 0; for (int s = 0; s < 24; s += 8) r |= Math.min(255, (acc >> s & 255) + Math.round((c >> s & 255) * k)) << s; return r; } private static int blend(int acc, float left, int c) { return left >= 1 ? c & 0xFFFFFF : add(acc, c, left); }
    private static Mat build(BlockState s, Minecraft mc) {
        var fl = s.getFluidState(); int fluid = fl.is(net.minecraft.tags.FluidTags.WATER) ? 1 : fl.is(net.minecraft.tags.FluidTags.LAVA) ? 2 : 0; List<Face> l = new ArrayList<>(); var sh = mc.getBlockRenderer().getBlockModelShaper();
        if (s.getRenderShape() == RenderShape.MODEL) for (var part : sh.getBlockModel(s).collectParts(RandomSource.create(42))) { for (Direction d : Direction.values()) for (BakedQuad q : part.getQuads(d)) l.add(0, face(q, s, mc)); for (BakedQuad q : part.getQuads(null)) l.add(0, face(q, s, mc)); }
        // Kisten, Schilder, Betten haben kein Block-Bild: einfacher Kasten in der passenden Farbe
        if (l.isEmpty() && fluid == 0) { var sp = sh.getParticleIcon(s); var shape = s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); if (!shape.isEmpty()) for (AABB b : shape.toAabbs()) for (Direction d : Direction.values()) l.add(box(b, d, sp)); }
        return l.isEmpty() && fluid == 0 ? NONE : new Mat(l.toArray(new Face[0]), fluid, fluid == 0 ? 0 : fl.getOwnHeight());
    }
    private static float shade(Direction d) { return switch (d) { case UP -> 1; case DOWN -> .5f; case NORTH, SOUTH -> .8f; default -> .6f; }; }
    private static Face face(BakedQuad q, BlockState s, Minecraft mc) {
        Vector3fc a = q.position(0), b = q.position(1), c = q.position(3); var sp = q.sprite(); float ax = b.x() - a.x(), ay = b.y() - a.y(), az = b.z() - a.z(), bx = c.x() - a.x(), by = c.y() - a.y(), bz = c.z() - a.z(); float[] u = new float[3], v = new float[3]; int[] k = {0, 1, 3}; for (int i = 0; i < 3; i++) { long p = q.packedUV(k[i]); u[i] = (UVPair.unpackU(p) - sp.getU0()) / (sp.getU1() - sp.getU0()); v[i] = (UVPair.unpackV(p) - sp.getV0()) / (sp.getV1() - sp.getV0()); }
        int tint = q.isTinted() ? mc.getBlockColors().getColor(s, null, null, q.tintIndex()) & 0xFFFFFF : -1; if (tint == (GrassColor.getDefaultColor() & 0xFFFFFF)) tint = 0x91BD59; else if (tint == (FoliageColor.FOLIAGE_DEFAULT & 0xFFFFFF)) tint = 0x77AB2F; return make(a.x(), a.y(), a.z(), ax, ay, az, bx, by, bz, sp, u[0], v[0], u[1] - u[0], v[1] - v[0], u[2] - u[0], v[2] - v[0], tint, q.shade() ? shade(q.direction()) : 1, q.lightEmission() > 7);
    }
    private static Face make(float px, float py, float pz, float ax, float ay, float az, float bx, float by, float bz, TextureAtlasSprite sp, float u, float v, float ua, float va, float ub, float vb, int tint, float shade, boolean glow) { float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, n = Math.max(1e-6f, (float) Math.sqrt(nx * nx + ny * ny + nz * nz)); var c = sp.contents(); return new Face(px, py, pz, ax, ay, az, bx, by, bz, nx / n, ny / n, nz / n, c.originalImage, c.width(), c.height(), u, v, ua, va, ub, vb, tint, shade, glow); }
    private static Face box(AABB b, Direction d, TextureAtlasSprite sp) { float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ, x = (float) b.getXsize(), y = (float) b.getYsize(), z = (float) b.getZsize(); return switch (d.getAxis()) { case X -> make(d == Direction.WEST ? x0 : x0 + x, y0, z0, 0, 0, z, 0, y, 0, sp, 0, 1, z, 0, 0, -y, -1, shade(d), false); case Y -> make(x0, d == Direction.DOWN ? y0 : y0 + y, z0, x, 0, 0, 0, 0, z, sp, 0, 0, x, 0, 0, z, -1, shade(d), false); default -> make(x0, y0, d == Direction.NORTH ? z0 : z0 + z, x, 0, 0, 0, y, 0, sp, 0, 1, x, 0, 0, -y, -1, shade(d), false); }; }
    static void reset() { mats.clear(); }
}
