package de.pvphud;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.*;
import java.util.*;
/** Selbst gemalter Umhang, 10 x 16 Punkte. Sehen können ihn nur man selbst und Freunde mit der Mod. */
public final class Cape {
    static final int W = 10, H = 16; static class Data { String pix; } private static final java.nio.file.Path FILE = Config.DIR.resolve("umhang.json"); static int[] pix; private static final Map<String, ClientAsset.Texture> worn = new HashMap<>(); private static final Map<String, String> sent = new HashMap<>(); private static int nr, tick; private static boolean shown; private static long changed, lastSend;
    static String pack(int[] p) { byte[] b = new byte[W * H * 3]; for (int i = 0; i < W * H; i++) for (int k = 0; k < 3; k++) b[i * 3 + k] = (byte) (p[i] >>> 16 - k * 8); return Base64.getEncoder().encodeToString(b); }
    static int[] unpack(String s) { try { byte[] b = Base64.getDecoder().decode(s); if (b.length != W * H * 3) return null; int[] p = new int[W * H]; for (int i = 0; i < p.length; i++) p[i] = 0xFF000000 | (b[i * 3] & 255) << 16 | (b[i * 3 + 1] & 255) << 8 | b[i * 3 + 2] & 255; return p; } catch (IllegalArgumentException | NullPointerException e) { return null; } }
    static int[] pix() { if (pix == null) { Data d = Config.read(FILE, Data.class); pix = d == null ? null : unpack(d.pix); if (pix == null) pix = preset(0); } return pix; }
    static void save() { Data d = new Data(); d.pix = pack(pix()); Config.write(FILE, d); changed = System.currentTimeMillis(); shown = false; }
    static int[] preset(int n) {
        int[] p = new int[W * H]; int a = Draw.ACCENT | 0xFF000000, b = Draw.ACCENT2 | 0xFF000000; String[] heart = {"..........", ".##....##.", "####..####", "##########", "##########", "##########", ".########.", "..######..", "...####...", "....##...."}, bolt = {".....###..", "....###...", "...###....", "..######..", ".....###..", "....###...", "...###....", "..###.....", "..##......", "..#......."};
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int c = Draw.mix(a, b, y / 15f); if (n == 1) c = y / 2 % 2 == 0 ? a : b; if (n == 2) c = (x / 2 + y / 2) % 2 == 0 ? a : 0xFF15181D; if (n == 3 || n == 4) { String[] s = n == 3 ? heart : bolt; c = y >= 3 && y < 13 && s[y - 3].charAt(x) == '#' ? n == 3 ? 0xFFFF4D4D : 0xFFFFE04D : Draw.mix(0xFF15181D, 0xFF2A303A, y / 15f); } if (n == 5) c = (x * 7 + y * 13) % 17 == 0 ? 0xFFFFFFFF : Draw.mix(0xFF0B1030, 0xFF2A1050, y / 15f); p[y * W + x] = 0xFF000000 | c; } return p;
    }
    private static ClientAsset.Texture texture(int[] p) {
        NativeImage i = new NativeImage(64, 32, true); for (int y = 0; y < H; y++) { for (int x = 0; x < W; x++) { int c = p[y * W + x]; i.setPixel(1 + x, 1 + y, c); i.setPixel(12 + x, 1 + y, Draw.mix(c, 0xFF000000, .25f) | 0xFF000000); } i.setPixel(0, 1 + y, p[y * W]); i.setPixel(11, 1 + y, p[y * W + 9]); } for (int x = 0; x < W; x++) { i.setPixel(1 + x, 0, p[x]); i.setPixel(11 + x, 0, p[15 * W + x]); }
        var id = PvpMod.id("umhang/" + nr++); Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "PvP-Mod Umhang", i)); return new ClientAsset.ResourceTexture(id, id);
    }
    private static final Map<String, int[]> raw = new HashMap<>(); private static int move;
    /** Lässt Farben wandern: Wellen, Funkeln oder Regenbogen. */
    static int shift(int c, int x, int y, int fx, float t) { return switch (fx) { case 1 -> Draw.mix(c, net.minecraft.util.Mth.sin(t * 3 - y * .7f + x * .2f) > 0 ? 0xFFFFFFFF : 0xFF000000, .22f * Math.abs(net.minecraft.util.Mth.sin(t * 3 - y * .7f + x * .2f))) | 0xFF000000; case 2 -> Clicks.rnd((int) (t * 5) * 997 + y * 31 + x) > .93f ? 0xFFFFFFFF : c; case 3 -> Draw.mix(c, 0xFF000000 | net.minecraft.util.Mth.hsvToRgb(Style.frac(y * .06f - t * .25f + 10), .75f, 1), .55f) | 0xFF000000; default -> c; }; }
    private static void animate(Minecraft mc) { if (++move % 2 != 0 || worn.isEmpty() || mc.player == null) return; float t = net.minecraft.util.Util.getMillis() % 1_000_000 / 1000f; for (var e : worn.entrySet()) { Deco.Set d = e.getKey().equals(me()) ? Deco.me() : Deco.friend(e.getKey()); int fx = d == null ? 0 : d.cape; int[] p = raw.get(e.getKey()); if (p == null || fx == 0 && !live.contains(e.getKey())) continue; if (fx == 0) live.remove(e.getKey()); else live.add(e.getKey()); if (!(mc.getTextureManager().getTexture(e.getValue().texturePath()) instanceof DynamicTexture q) || q.getPixels() == null) continue; var i = q.getPixels(); for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int c = shift(p[y * W + x], x, y, fx, t); i.setPixel(1 + x, 1 + y, c); i.setPixel(12 + x, 1 + y, Draw.mix(c, 0xFF000000, .25f) | 0xFF000000); } q.upload(); } } private static final Set<String> live = new HashSet<>();
    private static void wear(String name, int[] p) { if (p == null) raw.remove(name); else raw.put(name, p.clone()); var o = p == null ? worn.remove(name) : worn.put(name, texture(p)); if (o != null) Minecraft.getInstance().getTextureManager().release(o.texturePath()); }
    private static String me() { return Minecraft.getInstance().getUser().getName().toLowerCase(Locale.ROOT); }
    public static PlayerSkin skin(Player p, PlayerSkin s) { if (worn.isEmpty() || s == null) return s; var c = worn.get(p.getGameProfile().name().toLowerCase(Locale.ROOT)); return c == null ? s : new PlayerSkin(s.body(), c, s.elytra(), s.model(), s.secure()); }
    static void tick(Minecraft mc) {
        animate(mc);
        boolean on = Config.get().cape; if (on != shown || on && !worn.containsKey(me())) { wear(me(), on ? pix() : null); shown = on; if (on) mc.options.setModelPart(PlayerModelPart.CAPE, true); } if (++tick % 20 != 0 || !Friends.connected()) return; long now = System.currentTimeMillis(); if (now - changed < 2000 || now - lastSend < 4000) return; String d = on ? pack(pix()) : "";
        for (var f : Friends.data().list) { if (Friends.state(f) == null) { sent.remove(f.code); continue; } String o = sent.get(f.code); if (d.equals(o) || o == null && d.isEmpty()) continue; sent.put(f.code, d); FriendEvent e = new FriendEvent(); e.k = "cape"; e.data = d; Friends.event(f.code, e); lastSend = now; }
    }
    private static final Map<String, Long> rate = new HashMap<>();
    static void receive(Friends.Friend f, FriendEvent e) { long now = System.currentTimeMillis(); if (!Config.get().friendCapes || f.name.isEmpty() || now - rate.getOrDefault(f.code, 0L) < 1500) return; rate.put(f.code, now); String n = f.name.toLowerCase(Locale.ROOT); if (n.equals(me())) return; wear(n, e.data == null || e.data.isEmpty() ? null : unpack(e.data)); }
    static boolean has(String name) { return worn.containsKey(name.toLowerCase(Locale.ROOT)); } static void drop(String name) { wear(name.toLowerCase(Locale.ROOT), null); }
}
