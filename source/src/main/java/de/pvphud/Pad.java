package de.pvphud;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.*;
/** Spielen mit dem Controller. Jeder Knopf macht genau das, was du drückst, nichts läuft von selbst. */
final class Pad {
    private static final boolean[] old = new boolean[17]; private static boolean active; static GLFWGamepadState test; private static double cx, cy; private static long last;
    static String name() { for (int i = 0; i < 16; i++) if (GLFW.glfwJoystickIsGamepad(i)) { String s = GLFW.glfwGetGamepadName(i); return s == null ? "Controller" : s; } return null; }
    private static float dead(float f) { return Math.abs(f) < .18f ? 0 : (f - Math.signum(f) * .18f) / .82f; }
    private static void key(KeyMapping k, boolean now, boolean was) { if (now == was) return; InputConstants.Key q = InputConstants.getKey(k.saveString()); k.setDown(now); if (now && q != InputConstants.UNKNOWN) KeyMapping.click(q); }
    /** Einmal je Bild, damit die Kamera weich läuft. */
    static void frame(Minecraft mc) {
        if (!Config.get().pad || mc.player == null && mc.screen == null) return; long t = System.nanoTime(); float dt = Math.min(.05f, (t - last) / 1e9f); last = t;
        try (GLFWGamepadState s = test != null ? null : GLFWGamepadState.malloc()) { GLFWGamepadState q = test; if (q == null) { boolean ok = false; for (int i = 0; i < 16 && !ok; i++) ok = GLFW.glfwJoystickIsGamepad(i) && GLFW.glfwGetGamepadState(i, s); if (!ok) { if (active) release(mc); return; } q = s; } run(mc, q, dt); }
    }
    private static void release(Minecraft mc) { active = false; java.util.Arrays.fill(old, false); var o = mc.options; for (KeyMapping k : new KeyMapping[]{o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keySprint, o.keyAttack, o.keyUse}) k.setDown(false); }
    private static void run(Minecraft mc, GLFWGamepadState s, float dt) {
        float lx = dead(s.axes(0)), ly = dead(s.axes(1)), rx = dead(s.axes(2)), ry = dead(s.axes(3)); boolean lt = s.axes(4) > .2f, rt = s.axes(5) > .2f; boolean[] b = new boolean[17]; for (int i = 0; i < 15; i++) b[i] = s.buttons(i) == 1; b[15] = lt; b[16] = rt; var o = mc.options; boolean any = lx != 0 || ly != 0 || rx != 0 || ry != 0; for (boolean x : b) any |= x;
        if (mc.screen != null) { if (active) { var k = b.clone(); release(mc); System.arraycopy(k, 0, old, 0, 17); } menu(mc, b, lx, ly, dt); System.arraycopy(b, 0, old, 0, 17); return; }
        if (any) active = true; if (!active) return; float sp = 210 * dt * (float) (.4 + mc.options.sensitivity().get()); if (rx != 0 || ry != 0) mc.player.turn(rx * Math.abs(rx) * sp / .15f, ry * Math.abs(ry) * sp * .7f / .15f);
        o.keyUp.setDown(ly < -.3f); o.keyDown.setDown(ly > .3f); o.keyLeft.setDown(lx < -.3f); o.keyRight.setDown(lx > .3f); if (b[9]) o.keySprint.setDown(true); else if (old[9]) o.keySprint.setDown(false);
        key(o.keyJump, b[0], old[0]); key(o.keyShift, b[1], old[1]); key(o.keySwapOffhand, b[2], old[2]); key(o.keyInventory, b[3], old[3]); key(o.keyUse, b[15], old[15]); key(o.keyAttack, b[16], old[16]); key(o.keyDrop, b[14], old[14]); key(o.keyTogglePerspective, b[11], old[11]); key(PvpMod.WHEEL, b[12], old[12]); key(PvpMod.MENU, b[13], old[13]);
        var inv = mc.player.getInventory(); if (b[4] && !old[4]) inv.setSelectedSlot(Math.floorMod(inv.getSelectedSlot() - 1, 9)); if (b[5] && !old[5]) inv.setSelectedSlot((inv.getSelectedSlot() + 1) % 9); if (b[7] && !old[7]) mc.pauseGame(false); System.arraycopy(b, 0, old, 0, 17);
    }
    /** In Menüs bewegt der linke Stick die Maus, A klickt, B geht zurück. */
    private static void menu(Minecraft mc, boolean[] b, float lx, float ly, float dt) {
        var w = mc.getWindow(); long h = w.handle(); if (lx != 0 || ly != 0) { double[] x = new double[1], y = new double[1]; GLFW.glfwGetCursorPos(h, x, y); GLFW.glfwSetCursorPos(h, Mth.clamp(x[0] + lx * 900 * dt, 0, w.getScreenWidth()), Mth.clamp(y[0] + ly * 900 * dt, 0, w.getScreenHeight())); }
        double gx = mc.mouseHandler.getScaledXPos(w), gy = mc.mouseHandler.getScaledYPos(w); for (int i = 0; i < 3; i += 2) if (b[i] != old[i] && mc.screen != null) { var e = new net.minecraft.client.input.MouseButtonEvent(gx, gy, new net.minecraft.client.input.MouseButtonInfo(i == 0 ? 0 : 1, 0)); if (b[i]) mc.screen.mouseClicked(e, false); else mc.screen.mouseReleased(e); } if (mc.screen != null && (b[1] && !old[1] || b[3] && !old[3])) mc.screen.onClose(); if (mc.screen != null && b[11]) mc.screen.mouseScrolled(gx, gy, 0, .3); if (mc.screen != null && b[13]) mc.screen.mouseScrolled(gx, gy, 0, -.3);
    }
}
