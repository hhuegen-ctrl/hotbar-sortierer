package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import java.util.*;
/** Fadenkreuz malen: links klicken malt, rechts klicken radiert. */
class CrossScreen extends Panel {
    static final int CELL = 11; private static char color = '0'; private static boolean mirror = true; private static int preset = -1; private final Deque<String> undo = new ArrayDeque<>(); private int stroke = -1, lx, ly;
    CrossScreen(Screen p) { super(p, "Fadenkreuz malen", 346, 236); }
    private int gx() { return px + 12; } private int gy() { return py + 30; } private int rx() { return px + 190; }
    @Override protected void init() {
        place(); int x = rx(), w = pw - 202; Config c = Config.get();
        addRenderableWidget(new Ui.Toggle(x - 4, py + 28, w + 8, "Benutzen", 0, () -> c.cross, v -> c.cross = v)); addRenderableWidget(new Ui.Toggle(x - 4, py + 45, w + 8, "Spiegeln", 0, () -> mirror, v -> mirror = v));
        addRenderableWidget(new Ui.Button(x, py + 146, 70, 16, "Vorlage", () -> { remember(); preset = (preset + 1) % Cross.NAMES.length; c.crossPix = Cross.preset(preset, color == '.' ? '0' : color); c.cross = true; Config.save(); }).accent());
        addRenderableWidget(new Ui.Button(x + 74, py + 146, 70, 16, "Größe", () -> { c.crossSize = (c.crossSize + 1) % Cross.SIZES.length; Config.save(); }));
        addRenderableWidget(new Ui.Button(x, py + 165, 70, 16, "Rückgängig", this::undo)); addRenderableWidget(new Ui.Button(x + 74, py + 165, 70, 16, "Alles weg", () -> { remember(); c.crossPix = Cross.empty(); Config.save(); }).danger());
        addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 26, 100, 18, "Fertig", this::onClose).accent());
    }
    private void remember() { undo.push(Config.get().crossPix); while (undo.size() > 40) undo.removeLast(); }
    void undo() { if (!undo.isEmpty()) { Config.get().crossPix = undo.pop(); Config.save(); } }
    private int cell(double v, int from) { int i = (int) Math.floor((v - from) / CELL); return i >= 0 && i < Cross.N ? i : -1; }
    private void dot(int x, int y, char c) { StringBuilder b = new StringBuilder(Config.get().crossPix); int m = Cross.N - 1; for (int k = 0; k < (mirror ? 4 : 1); k++) b.setCharAt(((k & 2) == 0 ? y : m - y) * Cross.N + ((k & 1) == 0 ? x : m - x), c); Config.get().crossPix = b.toString(); }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) {
        int x = cell(e.x(), gx()), y = cell(e.y(), gy()); if (x >= 0 && y >= 0 && e.button() < 2) { remember(); stroke = e.button(); lx = x; ly = y; dot(x, y, stroke == 1 ? '.' : color); Config.get().cross = true; return true; }
        int i = swatch(e.x(), e.y()); if (i >= 0) { color = i < Cross.CODES.length() ? Cross.CODES.charAt(i) : '.'; return true; } return super.mouseClicked(e, d);
    }
    /** Auch bei schneller Maus ohne Lücken. */
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) {
        if (stroke < 0) return super.mouseDragged(e, a, b); int x = cell(e.x(), gx()), y = cell(e.y(), gy()); if (x < 0 || y < 0) return true; int n = Math.max(1, Math.max(Math.abs(x - lx), Math.abs(y - ly))); for (int i = 1; i <= n; i++) dot(lx + Math.round((x - lx) * i / (float) n), ly + Math.round((y - ly) * i / (float) n), stroke == 1 ? '.' : color); lx = x; ly = y; return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) { if (stroke >= 0) { stroke = -1; Config.save(); } return super.mouseReleased(e); }
    private int swatch(double x, double y) { for (int i = 0; i < 11; i++) { int a = rx() + i % 6 * 24, b = py + 65 + i / 6 * 20; if (x >= a && x < a + 20 && y >= b && y < b + 17) return i; } return -1; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); String p = Config.get().crossPix; int x0 = gx(), y0 = gy(), s = CELL * Cross.N; g.fill(x0 - 1, y0 - 1, x0 + s + 1, y0 + s + 1, Draw.alpha(Draw.ACCENT, .6f)); int hx = cell(mx, x0), hy = cell(my, y0);
        for (int y = 0; y < Cross.N; y++) for (int x = 0; x < Cross.N; x++) { char c = p.charAt(y * Cross.N + x); int a = x0 + x * CELL, b = y0 + y * CELL; g.fill(a, b, a + CELL, b + CELL, x == 7 || y == 7 ? 0xFF262C36 : 0xFF181C23); g.fill(a, b, a + CELL - 1, b + CELL - 1, c == '.' ? x == 7 || y == 7 ? 0xFF2E3541 : 0xFF21262F : Cross.rgb(c)); if (x == hx && y == hy) g.renderOutline(a, b, CELL - 1, CELL - 1, 0xFFFFFFFF); }
        for (int i = 0; i < 11; i++) { int a = rx() + i % 6 * 24, b = py + 65 + i / 6 * 20; char c = i < 10 ? Cross.CODES.charAt(i) : '.'; if (c == color) Draw.round(g, a - 1, b - 1, 22, 19, 0xFFFFFFFF); Draw.round(g, a, b, 20, 17, c == '.' ? 0xFF2A303A : Cross.rgb(c)); if (c == '.') for (int k = 0; k < 9; k++) g.fill(a + 6 + k, b + 4 + k, a + 7 + k, b + 5 + k, 0xFFFF6B6B); if (c == 'a') g.drawCenteredString(font, "D", a + 10, b + 5, 0xFF101318); }
        int bx = rx(), by = py + 107; g.fill(bx, by, bx + 48, by + 34, 0xFF7FB2FF); g.fill(bx + 48, by, bx + 96, by + 34, 0xFF5B8C3E); g.fill(bx + 96, by, bx + 144, by + 34, 0xFF15181D); float z = Cross.SIZES[Config.get().crossSize]; for (int i = 0; i < 3; i++) Cross.draw(g, bx + 24 + i * 48, by + 17, z);
        g.drawCenteredString(font, "Links malen, rechts radieren", x0 + s / 2, y0 + s + 4, Draw.MUTED); g.drawString(font, "Größe " + Math.round(z * 100) + " %" + (preset >= 0 ? "  •  " + Cross.NAMES[preset] : ""), rx(), py + 186, Draw.MUTED, false);
    }
}
