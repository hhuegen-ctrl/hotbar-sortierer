package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.*;
import org.lwjgl.glfw.*;
import java.nio.file.*;
import java.util.*;
/** Alles rund ums Aussehen der Menüs: Design nach Uhrzeit oder Server, Schnee, Blätter, Bild, Mauszeiger, Tipps. */
public final class Style {
    static final String[] FALL = {"AUS", "Schnee", "Blätter"}, SIZE = {"KLEIN", "NORMAL", "GROSS"}, CURSOR = {"Normal", "Pfeil im Design", "Schwert", "Punkt"};
    // ---- Welches Design gilt gerade? ----
    private static int auto = -1; private static long next;
    static int forced() { Config c = Config.get(); if (!c.byTime && !c.byServer) return -1; long t = Util.getMillis(); if (t < next && t > next - 2000) return auto; next = t + 1000; auto = -1; if (c.byServer) { Integer i = c.serverLook.get(server()); if (i != null) auto = i; } if (auto < 0 && c.byTime) auto = hour(java.time.LocalTime.now().getHour()); return auto; }
    static int hour(int h) { return h >= 5 && h < 10 ? 11 : h >= 10 && h < 17 ? 0 : h >= 17 && h < 21 ? 2 : 9; }
    static String server() { Minecraft mc = Minecraft.getInstance(); String s = Waypoints.serverIp(); return s != null ? s : mc.hasSingleplayerServer() ? "eigene-welt" : "menue"; }
    static void pick(int i) { Config c = Config.get(); next = 0; if (c.byServer && Minecraft.getInstance().level != null) { c.serverLook.put(server(), i); return; } c.byTime = false; c.design = i; }
    // ---- Hintergrund ----
    static Path image() { return Config.DIR.resolve("hintergrund.png"); }
    private static long imgTime; private static boolean has;
    static boolean hasImage() { long t = Util.getMillis(); if (t - imgTime > 2000 || imgTime == 0) { imgTime = t; has = Files.isRegularFile(image()); } return has; }
    static void setImage(Path p) { try { Files.createDirectories(Config.DIR); try (var in = Files.newInputStream(p)) { var i = com.mojang.blaze3d.platform.NativeImage.read(com.mojang.blaze3d.platform.NativeImage.Format.RGBA, in); i = Shots.shrink(i, 1280); i.writeToFile(image()); i.close(); } imgTime = 0; Config.get().backImage = true; Config.save(); PvpMod.msg("Hintergrund übernommen"); } catch (java.io.IOException | RuntimeException e) { PvpMod.LOG.warn("Hintergrund nicht lesbar", e); PvpMod.msg("Das Bild ließ sich nicht lesen"); } }
    /** Füllt den ganzen Bildschirm, was übersteht, wird abgeschnitten. */
    static void cover(GuiGraphics g, Shots.Pic p, int w, int h, float a) { if (p == null || p.id() == null) return; float z = Math.max(w / (float) p.w(), h / (float) p.h()); int pw = Math.round(p.w() * z), ph = Math.round(p.h() * z); g.blit(RenderPipelines.GUI_TEXTURED, p.id(), (w - pw) / 2, (h - ph) / 2, 0, 0, pw, ph, p.w(), p.h(), p.w(), p.h(), Draw.alpha(0xFFFFFF, a)); }
    static void back(GuiGraphics g, int w, int h) { if (!Config.get().backImage || !hasImage()) return; try { cover(g, Shots.get(new Shots.File(image(), Files.getLastModifiedTime(image()).toMillis()), 1280), w, h, .85f); } catch (java.io.IOException ignored) {} g.fill(0, 0, w, h, 0x66000000); }
    /** Schnee oder Blätter über dem Hintergrund. */
    static void fall(GuiGraphics g, int w, int h) { int f = Config.get().fall; if (f == 0) return; float t = Config.get().anim ? Util.getMillis() % 3_600_000 / 1000f : 20; for (int i = 0; i < 90; i++) { float v = Clicks.rnd(i * 7 + 1), p = frac(t * (.03f + .06f * v) + Clicks.rnd(i * 7 + 2)), x = frac(Clicks.rnd(i * 7 + 3) + Mth.sin(t * (.4f + v) + i) * .02f) * w, y = p * (h + 12) - 6; if (f == 1) Clicks.quad(g, x, y, 1 + v * 2.2f, Draw.alpha(0xFFFFFF, .35f + .5f * v)); else { var q = g.pose(); q.pushMatrix(); q.translate(x, y); q.rotate(t * (v - .5f) * 3 + i); int c = new int[]{0xE07A2E, 0xC94F2B, 0xE0B53A, 0x9C6B30}[i & 3]; g.fill(-2, -1, 3, 1, Draw.alpha(c, .85f)); g.fill(-1, -2, 2, 2, Draw.alpha(c, .85f)); q.popMatrix(); } } }
    private static final float[][] trail = new float[18][2];
    /** Sterne, die der Maus hinterherfliegen. */
    static void stars(GuiGraphics g) { if (!Config.get().mouseStars || !Config.get().anim || Clicks.mx < 0) return; float t = Util.getMillis() % 1_000_000 / 1000f, x = Clicks.mx, y = Clicks.my; for (int i = 0; i < trail.length; i++) { if (Math.abs(trail[i][0] - x) > 600) { trail[i][0] = x; trail[i][1] = y; } float an = i * 2.4f + t * 2, r = 4 + i * .9f; trail[i][0] += (x + Mth.cos(an) * r - trail[i][0]) * .3f; trail[i][1] += (y + Mth.sin(an) * r - trail[i][1]) * .3f; x = trail[i][0]; y = trail[i][1]; float s = (.5f + .5f * Mth.sin(t * 6 + i)) * (1 - i / 20f); int c = Draw.alpha(i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? Draw.ACCENT : Draw.ACCENT2, s); Clicks.quad(g, x, y, 1.3f, c); } }
    public static void frame(Minecraft mc) { Pad.frame(mc); }
    static float frac(float f) { return f - (float) Math.floor(f); }
    // ---- Menü-Größe ----
    private static boolean scaled;
    /** Vor dem Öffnen eines Fensters die passende Größe einstellen, danach wieder zurück. */
    public static void opening(Screen s) { var mc = Minecraft.getInstance(); boolean want = s instanceof Panel && Config.get().menuSize != 1; if (!want && !scaled) return; var w = mc.getWindow(); int n = w.calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode()); int z = want ? Math.max(1, n + Config.get().menuSize - 1) : n; if (want && z > n && (w.getWidth() / z < 428 || w.getHeight() / z < 240)) z = n; w.setGuiScale(z); scaled = want; }
    public static int kept(int n) { var mc = Minecraft.getInstance(); if (!scaled || !(mc.screen instanceof Panel)) return n; int z = Math.max(1, n + Config.get().menuSize - 1); return z > n && (mc.getWindow().getWidth() / z < 428 || mc.getWindow().getHeight() / z < 240) ? n : z; }
    // ---- Mauszeiger ----
    private static int shown = -1; private static long cursor;
    static void cursor(Minecraft mc) {
        int k = Config.get().cursor; if (k == 0 && shown <= 0) return; int key = k == 0 ? 0 : k * 31 + (Draw.ACCENT >> 4 & 0xF0F0F); if (Config.get().design == 7 && k == 1) key = 99; long h = mc.getWindow().handle();
        if (key != shown) { if (cursor != 0) { GLFW.glfwSetCursor(h, 0); GLFW.glfwDestroyCursor(cursor); cursor = 0; } if (k > 0) cursor = make(k); shown = key; } if (k > 0 && mc.screen != null && cursor != 0) GLFW.glfwSetCursor(h, cursor);
    }
    private static final String[][] ART = {{"#", "##", "#a#", "#aa#", "#aaa#", "#aaaa#", "#aaaaa#", "#aaaaaa#", "#aaabb##", "#abab#", "##ab#", "# #bb#", "  #bb#", "   ##"}, {"###", "#wa##", "#awa##", " #awa##", "  #awa##", "   #awa##", "    #awa# ##", "     #aa##b#", "      ###b#", "       #b#b#", "      #b# #b#", "       #   #b#", "            ##"}, {"  ###", " #aaa#", "#aabaa#", "#abwba#", "#aabaa#", " #aaa#", "  ###"}};
    private static long make(int k) { String[] a = ART[k - 1]; int z = 2, n = 32; var b = org.lwjgl.BufferUtils.createByteBuffer(n * n * 4); for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int u = x / z, v = y / z; char c = v < a.length && u < a[v].length() ? a[v].charAt(u) : ' '; int p = switch (c) { case '#' -> 0xFF10131A; case 'a' -> Draw.ACCENT; case 'b' -> Draw.ACCENT2; case 'w' -> 0xFFFFFFFF; default -> 0; }; b.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24)); } b.flip(); try (GLFWImage i = GLFWImage.malloc()) { i.set(n, n, b); return GLFW.glfwCreateCursor(i, k == 3 ? 7 : 0, k == 3 ? 7 : 0); } }
    // ---- Ladebildschirm und Startbildschirm ----
    static final List<String> TIPS = List.of("Mit Taste J öffnest du jederzeit das Menü der PvP-Mod.", "Nach einem Kampf: Schau dir mit der Wiederholung deine Fehler an.", "Spring kurz vor dem Schlag: Dann ist es ein kritischer Treffer.", "Halte immer ein Totem in der Nebenhand.", "Ein Schild hält keine Axt aus, schlag also mit der Axt zuerst.", "Warte, bis die Angriffs-Anzeige voll ist, sonst triffst du nur schwach.", "Mit der Wind-Charge kommst du für den Mace richtig hoch.", "Wassereimer dabei? Damit überlebst du jeden tiefen Fall.", "Iss den Goldapfel, bevor du ihn dringend brauchst.", "Crystals machen am Boden viel weniger Schaden, wenn du hinter einem Block stehst.", "Perle nie in eine Ecke, sonst kommst du nicht mehr raus.", "Mit Taste Z zeigst du deinen Freunden eine Stelle.", "Ordne deine Hotbar immer gleich, dann musst du nicht hinschauen.", "Trink etwas und mach ab und zu eine Pause.");
    static String tip() { return TIPS.get((int) (System.currentTimeMillis() / 8000 % TIPS.size())); }
    static void init() {
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, s, w, h) -> {
            if (s instanceof LevelLoadingScreen || s instanceof ConnectScreen || s instanceof GenericMessageScreen) net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(s).register((q, g, x, y, t) -> { if (!Config.get().loadTips) return; Draw.tick(); String a = "Tipp: " + tip(); int n = mc.font.width(a); Draw.round(g, w / 2 - n / 2 - 8, h - 34, n + 16, 18, 0xB0101318); Draw.side(g, w / 2 - n / 2 - 8, h - 17, n + 16, 1, Draw.ACCENT, Draw.ACCENT2); g.drawString(mc.font, a, w / 2 - n / 2, h - 29, 0xFFF2F4F7, false); });
        });
    }
    /** Eigener Text unter dem Logo. */
    static void title(GuiGraphics g, int w, int h) { String s = Config.get().titleText; if (s.isBlank()) return; var f = Minecraft.getInstance().font; Draw.text(g, f, s, w / 2 - f.width(s) / 2, h / 4 + 10); }
    private static List<Shots.File> slides; private static long slideAt;
    /** Diashow der eigenen Screenshots hinter dem Startbildschirm. */
    static boolean show(GuiGraphics g, int w, int h) { if (!Config.get().slides) { slides = null; return false; } long t = Util.getMillis(); if (slides == null) { slides = new ArrayList<>(Shots.list()); Collections.shuffle(slides); while (slides.size() > 20) slides.remove(slides.size() - 1); slideAt = t; } if (slides.isEmpty()) return false; long d = t - slideAt; int i = (int) (d / 7000) % slides.size(); float p = d % 7000 / 7000f; var a = Shots.get(slides.get(i), 1280); var b = slides.size() > 1 && p > .8f ? Shots.get(slides.get((i + 1) % slides.size()), 1280) : null; if (a == null) return false; cover(g, a, w, h, 1); if (b != null) cover(g, b, w, h, Mth.clamp((p - .86f) / .14f, 0, 1)); g.fill(0, 0, w, h, 0x59000000); return true; }
    /** Rahmen im Design um Inventar und Kisten. */
    public static void inventory(GuiGraphics g, int x, int y, int w, int h) { if (!Config.get().invLook) return; Draw.tick(); g.enableScissor(x - 14, y - 14, x + w + 14, y + h + 14); Draw.round(g, x - 9, y - 9, w + 18, h + 18, 0xE0000000 | Look.now().bottom() & 0xFFFFFF); Look.now().scene(g, x - 9, y - 9, w + 18, h + 18, .8f, 50); for (int i = 0; i < 3; i++) { int a = Draw.alpha(Draw.ACCENT, .9f - i * .3f), b = Draw.alpha(Draw.ACCENT2, .9f - i * .3f); int k = 9 - i; Draw.side(g, x - k, y - k, w + 2 * k, 1, a, b); Draw.side(g, x - k, y + h + k - 1, w + 2 * k, 1, a, b); g.fill(x - k, y - k, x - k + 1, y + h + k, a); g.fill(x + w + k - 1, y - k, x + w + k, y + h + k, b); } g.disableScissor(); }
    // ---- Designs verschicken ----
    record Gift(String name, int[] v) {} static Gift gift;
    static String pack() { Config c = Config.get(); StringBuilder s = new StringBuilder(); int i = Look.index(); int[] o = c.own; s.append(i).append(',').append(c.ownFx).append(',').append(c.ownTrack); for (int k : o) s.append(',').append(k); return s.toString(); }
    static int[] unpack(String s) { if (s == null || !s.matches("\\d{1,3}(,\\d{1,3}){8}")) return null; int[] v = Arrays.stream(s.split(",")).mapToInt(Integer::parseInt).toArray(); if (v[0] >= Look.ALL.length || v[1] >= OwnScreen.FX.length || v[2] >= Music.TRACKS.length) return null; for (int i = 3; i < 9; i++) if (v[i] > (i % 2 == 1 ? 359 : 100)) return null; return v; }
    static void send() { int n = 0; for (var f : Friends.data().list) { var e = new FriendEvent(); e.k = "look"; e.data = pack(); Friends.event(f.code, e); n++; } PvpMod.msg(!Friends.connected() ? "Gerade nicht mit Freunden verbunden" : "Design an " + n + (n == 1 ? " Freund" : " Freunde") + " geschickt"); }
    static void receive(Friends.Friend f, FriendEvent e) { int[] v = unpack(e.data); if (v == null) return; String n = f.name.isEmpty() ? "Freund" : f.name; gift = new Gift(n, v); Alerts.show(n + " schickt dir ein Design! Drück " + PvpMod.name(PvpMod.MENU), 0x7BE38B, 5000); }
    static void wear() { if (gift == null) return; Config c = Config.get(); int[] v = gift.v; gift = null; if (v[0] == Look.OWN) { c.ownFx = v[1]; c.ownTrack = v[2]; System.arraycopy(v, 3, c.own, 0, 6); Look.rebuild(c); } c.color = -1; Look.set(v[0]); }
}
