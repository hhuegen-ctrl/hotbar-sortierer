package de.pvphud;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
/** Die eigene Welt als Modell zum Drehen. Nur in der eigenen Welt, weil man auch hineinschauen kann. */
class WorldModel extends Panel {
    static final int R = 5; SoftView.Scene scene; private boolean loading, working; private long asked; private float yaw = 35, pitch = 35, dist = 230; int cut = 400; private boolean drag, dirty = true, fine; private final Identifier id = PvpMod.id("weltmodell"); DynamicTexture tex; static int made; private int top = 400;
    WorldModel(Screen p) { super(p, "Deine Welt in 3D", 440, 290); }
    private int vx() { return px + 12; } private int vy() { return py + 28; } private int vw() { return pw - 24; } private int vh() { return ph - 58; }
    @Override protected void init() { pw = Math.min(440, width - 8); ph = Math.min(290, height - 4); place(); dirty = true; fine = false; int y = py + ph - 25; addRenderableWidget(new Ui.Button(px + 12, y, 100, 18, "Schicht runter", () -> cut(-4))); addRenderableWidget(new Ui.Button(px + 116, y, 90, 18, "Schicht hoch", () -> cut(4))); addRenderableWidget(new Ui.Button(px + 210, y, 70, 18, "Neu laden", () -> asked = 0)); addRenderableWidget(new Ui.Button(px + pw - 92, y, 80, 18, "Zurück", this::onClose).accent()); }
    private void cut(int d) { if (scene == null) return; if (cut > top) cut = top; cut += d; if (cut > top) cut = 400; cut = Math.max(scene.low() + 2, cut); change(); }
    private void change() { dirty = true; fine = false; }
    @Override public void tick() {
        var sv = minecraft.getSingleplayerServer(); if (sv == null || minecraft.player == null) { onClose(); return; } if (!loading && (asked == 0 || Util.getMillis() - asked > 6000 && !drag)) { loading = true; asked = Util.getMillis(); var p = minecraft.player.position(); String dim = Waypoints.dim(); sv.execute(() -> { SoftView.Scene s = null; try { for (var l : sv.getAllLevels()) if (l.dimension().identifier().toString().equals(dim)) s = new SoftView.Scene(l, p, minecraft, R, true); } catch (RuntimeException e) { PvpMod.LOG.warn("Weltmodell", e); } var x = s; minecraft.execute(() -> { loading = false; if (x != null) { scene = x; top = x.top(); dirty = true; } }); }); }
        if (scene == null || working || !dirty && fine) return; working = true; boolean low = dirty && (drag || !fine && made == 0); dirty = false; fine = !low; var s = scene; float y = yaw, q = pitch, d = dist, a = vw() / (float) vh(); int c = cut; Util.backgroundExecutor().execute(() -> { NativeImage im = null; try { im = s.model(y, q, d, low ? 220 : 480, a, c); } catch (RuntimeException e) { PvpMod.LOG.warn("Weltmodell", e); } var o = im; minecraft.execute(() -> { working = false; if (o == null) return; if (minecraft.screen != this) { o.close(); return; } if (tex != null) minecraft.getTextureManager().release(id); tex = new DynamicTexture(() -> "PvP-Mod Weltmodell", o); minecraft.getTextureManager().register(id, tex); made++; }); });
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { if (e.x() >= vx() && e.x() < vx() + vw() && e.y() >= vy() && e.y() < vy() + vh()) { drag = true; return true; } return super.mouseClicked(e, d); }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) { if (!drag) return super.mouseDragged(e, a, b); yaw += (float) a * .7f; pitch = Mth.clamp(pitch + (float) b * .6f, 5, 89); change(); return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { drag = false; fine = false; return super.mouseReleased(e); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { dist = Mth.clamp(dist * (v > 0 ? .88f : 1.14f), 40, 420); change(); return true; }
    @Override public void removed() { if (tex != null) { minecraft.getTextureManager().release(id); tex = null; } scene = null; asked = 0; super.removed(); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); g.fillGradient(vx(), vy(), vx() + vw(), vy() + vh(), 0xFF1B2230, 0xFF0B0D12); if (tex == null) g.drawCenteredString(font, "Deine Welt wird gebaut …", px + pw / 2, py + ph / 2, Draw.TEXT); else g.blit(id, vx(), vy(), vx() + vw(), vy() + vh(), 0, 1, 0, 1); String s = cut <= top ? "Abgeschnitten über Y " + cut : "Ziehen: drehen  •  Mausrad: näher"; g.drawString(font, s, px + pw - 12 - font.width(s), py + 11, Draw.MUTED, false); }
}
