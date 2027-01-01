package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.*;
import org.joml.*;
import java.util.*;
/** Umhang malen: links der Umhang, rechts man selbst von hinten. */
class CapeScreen extends Panel {
    static final int CELL = 11; private static final String[] NAMES = {"Verlauf", "Streifen", "Karo", "Herz", "Blitz", "Sterne"}; private static int color = 0xFFFFFFFF, preset = 0; private static boolean mirror; private final Deque<int[]> undo = new ArrayDeque<>(); private boolean stroke, spin; private int lx, ly; private float turn = 25; private double grab;
    CapeScreen(Screen p) { super(p, "Umhang malen", 380, 262); }
    private int gx() { return px + 12; } private int gy() { return py + 30; } private int mxp() { return px + 132; } private int vx() { return px + 262; }
    @Override protected void init() {
        ph = java.lang.Math.min(262, height - 4); place(); Config c = Config.get(); int x = mxp(), y = py + 118; addRenderableWidget(new Ui.Toggle(x - 4, y, 128, "Anziehen", 0, () -> c.cape, v -> c.cape = v)); addRenderableWidget(new Ui.Toggle(x - 4, y + 17, 128, "Spiegeln", 0, () -> mirror, v -> mirror = v));
        addRenderableWidget(new Ui.Button(x, y + 38, 120, 16, "Vorlage: " + NAMES[preset], () -> { remember(); preset = (preset + 1) % NAMES.length; Cape.pix = Cape.preset(preset); Cape.save(); rebuildWidgets(); }).accent()); addRenderableWidget(new Ui.Button(x, y + 57, 58, 16, "Rückgängig", () -> { if (!undo.isEmpty()) { Cape.pix = undo.pop(); Cape.save(); } })); addRenderableWidget(new Ui.Button(x + 62, y + 57, 58, 16, "Füllen", () -> { remember(); Arrays.fill(Cape.pix(), color); Cape.save(); })); addRenderableWidget(new Ui.Button(x, y + 76, 120, 16, "Meine Umhänge", () -> minecraft.setScreen(new CapeMore(this)))); addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Fertig", this::onClose).accent());
    }
    private void remember() { undo.push(Cape.pix().clone()); while (undo.size() > 40) undo.removeLast(); }
    private int cell(double v, int from, int n) { int i = (int) java.lang.Math.floor((v - from) / CELL); return i >= 0 && i < n ? i : -1; }
    void dot(int x, int y) { int[] p = Cape.pix(); p[y * 10 + x] = color; if (mirror) p[y * 10 + 9 - x] = color; }
    private int swatch(double x, double y) { for (int i = 0; i < 20; i++) { int a = mxp() + i % 5 * 24, b = py + 30 + i / 5 * 20; if (x >= a && x < a + 20 && y >= b && y < b + 16) return i; } return -1; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { int x = cell(e.x(), gx(), 10), y = cell(e.y(), gy(), 16); if (x >= 0 && y >= 0) { if (e.button() == 1) { color = Cape.pix()[y * 10 + x]; return true; } remember(); stroke = true; lx = x; ly = y; dot(x, y); Config.get().cape = true; Cape.save(); return true; } int s = swatch(e.x(), e.y()); if (s >= 0) { color = 0xFF000000 | SkinScreen.PAL[s]; return true; } if (e.x() > vx() && e.y() > py + 26 && e.y() < py + ph - 30) { spin = true; grab = e.x(); return true; } return super.mouseClicked(e, d); }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) { if (spin) { turn += (float) (e.x() - grab); grab = e.x(); return true; } if (!stroke) return super.mouseDragged(e, a, b); int x = cell(e.x(), gx(), 10), y = cell(e.y(), gy(), 16); if (x < 0 || y < 0) return true; int n = java.lang.Math.max(1, java.lang.Math.max(java.lang.Math.abs(x - lx), java.lang.Math.abs(y - ly))); for (int i = 1; i <= n; i++) dot(lx + java.lang.Math.round((x - lx) * i / (float) n), ly + java.lang.Math.round((y - ly) * i / (float) n)); lx = x; ly = y; Cape.save(); return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { stroke = spin = false; return super.mouseReleased(e); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); int[] p = Cape.pix(); int x0 = gx(), y0 = gy(), hx = cell(mx, x0, 10), hy = cell(my, y0, 16); g.fill(x0 - 1, y0 - 1, x0 + 10 * CELL + 1, y0 + 16 * CELL + 1, Draw.alpha(Draw.ACCENT, .6f)); for (int y = 0; y < 16; y++) for (int x = 0; x < 10; x++) { int a = x0 + x * CELL, b = y0 + y * CELL; g.fill(a, b, a + CELL, b + CELL, p[y * 10 + x]); if (x == hx && y == hy) g.renderOutline(a, b, CELL, CELL, 0xFFFFFFFF); }
        for (int i = 0; i < 20; i++) { int a = mxp() + i % 5 * 24, b = py + 30 + i / 5 * 20; if ((color & 0xFFFFFF) == SkinScreen.PAL[i]) Draw.round(g, a - 1, b - 1, 22, 18, 0xFFFFFFFF); Draw.round(g, a, b, 20, 16, 0xFF000000 | SkinScreen.PAL[i]); }
        int w = pw - 274, h = ph - 62; g.fillGradient(vx(), py + 30, vx() + w, py + 30 + h, 0xFF2A3140, 0xFF12151C); if (minecraft.player != null) { var st = (EntityRenderState) minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player).createRenderState(minecraft.player, 1); st.lightCoords = 15728880; st.shadowPieces.clear(); st.outlineColor = 0; if (st instanceof LivingEntityRenderState l) { l.bodyRot = turn; l.yRot = 0; l.xRot = 0; l.scale = 1; } if (st instanceof AvatarRenderState a) { a.capeFlap = 0; a.capeLean = 4; a.capeLean2 = 0; } st.nameTag = null; g.submitEntityRenderState(st, java.lang.Math.min(w / 1.2f, h / 2.3f), new Vector3f(0, st.boundingBoxHeight / 2 + .05f, 0), new Quaternionf().rotateZ((float) java.lang.Math.PI), new Quaternionf(), vx(), py + 30, vx() + w, py + 30 + h); } else Draw.center(g, font, "Nur in einer Welt", vx() + w / 2, py + 100, Draw.MUTED);
        Draw.center(g, font, "Ziehen: drehen", vx() + w / 2, py + ph - 30, Draw.MUTED); g.drawString(font, "Nur Freunde mit der Mod sehen ihn", x0, y0 + 16 * CELL + 5, Draw.MUTED, false);
    }
}
