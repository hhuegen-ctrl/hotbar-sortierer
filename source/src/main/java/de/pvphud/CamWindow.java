package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.lwjgl.glfw.*;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryUtil;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
/** Die Kameras in einem eigenen Fenster, zum Beispiel auf dem zweiten Bildschirm. Zeichnet nur fertige Bilder, steuert nichts im Spiel. */
public final class CamWindow {
    private static long win; private static GLCapabilities caps; private static int prog, vao, uRect, uUv, uMode, uColor; private static final Map<String, int[]> texts = new HashMap<>(); static int big = -1, frames; static String error = ""; private static long lastDraw; private static double mx, my;
    static boolean on() { return win != 0; }
    public static boolean focused() { return win != 0 && GLFW.glfwGetWindowAttrib(win, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE; }
    static void toggle() { if (on()) close(); else open(); }
    static void open() {
        if (on()) return; Minecraft mc = Minecraft.getInstance(); long main = mc.getWindow().handle(); Config c = Config.get(); GLCapabilities old = GL.getCapabilities(); error = "";
        try {
            GLFW.glfwDefaultWindowHints(); GLFW.glfwWindowHint(GLFW.GLFW_CLIENT_API, GLFW.GLFW_OPENGL_API); GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3); GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 3); GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE); GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT, 1); GLFW.glfwWindowHint(GLFW.GLFW_FOCUS_ON_SHOW, 0); GLFW.glfwWindowHint(GLFW.GLFW_FOCUSED, 0); GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, 0);
            win = GLFW.glfwCreateWindow(c.camBox[2], c.camBox[3], "PvP-Mod Kameras", 0, main); GLFW.glfwDefaultWindowHints(); if (win == 0) { error = "Das Fenster ging nicht auf"; return; } GLFW.glfwSetWindowSizeLimits(win, 320, 200, -1, -1); place(main, c);
            GLFW.glfwMakeContextCurrent(win); caps = GL.createCapabilities(); GLFW.glfwSwapInterval(0); setup(); GLFW.glfwShowWindow(win); GLFW.glfwSetCursorPosCallback(win, (w, x, y) -> { mx = x; my = y; }); GLFW.glfwSetMouseButtonCallback(win, (w, b, a, m) -> { if (b == 0 && a == GLFW.GLFW_PRESS) click(); }); big = -1;
        } catch (RuntimeException | LinkageError e) { error = "Das Fenster ging nicht auf"; PvpMod.LOG.warn("Kamera-Fenster", e); GLFW.glfwMakeContextCurrent(main); GL.setCapabilities(old); kill(); } finally { GLFW.glfwMakeContextCurrent(main); GL.setCapabilities(old); }
    }
    /** Beim ersten Mal auf den zweiten Bildschirm, danach immer dorthin, wo es zuletzt war. */
    private static void place(long main, Config c) {
        var ms = GLFW.glfwGetMonitors(); int[] x = new int[1], y = new int[1], w = new int[1], h = new int[1]; List<int[]> l = new ArrayList<>(); if (ms != null) for (int i = 0; i < ms.limit(); i++) { GLFW.glfwGetMonitorWorkarea(ms.get(i), x, y, w, h); l.add(new int[]{x[0], y[0], w[0], h[0]}); }
        if (c.camBox[0] != Integer.MIN_VALUE) for (int[] m : l) if (c.camBox[0] + 60 >= m[0] && c.camBox[0] + 60 < m[0] + m[2] && c.camBox[1] >= m[1] - 5 && c.camBox[1] + 20 < m[1] + m[3]) { GLFW.glfwSetWindowPos(win, c.camBox[0], c.camBox[1]); return; }
        GLFW.glfwGetWindowPos(main, x, y); GLFW.glfwGetWindowSize(main, w, h); int a = x[0] + w[0] / 2, b = y[0] + h[0] / 2; for (int[] m : l) if (!(a >= m[0] && a < m[0] + m[2] && b >= m[1] && b < m[1] + m[3])) { GLFW.glfwSetWindowPos(win, m[0] + Math.max(0, (m[2] - c.camBox[2]) / 2), m[1] + Math.max(30, (m[3] - c.camBox[3]) / 2)); return; }
    }
    static void close() { if (win == 0) return; int[] x = new int[1], y = new int[1], w = new int[1], h = new int[1]; if (GLFW.glfwGetWindowAttrib(win, GLFW.GLFW_ICONIFIED) == 0 && GLFW.glfwGetWindowAttrib(win, GLFW.GLFW_MAXIMIZED) == 0) { GLFW.glfwGetWindowPos(win, x, y); GLFW.glfwGetWindowSize(win, w, h); Config.get().camBox = new int[]{x[0], y[0], w[0], h[0]}; Config.save(); } kill(); }
    private static void kill() { if (win != 0) { Callbacks.glfwFreeCallbacks(win); GLFW.glfwDestroyWindow(win); } win = 0; for (int[] t : texts.values()) if (t != FAIL) GL11C.glDeleteTextures(t[0]); texts.clear(); if (prog != 0) { GL20C.glDeleteProgram(prog); prog = 0; } caps = null; }
    private static void click() { var l = Cams.list(); if (big >= 0) { big = -1; return; } int[] w = new int[1], h = new int[1]; GLFW.glfwGetWindowSize(win, w, h); int[] g = grid(l.size(), w[0], h[0]); for (int i = 0; i < l.size(); i++) { int x = g[3] + i % g[0] * (g[1] + 8), y = g[4] + i / g[0] * (g[2] + 8); if (mx >= x && mx < x + g[1] && my >= y && my < y + g[2]) big = i; } }
    private static float aspect() { var w = Minecraft.getInstance().getWindow(); return w.getWidth() / (float) Math.max(1, w.getHeight()); }
    /** Spalten, Breite, Höhe, Rand links, Rand oben. */
    static int[] grid(int n, int w, int h) { n = Math.max(1, n); int bw = 1, bc = 1; for (int c = 1; c <= 5; c++) { int r = (n + c - 1) / c, a = (w - 16 - (c - 1) * 8) / c; a = Math.min(a, (int) ((h - 16 - (r - 1) * 8) / (float) r * aspect())); if (a > bw) { bw = a; bc = c; } } int r = (n + bc - 1) / bc, bh = Math.round(bw / aspect()); return new int[]{bc, bw, bh, (w - bc * bw - (bc - 1) * 8) / 2, (h - r * bh - (r - 1) * 8) / 2}; }
    private static void setup() {
        int v = GL20C.glCreateShader(GL20C.GL_VERTEX_SHADER), f = GL20C.glCreateShader(GL20C.GL_FRAGMENT_SHADER); GL20C.glShaderSource(v, "#version 330 core\nuniform vec4 rect;uniform vec4 uv;out vec2 t;void main(){vec2 p=vec2(gl_VertexID&1,gl_VertexID>>1);t=mix(uv.xy,uv.zw,p);gl_Position=vec4(mix(rect.xy,rect.zw,p),0,1);}"); GL20C.glShaderSource(f, "#version 330 core\nuniform sampler2D s;uniform int mode;uniform vec4 color;in vec2 t;out vec4 o;void main(){vec4 c=texture(s,t);o=mode==0?vec4(c.rgb*color.rgb,1):mode==1?c*color:color;}"); GL20C.glCompileShader(v); GL20C.glCompileShader(f); prog = GL20C.glCreateProgram(); GL20C.glAttachShader(prog, v); GL20C.glAttachShader(prog, f); GL20C.glLinkProgram(prog); if (GL20C.glGetProgrami(prog, GL20C.GL_LINK_STATUS) == 0) throw new IllegalStateException(GL20C.glGetProgramInfoLog(prog)); GL20C.glDeleteShader(v); GL20C.glDeleteShader(f);
        vao = GL30C.glGenVertexArrays(); uRect = GL20C.glGetUniformLocation(prog, "rect"); uUv = GL20C.glGetUniformLocation(prog, "uv"); uMode = GL20C.glGetUniformLocation(prog, "mode"); uColor = GL20C.glGetUniformLocation(prog, "color");
    }
    /** Nach jedem Spielbild: neu zeichnen, sobald eine Kamera ein neues Bild hat. */
    public static void frame() { if (win == 0 || !Cams.fresh || Util.getMillis() - lastDraw < 12) return; draw(Minecraft.getInstance()); }
    /** Mindestens 20-mal pro Sekunde, damit Uhr und Lämpchen laufen. */
    static void tick(Minecraft mc) { if (win != 0 && Util.getMillis() - lastDraw >= 45) draw(mc); }
    private static void draw(Minecraft mc) {
        lastDraw = Util.getMillis(); Cams.fresh = false;
        if (win == 0) return; if (GLFW.glfwWindowShouldClose(win)) { close(); return; } if (GLFW.glfwGetWindowAttrib(win, GLFW.GLFW_ICONIFIED) != 0) return; long main = mc.getWindow().handle(); GLCapabilities old = GL.getCapabilities(); GL11C.glFlush();
        try { GLFW.glfwMakeContextCurrent(win); GL.setCapabilities(caps); paint(mc); GLFW.glfwSwapBuffers(win); frames++; } catch (RuntimeException e) { PvpMod.LOG.warn("Kamera-Fenster", e); error = "Das Fenster wurde geschlossen"; GLFW.glfwMakeContextCurrent(main); GL.setCapabilities(old); kill(); } finally { GLFW.glfwMakeContextCurrent(main); GL.setCapabilities(old); }
    }
    private static int W, H; private static boolean wantShot; static BufferedImage shot;
    static void grab() { wantShot = true; shot = null; }
    private static void paint(Minecraft mc) {
        int[] w = new int[1], h = new int[1]; GLFW.glfwGetFramebufferSize(win, w, h); W = Math.max(1, w[0]); H = Math.max(1, h[0]); GL11C.glViewport(0, 0, W, H); GL11C.glClearColor(.043f, .051f, .07f, 1); GL11C.glClear(GL11C.GL_COLOR_BUFFER_BIT); GL11C.glDisable(GL11C.GL_DEPTH_TEST); GL11C.glEnable(GL11C.GL_BLEND); GL11C.glBlendFunc(GL11C.GL_SRC_ALPHA, GL11C.GL_ONE_MINUS_SRC_ALPHA); GL20C.glUseProgram(prog); GL30C.glBindVertexArray(vao); GL13C.glActiveTexture(GL13C.GL_TEXTURE0); GL33C.glBindSampler(0, 0);
        if (mc.level == null || mc.player == null || !Cams.allowed()) { center(mc.level == null ? "Gerade keine Welt offen" : Cams.locked() ? "Auf HugoSMP gesperrt" : "Kameras sind hier ausgeschaltet", W / 2, H / 2 - 12); } else { var l = Cams.list(); if (big >= l.size()) big = -1; if (l.isEmpty()) center("Noch keine Kamera aufgestellt", W / 2, H / 2 - 12); else if (big >= 0) { float a = aspect(); int bw = Math.min(W, Math.round(H * a)), bh = Math.round(bw / a); tile(l.get(big), (W - bw) / 2, (H - bh) / 2, bw, bh); } else { int[] g = grid(l.size(), W, H); for (int i = 0; i < l.size(); i++) tile(l.get(i), g[3] + i % g[0] * (g[1] + 8), g[4] + i / g[0] * (g[2] + 8), g[1], g[2]); } }
        if (wantShot) { wantShot = false; var b = MemoryUtil.memAlloc(W * H * 4); GL11C.glReadPixels(0, 0, W, H, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, b); var im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int k = (y * W + x) * 4; im.setRGB(x, H - 1 - y, (b.get(k) & 255) << 16 | (b.get(k + 1) & 255) << 8 | b.get(k + 2) & 255); } MemoryUtil.memFree(b); shot = im; }
    }
    private static void tile(Cams.Cam c, int x, int y, int w, int h) {
        rect(x - 1, y - 1, w + 2, h + 2, 0x50FFFFFF); rect(x, y, w, h, 0xFF05070A); String no = Cams.problem(c); var t = Cams.tex(c); if (t != null) { GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, t.gl()); GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_LINEAR); GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_LINEAR); float d = no == null ? 1 : .45f; quad(x, y, w, h, 0, d, d, d, 1, t.flip()); }
        rect(x, y + h - 26, w, 26, 0xA0000000); text(c.name, x + 8, y + h - 24, 0xFFFFFFFF); if (no == null) { if (Util.getMillis() / 500 % 2 == 0) rect(x + 10, y + 12, 9, 9, 0xFFFF4D4D); text("LIVE", x + 26, y + 5, 0xFFFFFFFF); } else { center(no, x + w / 2, y + h / 2 - 24); center(Cams.ago(c), x + w / 2, y + h / 2); }
    }
    private static void quad(int x, int y, int w, int h, int mode, float r, float g, float b, float a, boolean up) { GL20C.glUniform4f(uRect, x * 2f / W - 1, 1 - y * 2f / H, (x + w) * 2f / W - 1, 1 - (y + h) * 2f / H); GL20C.glUniform4f(uUv, 0, up ? 1 : 0, 1, up ? 0 : 1); GL20C.glUniform1i(uMode, mode); GL20C.glUniform4f(uColor, r, g, b, a); GL11C.glDrawArrays(GL11C.GL_TRIANGLE_STRIP, 0, 4); }
    private static void rect(int x, int y, int w, int h, int c) { quad(x, y, w, h, 2, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, (c >>> 24) / 255f, false); }
    private static void center(String s, int x, int y) { int[] t = make(s); if (t != null) text(s, x - t[1] / 2, y, 0xFFFFFFFF); }
    private static void text(String s, int x, int y, int c) { int[] t = make(s); if (t == null) return; GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, t[0]); quad(x, y, t[1], t[2], 1, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1, false); }
    private static final int[] FAIL = new int[3];
    private static int[] make(String s) {
        int[] t = texts.get(s); if (t != null) return t == FAIL ? null : t; if (texts.size() > 80) { for (int[] o : texts.values()) if (o != FAIL) GL11C.glDeleteTextures(o[0]); texts.clear(); }
        try { Font f = new Font(Font.SANS_SERIF, Font.BOLD, 16); var g0 = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics(); var fm = g0.getFontMetrics(f); int w = Math.max(1, fm.stringWidth(s) + 4), h = fm.getHeight() + 2; g0.dispose(); var im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); var g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); g.setFont(f); g.setColor(new Color(0, 0, 0, 190)); g.drawString(s, 2, fm.getAscent() + 2); g.setColor(Color.WHITE); g.drawString(s, 1, fm.getAscent() + 1); g.dispose();
            var b = MemoryUtil.memAlloc(w * h * 4); for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int c = im.getRGB(x, y); b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24)); } b.flip(); int id = GL11C.glGenTextures(); GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, id); GL11C.glPixelStorei(GL11C.GL_UNPACK_ALIGNMENT, 1); GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_LINEAR); GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_LINEAR); GL11C.glTexImage2D(GL11C.GL_TEXTURE_2D, 0, GL11C.GL_RGBA8, w, h, 0, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, b); MemoryUtil.memFree(b); t = new int[]{id, w, h}; } catch (RuntimeException | LinkageError e) { PvpMod.LOG.warn("Schrift im Kamera-Fenster", e); t = FAIL; }
        texts.put(s, t); return t == FAIL ? null : t;
    }
}
