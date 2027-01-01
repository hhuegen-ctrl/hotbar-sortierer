package de.pvphud;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.entity.player.PlayerModelType;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
/** Skin in 3D: links auf der Figur malen, rechts ziehen dreht, Mausrad zoomt. */
class SkinScreen extends Panel {
    static final int[] PAL = {0xFFFFFF, 0xB0B7C3, 0x5B6472, 0x15181D, 0xFF4D4D, 0x8E2430, 0xFF9F43, 0xFFE04D, 0x5CE06A, 0x1E7A3C, 0x3DE0FF, 0x2F6BFF, 0x1B2A6B, 0xB46BFF, 0xFF6BD0, 0xF7CDA5, 0xD79B6E, 0x9B6240, 0x5A3825, 0x3A2416}; private static final String[] TOOL = {"Stift", "Füllen", "Radierer", "Pipette"};
    static int[] px0; static boolean slim; int[] pix; int tool, color = 0xFFFF4D4D; boolean outer, mirror, shade, all = true; int last; float rx = -5, ry = 25, zoom = 1; private final Deque<int[]> undo = new ArrayDeque<>(); private int mode, strip = -1, file = -1; private double lx, ly; private float[] hsv = {0, .7f, 1};
    private final Identifier tex = PvpMod.id("skin/editor"); private DynamicTexture dyn; private PlayerModel wide, thin; String info = "Links malen, rechts ziehen: drehen"; private Skins.Hit hover, shown; private boolean dirty = true;
    SkinScreen(Screen p) { super(p, "Skin-Editor", 404, 262); pix = px0; }
    /** Zeigt den Skin von einem Freund. */
    SkinScreen(Screen p, Extras.Gift g) { this(p); remember(); pix = px0 = g.pix().clone(); slim = g.slim(); info = "Skin von " + g.name(); }
    int vx() { return px + 12; } int vy() { return py + 28; } int vw() { return 176; } int vh() { return ph - 56; } private int cx() { return px + 198; }
    private float scale() { return .97f * vh() / 2.125f * zoom; } private float pivot() { return -1.0625f; }
    List<Skins.Box> boxes() { return Skins.boxes(slim); }
    private org.joml.Matrix4f matrix() { return Skins.matrix(vw(), vh(), scale(), rx, ry, pivot()); }
    Skins.Hit at(double mx, double my) { return mx < vx() || my < vy() || mx >= vx() + vw() || my >= vy() + vh() ? null : Skins.pick(boxes(), matrix(), (float) (mx - vx()), (float) (my - vy()), outer); }
    @Override protected void init() {
        ph = Math.min(262, height - 4); place(); var s = minecraft.getEntityModels(); if (wide == null) { wide = new PlayerModel(s.bakeLayer(ModelLayers.PLAYER), false); thin = new PlayerModel(s.bakeLayer(ModelLayers.PLAYER_SLIM), true); } if (pix == null) mine(); if (dyn == null) { dyn = new DynamicTexture("PvP-Mod Skin", 64, 64, false); minecraft.getTextureManager().register(tex, dyn); dirty = true; }
        int x = cx(), y = py + 106; for (int i = 0; i < 4; i++) { int k = i; var b = new Ui.Button(x + i * 49, y, 46, 16, TOOL[i], () -> { tool = k; rebuildWidgets(); }); addRenderableWidget(i == tool ? b.accent() : b); }
        addRenderableWidget(new Ui.Toggle(x - 4, y + 19, 200, "Jacke und Hut bemalen", 0, () -> outer, v -> outer = v)); addRenderableWidget(new Ui.Toggle(x - 4, y + 35, 200, "Beide Seiten gleich malen", 0, () -> mirror, v -> mirror = v)); addRenderableWidget(new Ui.Toggle(x - 4, y + 51, 200, "Schmale Arme", 0, () -> slim, v -> slim = v));
        addRenderableWidget(new Ui.Button(x, y + 71, 62, 16, "Mein Skin", () -> { remember(); mine(); })); addRenderableWidget(new Ui.Button(x + 66, y + 71, 62, 16, "Datei laden", this::nextFile)); addRenderableWidget(new Ui.Button(x + 132, y + 71, 62, 16, "Rückgängig", this::undo));
        if (ph >= 260) addRenderableWidget(new Ui.Button(x, y + 109, 62, 16, "An Freund", this::gift));
        if (ph >= 260) addRenderableWidget(new Ui.Button(x + 66, y + 109, 128, 16, "Regal und Ideen", () -> minecraft.setScreen(new SkinMore(this))).accent());
        addRenderableWidget(new Ui.Button(x, y + 90, 62, 16, "Speichern", this::save).accent()); addRenderableWidget(new Ui.Button(x + 66, y + 90, 62, 16, "Ordner", this::folder)); addRenderableWidget(new Ui.Button(x + 132, y + 90, 62, 16, "Benutzen", this::use)); addRenderableWidget(new Ui.Button(x + 66, py + ph - 24, 128, 18, "Zurück", this::onClose).accent());
    }
    void set(int[] p) { pix = px0 = p; dirty = true; }
    void mine() { try { var s = TitleLook.skin(); set(Skins.own(s)); slim = s.model() == PlayerModelType.SLIM; info = "Das ist dein Skin"; } catch (IOException | RuntimeException e) { info = "Skin nicht geladen: " + e.getMessage(); if (pix == null) { int[] p = new int[4096]; Arrays.fill(p, 0xFF9AA3AF); set(p); } } }
    void load(Path p) { try { remember(); set(Skins.read(p)); info = "Geladen: " + p.getFileName(); } catch (IOException | RuntimeException e) { info = e.getMessage() == null ? "Datei nicht lesbar" : e.getMessage(); } }
    private void nextFile() { var l = Skins.files(); if (l.isEmpty()) { info = "Leg Skins (.png) in den Ordner"; return; } file = (file + 1) % l.size(); load(l.get(file)); }
    private void folder() { try { Files.createDirectories(Skins.DIR); } catch (IOException ignored) {} Util.getPlatform().openPath(Skins.DIR); }
    Path save() { try { Path p = Skins.write(pix); info = "Gespeichert: " + p.getFileName(); return p; } catch (IOException e) { info = "Speichern hat nicht geklappt"; return null; } }
    private void use() { minecraft.setScreen(new SureScreen(this, "Skin benutzen?", "Seite öffnen", () -> { if (save() != null) { folder(); Util.getPlatform().openUri("https://www.minecraft.net/msaprofile/mygames/editskin"); } }, "Dein Skin wird als Datei gespeichert.", "Dann öffnen sich der Ordner und minecraft.net.", "Dort lädst du die Datei selbst hoch.")); }
    private void gift() { minecraft.setScreen(new AskScreen(this, "Skin schicken", "An wen? Er kann ihn ansehen und speichern.", "Freund", 17, Talk.online().stream().map(f -> f.name).filter(n -> !n.isEmpty()).limit(6).toList(), new AskScreen.Act("Schicken", n -> { for (var f : Friends.data().list) if (f.name.equalsIgnoreCase(n)) { String s = Extras.sendSkin(f, pix, slim); if (s == null) info = "Geschickt an " + f.name; return s; } return "Wähl einen Freund aus."; }))); }
    @Override public void onFilesDrop(List<Path> l) { if (!l.isEmpty()) load(l.get(0)); }
    void remember() { if (pix == null) return; undo.push(pix.clone()); while (undo.size() > 50) undo.removeLast(); }
    void undo() { if (!undo.isEmpty()) set(undo.pop()); }
    void paint(Skins.Hit h) { if (h == null) return; one(h); if (mirror) one(Skins.mirror(boxes(), h)); dirty = true; }
    private void one(Skins.Hit h) {
        int k = h.v() * 64 + h.u(); if (tool == 3) { if (pix[k] >>> 24 > 0) { color = last = pix[k] | 0xFF000000; hsv = hsv(color); } return; } int c = tool == 2 ? outer ? 0 : 0xFFFFFFFF : color; if (tool != 1) { pix[k] = tool == 0 && shade ? SkinMore.tone(c, .88f + (float) Math.random() * .2f) : c; return; }
        int[] r = Skins.rect(boxes().get(h.box()), h.face()); int old = pix[k]; if (old == c) return; ArrayDeque<Integer> q = new ArrayDeque<>(); q.add(k); while (!q.isEmpty()) { int i = q.poll(), x = i % 64, y = i / 64; if (x < r[0] || y < r[1] || x >= r[0] + r[2] || y >= r[1] + r[3] || pix[i] != old) continue; pix[i] = c; if (x > 0) q.add(i - 1); if (x < 63) q.add(i + 1); if (y > 0) q.add(i - 64); if (y < 63) q.add(i + 64); }
    }
    private static float[] hsv(int c) { float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f, mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b)), d = mx - mn, h = d == 0 ? 0 : mx == r ? ((g - b) / d + 6) % 6 : mx == g ? (b - r) / d + 2 : (r - g) / d + 4; return new float[]{h / 6, mx == 0 ? 0 : d / mx, mx}; }
    private boolean slide(double mx) { hsv[strip] = (float) Mth.clamp((mx - cx()) / 193, 0, strip == 0 ? .999 : 1); color = 0xFF000000 | Mth.hsvToRgb(hsv[0], hsv[1], hsv[2]); if (tool > 1) { tool = 0; rebuildWidgets(); } return true; }
    private int pal(double x, double y) { for (int i = 0; i < 20; i++) { int a = cx() + i % 10 * 20, b = py + 28 + i / 10 * 16; if (x >= a && x < a + 16 && y >= b && y < b + 13) return i; } return -1; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) {
        lx = e.x(); ly = e.y(); if (e.x() >= vx() && e.x() < vx() + vw() && e.y() >= vy() && e.y() < vy() + vh()) { var h = e.button() == 0 ? at(lx, ly) : null; if (h != null) { if (tool != 3) remember(); mode = 1; paint(h); } else mode = 2; return true; }
        int p = pal(lx, ly); if (p >= 0) { color = 0xFF000000 | PAL[p]; hsv = hsv(color); if (tool > 1) { tool = 0; rebuildWidgets(); } return true; } for (int i = 0; i < 3; i++) if (lx >= cx() && lx < cx() + 194 && ly >= py + 63 + i * 14 && ly < py + 74 + i * 14) { strip = i; return slide(lx); } return super.mouseClicked(e, d);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) {
        if (strip >= 0) return slide(e.x()); if (mode == 2) { ry += (float) (e.x() - lx) * 1.4f; rx = Mth.clamp(rx - (float) (e.y() - ly) * 1.4f, -85, 85); lx = e.x(); ly = e.y(); return true; }
        if (mode == 1) { int n = (int) Math.max(1, Math.hypot(e.x() - lx, e.y() - ly)); if (tool != 1) for (int i = 1; i <= n; i++) paint(at(lx + (e.x() - lx) * i / n, ly + (e.y() - ly) * i / n)); lx = e.x(); ly = e.y(); return true; } return super.mouseDragged(e, a, b);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) { mode = 0; strip = -1; return super.mouseReleased(e); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { zoom = Mth.clamp(zoom + (float) v * .1f, .6f, 2.2f); return true; }
    @Override public void removed() { if (dyn != null) { minecraft.getTextureManager().release(tex); dyn = null; } super.removed(); }
    private void upload() { NativeImage i = dyn.getPixels(); for (int k = 0; k < 4096; k++) i.setPixel(k % 64, k / 64, pix[k]); if (hover != null && tool != 3) { int k = hover.v() * 64 + hover.u(); i.setPixel(hover.u(), hover.v(), tool == 2 ? Draw.BAD : Draw.mix(pix[k] >>> 24 == 0 ? 0xFFFFFFFF : pix[k] | 0xFF000000, color, .6f)); } dyn.upload(); dirty = false; shown = hover; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); int x = vx(), y = vy(), w = vw(), h = vh(); g.fillGradient(x, y, x + w, y + h, 0xFF2A3140, 0xFF12151C); Draw.side(g, x, y + h - 1, w, 1, Draw.ACCENT, Draw.ACCENT2); hover = mode == 2 ? null : at(mx, my); if (dirty || !Objects.equals(hover == null ? null : hover.u() * 64 + hover.v(), shown == null ? null : shown.u() * 64 + shown.v())) if (dyn != null) upload();
        PlayerModel m = slim ? thin : wide; for (var q : List.of(m.hat, m.jacket, m.leftSleeve, m.rightSleeve, m.leftPants, m.rightPants)) q.visible = outer; if (dyn != null) g.submitSkinRenderState(m, tex, scale(), rx, ry, pivot(), x, y, x + w, y + h);
        int s = pal(mx, my); for (int i = 0; i < 20; i++) { int a = cx() + i % 10 * 20, b = py + 28 + i / 10 * 16; if (i == s || (color & 0xFFFFFF) == PAL[i]) Draw.round(g, a - 1, b - 1, 18, 15, 0xFFFFFFFF); Draw.round(g, a, b, 16, 13, 0xFF000000 | PAL[i]); }
        for (int i = 0; i < 3; i++) { int b = py + 63 + i * 14; if (i == 0) for (int k = 0; k < 6; k++) Draw.side(g, cx() + 194 * k / 6, b, 194 * (k + 1) / 6 - 194 * k / 6, 11, 0xFF000000 | Mth.hsvToRgb(k / 6f, 1, 1), 0xFF000000 | Mth.hsvToRgb((k + 1) / 6f % 1, 1, 1)); else Draw.side(g, cx(), b, 194, 11, 0xFF000000 | Mth.hsvToRgb(hsv[0], i == 1 ? 0 : hsv[1], i == 1 ? hsv[2] : 0), 0xFF000000 | Mth.hsvToRgb(hsv[0], i == 1 ? 1 : hsv[1], i == 1 ? hsv[2] : 1)); int k = cx() + Math.round(193 * hsv[i]); g.fill(k - 2, b - 1, k + 3, b + 12, 0xFF101318); g.fill(k - 1, b, k + 2, b + 11, 0xFFFFFFFF); }
        Draw.round(g, cx(), py + ph - 24, 18, 18, 0xFFFFFFFF); Draw.round(g, cx() + 1, py + ph - 23, 16, 16, color); g.drawString(font, "Farbe", cx() + 23, py + ph - 19, Draw.MUTED, false);
        g.drawString(font, font.plainSubstrByWidth(hover != null ? boxes().get(hover.box()).name() : info, w), x, py + ph - 20, hover != null ? Draw.ACCENT : Draw.SOFT, false);
    }
}
