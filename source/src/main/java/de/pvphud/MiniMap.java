package de.pvphud;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import java.util.Arrays;
/** Kleine Karte der Oberfläche. Zeigt absichtlich keine Spieler, keine Tiere und keine Höhlen, so wie es DonutSMP erlaubt. */
final class MiniMap {
    static final int N = 256, SIZE = 84; static final int[] ZOOM = {32, 48, 64, 96}; private static final Identifier ID = PvpMod.id("karte"); private static Tex tex; private static Object level; private static final long[] own = new long[N * N]; private static final short[] high = new short[N * N]; private static int roll, close; private static boolean dirty; static int painted;
    private static final class Tex extends DynamicTexture { Tex() { super("PvP-Mod Karte", N, N, true); sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.NEAREST, FilterMode.NEAREST, false); } }
    private static int at(int x, int z) { return (z & N - 1) * N + (x & N - 1); } private static long key(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }
    static int color(int x, int z) { return own[at(x, z)] == key(x, z) && tex != null ? tex.getPixels().getPixel(x & N - 1, z & N - 1) : 0; }
    static void tick(Minecraft mc) {
        if (!Config.get().map || mc.level == null || mc.player == null) { if (mc.level == null && tex != null) { mc.getTextureManager().release(ID); tex = null; level = null; } return; } if (mc.level.dimensionType().hasCeiling()) return;
        if (tex == null) { tex = new Tex(); mc.getTextureManager().register(ID, tex); level = null; } if (level != mc.level) { level = mc.level; Arrays.fill(own, Long.MIN_VALUE); tex.getPixels().fillRect(0, 0, N, N, 0); dirty = true; }
        int px = mc.player.getBlockX(), pz = mc.player.getBlockZ(), r = Math.min(127, ZOOM[Config.get().mapZoom] * 3 / 2 + 4), left = 5000;
        // Zuerst alles Neue von innen nach außen, danach reihum auffrischen
        for (int k = 0; k <= r && left > 0; k += 1) for (int i = -k; i <= k && left > 0; i++) { left -= need(px + i, pz - k) + need(px + i, pz + k) + need(px - k, pz + i) + need(px + k, pz + i); }
        for (int i = 0; i < 350; i++) { close = (close + 1) % 2401; paint(px - 24 + close % 49, pz - 24 + close / 49); } int d = 2 * r + 1; for (int i = 0; i < 400; i++) { roll = (roll + 1) % (d * d); paint(px - r + roll % d, pz - r + roll / d); } if (dirty) { tex.upload(); dirty = false; }
    }
    private static int need(int x, int z) { if (own[at(x, z)] == key(x, z)) return 0; paint(x, z); return 1; }
    private static void paint(int x, int z) {
        int i = at(x, z); var lv = Minecraft.getInstance().level; LevelChunk c = (LevelChunk) lv.getChunkSource().getChunk(x >> 4, z >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false); var im = tex.getPixels(); if (c == null) { if (own[i] != key(x, z) && own[i] != Long.MIN_VALUE) { own[i] = Long.MIN_VALUE; im.setPixel(x & N - 1, z & N - 1, 0); dirty = true; } return; }
        int y = c.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z); var s = c.getBlockState(p); MapColor m = s.getMapColor(lv, p); while (m == MapColor.NONE && y > lv.getMinY()) { p.setY(--y); s = c.getBlockState(p); m = s.getMapColor(lv, p); }
        int f; if (!s.getFluidState().isEmpty()) { int depth = 0; while (depth < 10 && !c.getBlockState(p.setY(y - depth)).getFluidState().isEmpty()) depth++; f = depth < 3 ? 2 : depth < 7 ? 1 : 0; } else { int n = at(x, z - 1), h = own[n] == key(x, z - 1) ? high[n] : y; f = y > h ? 2 : y < h ? 0 : 1; }
        int col = m == MapColor.NONE ? 0 : 0xFF000000 | m.calculateARGBColor(f == 2 ? MapColor.Brightness.HIGH : f == 1 ? MapColor.Brightness.NORMAL : MapColor.Brightness.LOW); high[i] = (short) y; own[i] = key(x, z); painted++; if (im.getPixel(x & N - 1, z & N - 1) != col) { im.setPixel(x & N - 1, z & N - 1, col); dirty = true; }
    }
    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); Config c = Config.get(); if (!c.map || mc.player == null || mc.options.hideGui || mc.debugEntries.isOverlayVisible() || tex == null && !mc.level.dimensionType().hasCeiling()) return; int below = 0; Layout h = c.hudPos; if (PvpHud.active() && h.left() < 160 && h.top() < 60) below = Math.round(h.top() + h.h * h.s);
        c.mapPos.begin(g, SIZE, SIZE, below); int a = SIZE - 4; boolean ro = c.mapRound; if (ro) { disc(g, SIZE / 2f, 0, true); disc(g, SIZE / 2f - 2, 0xFF12151C, false); } else { Draw.grad(g, 0, 0, SIZE, SIZE, Draw.alpha(Draw.ACCENT, .9f), Draw.alpha(Draw.ACCENT2, .9f)); g.fill(2, 2, SIZE - 2, SIZE - 2, 0xFF12151C); }
        if (mc.level.dimensionType().hasCeiling()) { g.drawCenteredString(mc.font, "Im Nether", SIZE / 2, SIZE / 2 - 9, Draw.TEXT); g.drawCenteredString(mc.font, "keine Karte", SIZE / 2, SIZE / 2 + 2, Draw.MUTED); g.pose().popMatrix(); return; }
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false); var v = mc.player.getPosition(pt); int r = ZOOM[c.mapZoom]; float yaw = mc.player.getViewYRot(pt), z = a / (2f * r), rot = c.mapTurn ? (float) Math.toRadians(180 - yaw) : 0; var p = g.pose();
        // Der Ausschnitt muss in Bildschirm-Punkten stimmen, auch wenn die Anzeige vergrößert ist
        int q = c.mapTurn ? Math.min(127, r * 3 / 2) : r + 1, bx = Mth.floor(v.x), bz = Mth.floor(v.z); for (int row = 0; row < (ro ? a / 2 : 1); row++) { if (ro) { float yy = 2 * row + 1 - a / 2f; int hw = (int) Math.sqrt(Math.max(0, a * a / 4f - yy * yy)); if (hw < 1) continue; g.enableScissor(SIZE / 2 - hw, 2 + 2 * row, SIZE / 2 + hw, 4 + 2 * row); } else g.enableScissor(2, 2, SIZE - 2, SIZE - 2); p.pushMatrix(); p.translate(SIZE / 2f, SIZE / 2f); p.rotate(rot); p.scale(z, z);  p.translate((float) (bx - v.x), (float) (bz - v.z)); g.blit(RenderPipelines.GUI_TEXTURED, ID, -q, -q, bx - q & N - 1, bz - q & N - 1, 2 * q, 2 * q, 2 * q, 2 * q, N, N); p.popMatrix(); g.disableScissor(); } g.enableScissor(0, 0, SIZE, SIZE);
        if (c.waypoints) for (Waypoint w : Waypoints.here()) if (w.visible) { double dx = (w.x1 + w.x2 + 1) / 2.0 - v.x, dz = (w.z1 + w.z2 + 1) / 2.0 - v.z; float sx = (float) (dx * Math.cos(rot) - dz * Math.sin(rot)) * z, sy = (float) (dx * Math.sin(rot) + dz * Math.cos(rot)) * z, lim = a / 2f - 3, k = ro ? (float) Math.hypot(sx, sy) : Math.max(Math.abs(sx), Math.abs(sy)); if (k > lim) { sx *= lim / k; sy *= lim / k; } dot(g, SIZE / 2f + sx, SIZE / 2f + sy, 0xFF000000 | w.color); }
        g.disableScissor(); p.pushMatrix(); p.translate(SIZE / 2f, SIZE / 2f); p.rotate(c.mapTurn ? 0 : (float) Math.toRadians(yaw + 180)); for (int i = 0; i < 6; i++) g.fill(-i / 2 - 1, i - 4, i / 2 + 2, i - 3, 0xFF101318); for (int i = 0; i < 5; i++) g.fill(-(i / 2), i - 3, i / 2 + 1, i - 2, 0xFFFFFFFF); p.popMatrix();
        float nx = (float) Math.sin(rot) * (a / 2f - 5), ny = -(float) Math.cos(rot) * (a / 2f - 5); p.pushMatrix(); p.translate(SIZE / 2f + nx, SIZE / 2f + ny); g.fill(-4, -5, 4, 5, 0xA0101318); g.drawCenteredString(mc.font, "N", 0, -4, 0xFFFF6B6B); p.popMatrix(); p.popMatrix();
    }
    /** Gefüllter Kreis um die Mitte, wahlweise im Farbverlauf des Designs. */
    private static void disc(GuiGraphics g, float r, int c, boolean grad) { for (int y = 0; y < SIZE; y++) { float d = y + .5f - SIZE / 2f; int w = Math.round((float) Math.sqrt(Math.max(0, r * r - d * d))); if (w > 0) g.fill(SIZE / 2 - w, y, SIZE / 2 + w, y + 1, grad ? Draw.mix(Draw.ACCENT, Draw.ACCENT2, y / (float) SIZE) : c); } }
    private static void dot(GuiGraphics g, float x, float y, int c) { var p = g.pose(); p.pushMatrix(); p.translate(x, y); g.fill(-2, -2, 3, 3, 0xFF101318); g.fill(-1, -1, 2, 2, c); p.popMatrix(); }
}
