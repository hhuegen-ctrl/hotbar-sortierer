package de.pvphud;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.ClipContext;
import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
/** Zeitraffer der Kameras und Bilder, wenn in der eigenen Welt ein Spieler vorbeiläuft. */
class Film extends Panel {
    static final int EVERY = 20_000, MAX = 400; private static final Map<String, Long> next = new HashMap<>(), seen = new HashMap<>(); static final Set<Cams.Cam> want = new LinkedHashSet<>(); private static final Map<Cams.Cam, String> why = new HashMap<>(); static int saved;
    static Path dir(Cams.Cam c, boolean event) { return Config.DIR.resolve("kameras").resolve(String.valueOf(Waypoints.worldKey())).resolve(c.id + (event ? "_besuch" : "_film")); }
    static void tick(Minecraft mc) {
        if (mc.player == null || !Cams.allowed()) { want.clear(); return; } long t = System.currentTimeMillis(); for (Cams.Cam c : Cams.list()) { if (Cams.state(c) != Cams.State.LIVE) continue; if (c.lapse && t >= next.getOrDefault(c.id, 0L)) { next.put(c.id, t + EVERY); why.put(c, ""); want.add(c); }
            // Vorbeilaufende Spieler nur in der eigenen Welt
            if (c.guard && SoftView.own() && t - seen.getOrDefault(c.id, 0L) > 15_000) for (var p : mc.level.players()) if (!p.isSpectator() && visible(mc, c, p)) { seen.put(c.id, t); why.put(c, p.getGameProfile().name()); want.add(c); if (p != mc.player) PvpMod.chat(p.getGameProfile().name() + " läuft an „" + c.name + "“ vorbei"); break; } }
    }
    static boolean visible(Minecraft mc, Cams.Cam c, net.minecraft.world.entity.player.Player p) { Vec3 a = c.pos(), b = p.getEyePosition(), d = b.subtract(a); if (d.length() > 16 || d.length() < .8) return false; Vec3 v = Vec3.directionFromRotation(c.pitch, c.yaw); if (d.normalize().dot(v) < Math.cos(Math.toRadians(50 / Math.max(1, c.zoom)))) return false; return mc.level.clip(new ClipContext(a, b, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS; }
    /** Nach dem Zeichnen: Bild verkleinern, mit Uhrzeit speichern, alte löschen. */
    static void store(Cams.Cam c, com.mojang.blaze3d.pipeline.RenderTarget target) { want.remove(c); String w = why.remove(c); boolean event = w != null && !w.isEmpty(); Path d = dir(c, event); String name = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").format(LocalDateTime.now()) + (event ? "_" + w.replaceAll("[^A-Za-z0-9_]", "") : "") + ".png"; boolean green = Cams.night(); net.minecraft.client.Screenshot.takeScreenshot(target, i -> Util.nonCriticalIoPool().execute(() -> { NativeImage q = Shots.shrink(i, 480); try { if (green) tint(q); Files.createDirectories(d); q.writeToFile(d.resolve(name)); saved++; trim(d); } catch (IOException | RuntimeException e) { PvpMod.LOG.warn("Kamera-Film nicht gespeichert", e); } finally { q.close(); } })); }
    private static void tint(NativeImage i) { for (int y = 0; y < i.getHeight(); y++) for (int x = 0; x < i.getWidth(); x++) { int p = i.getPixel(x, y), l = ((p >> 16 & 255) * 3 + (p >> 8 & 255) * 6 + (p & 255)) / 10; i.setPixel(x, y, 0xFF000000 | l / 4 << 16 | Math.min(255, l * 11 / 10 + 12) << 8 | l / 3); } }
    private static void trim(Path d) throws IOException { List<Path> l = files(d); for (int i = 0; i < l.size() - MAX; i++) Files.deleteIfExists(l.get(i)); }
    static List<Path> files(Path d) { if (!Files.isDirectory(d)) return List.of(); try (var s = Files.list(d)) { return s.filter(p -> p.getFileName().toString().endsWith(".png")).sorted().toList(); } catch (IOException e) { return List.of(); } }
    static void drop(Cams.Cam c) { for (boolean e : new boolean[]{false, true}) { for (Path p : files(dir(c, e))) try { Files.deleteIfExists(p); } catch (IOException ignored) {} try { Files.deleteIfExists(dir(c, e)); } catch (IOException ignored) {} } }
    // ---- Abspielen ----
    private final Cams.Cam cam; private final boolean event; private List<Shots.File> list = List.of(); private double at; private boolean run = true; private long last; private Shots.Pic pic; private Shots.File shown;
    Film(Screen p, Cams.Cam c, boolean event) { super(p, (event ? "Besuch: " : "Zeitraffer: ") + c.name, 560, 380); cam = c; this.event = event; run = !event; load(); }
    private void load() { List<Shots.File> l = new ArrayList<>(); for (Path p : files(dir(cam, event))) try { l.add(new Shots.File(p, Files.getLastModifiedTime(p).toMillis())); } catch (IOException ignored) {} list = l; at = event ? Math.max(0, l.size() - 1) : 0; } int count() { return list.size(); }
    @Override protected void init() { pw = Math.min(560, width - 8); ph = Math.min(380, height - 4); place(); int y = py + ph - 24; addRenderableWidget(new Ui.Button(px + 12, y, 24, 18, "<", () -> { run = false; at = Math.max(0, Math.floor(at) - 1); })); addRenderableWidget(new Ui.Button(px + 40, y, 60, 18, run ? "Pause" : "Abspielen", () -> { run = !run; if (run && at >= list.size() - 1) at = 0; rebuildWidgets(); }).accent()); addRenderableWidget(new Ui.Button(px + 104, y, 24, 18, ">", () -> { run = false; at = Math.min(Math.max(0, list.size() - 1), Math.floor(at) + 1); })); addRenderableWidget(new Ui.Button(px + 134, y, 76, 18, "Löschen", () -> minecraft.setScreen(new SureScreen(this, "Alle Bilder löschen?", "Ja, löschen", () -> { for (Path p : files(dir(cam, event))) try { Files.deleteIfExists(p); } catch (IOException ignored) {} load(); }, list.size() + " Bilder von „" + cam.name + "“"))).danger()); addRenderableWidget(new Ui.Button(px + 214, y, 70, 18, "Ordner", () -> Util.getPlatform().openPath(dir(cam, event)))); addRenderableWidget(new Ui.Button(px + pw - 92, y, 80, 18, "Zurück", this::onClose)); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { run = false; at = Mth.clamp(Math.floor(at) - Math.signum(v), 0, Math.max(0, list.size() - 1)); return true; }
    @Override public void removed() { Shots.clear(); super.removed(); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); long n = Util.getMillis(); if (run && last > 0 && list.size() > 1) at = (at + (n - last) / 1000.0 * (event ? 1 : 8)) % list.size(); last = n; int w = pw - 24, h = ph - 62; Draw.round(g, px + 12, py + 30, w, h, 0xFF05070A); if (list.isEmpty()) { g.drawCenteredString(font, event ? "Noch ist niemand vorbeigelaufen." : "Noch keine Bilder. Alle 20 Sekunden kommt eins dazu.", px + pw / 2, py + ph / 2 - 8, Draw.MUTED); return; }
        int i = Mth.clamp((int) at, 0, list.size() - 1); Shots.File f = list.get(i); var p = Shots.get(f, 480); if (i + 1 < list.size()) Shots.get(list.get(i + 1), 480); if (p != null && !Shots.bad(p)) { pic = p; shown = f; } if (pic != null) Shots.draw(g, pic, px + 13, py + 31, w - 2, h - 2); if (shown != null) { String s = label(shown.name()); g.fill(px + 16, py + 34, px + 24 + font.width(s), py + 47, 0xB0000000); g.drawString(font, s, px + 20, py + 37, 0xFFFFFFFF, false); } String c = (i + 1) + " von " + list.size(); g.drawString(font, c, px + pw - 12 - font.width(c), py + 10, Draw.MUTED, false); g.fill(px + 12, py + ph - 30, px + 12 + w, py + ph - 28, 0x30FFFFFF); Draw.side(g, px + 12, py + ph - 30, Math.max(1, w * (i + 1) / list.size()), 2, Draw.ACCENT, Draw.ACCENT2);
    }
    /** „2027-01-01_20-15-03_Linus.png“ wird zu „01.01. 20:15:03  Linus“. */
    static String label(String n) { return n.matches("\\d{4}-\\d\\d-\\d\\d_\\d\\d-\\d\\d-\\d\\d.*") ? n.substring(8, 10) + "." + n.substring(5, 7) + ". " + n.substring(11, 19).replace('-', ':') + (n.length() > 24 ? "  " + n.substring(20, n.length() - 4) : "") : n; }
}
