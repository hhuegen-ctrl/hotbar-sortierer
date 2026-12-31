package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
/** Platz und Größe einer Anzeige. x/y sind Anteile (0 = links/oben, 1 = rechts/unten), damit es in jeder Fenstergröße passt. */
public class Layout {
    static final int M = 4; static final float MIN = .5f, MAX = 2.5f;
    public float x, y, scale = 1;
    transient int w = 1, h = 1, sw, sh, minY; transient float s = 1;
    Layout() {} Layout(float x, float y) { this.x = x; this.y = y; }
    void begin(GuiGraphics g, int w, int h, int minY) {
        this.w = w; this.h = h; sw = g.guiWidth(); sh = g.guiHeight(); this.minY = minY; fix();
        s = Math.min(scale, Math.min((sw - 2f * M) / w, (sh - 2f * M) / h));
        g.pose().pushMatrix(); g.pose().translate(left(), top()); g.pose().scale(s, s);
    }
    void fix() { if (!(scale >= MIN)) scale = Math.abs(scale) > 0 ? MIN : 1; scale = Math.min(MAX, scale); x = !(x >= 0) ? 0 : Math.min(1, x); y = !(y >= 0) ? 0 : Math.min(1, y); }
    float left() { return Math.round(M + x * Math.max(0, sw - 2 * M - w * s)); }
    float top() { float t = M + y * Math.max(0, sh - 2 * M - h * s); return Math.round(left() < 160 ? Math.max(t, M + minY) : t); }
    boolean inside(double mx, double my) { return mx >= left() && mx < left() + w * s && my >= top() && my < top() + h * s; }
    void moveTo(double l, double t) { double fx = sw - 2 * M - w * s, fy = sh - 2 * M - h * s; if (fx > 0) x = (float) ((l - M) / fx); if (fy > 0) y = (float) ((t - M) / fy); x = Math.max(0, Math.min(1, x)); y = Math.max(0, Math.min(1, y)); }
    void zoom(int steps) { scale = Math.max(MIN, Math.min(MAX, Math.round((scale + steps * .1f) * 10) / 10f)); s = scale; }
}
