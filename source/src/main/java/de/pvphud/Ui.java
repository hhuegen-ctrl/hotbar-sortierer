package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import java.util.function.*;
final class Ui {
    static class Button extends AbstractWidget {
        final Runnable run; int base = 0xFF2A303A, hover = 0xFF39424F, text = Draw.TEXT; boolean grad; private long press; float knob = -1;
        /** Gibt beim Drücken kurz nach. */
        void squeeze(GuiGraphics g) { float p = Math.min(1, (net.minecraft.util.Util.getMillis() - press) / 220f), s = press == 0 || !Config.get().anim ? 1 : 1 - .09f * (float) Math.sin(p * Math.PI); g.pose().pushMatrix(); g.pose().translate(getX() + width / 2f, getY() + height / 2f); g.pose().scale(s, s); g.pose().translate(-getX() - width / 2f, -getY() - height / 2f); }
        Button(int x, int y, int w, int h, String t, Runnable r) { super(x, y, w, h, Component.literal(t)); run = r; }
        Button accent() { grad = true; return this; }
        Button danger() { base = 0xFF7A2E33; hover = 0xFF9B3A40; return this; }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) {
            squeeze(g); if (grad && active) { boolean h = isHoveredOrFocused(); Draw.grad(g, getX(), getY(), width, height, h ? Draw.hover() : Draw.dark(), h ? Draw.hover2() : Draw.dark2()); } else Draw.round(g, getX(), getY(), width, height, active ? (isHoveredOrFocused() ? hover : base) : 0xFF1C2027);
            g.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, active ? text : 0xFF6B7280); g.pose().popMatrix();
        }
        @Override public void onClick(MouseButtonEvent e, boolean d) { press = net.minecraft.util.Util.getMillis(); run.run(); }
        @Override public boolean keyPressed(KeyEvent e) { if (active && visible && e.isSelection()) { playDownSound(Minecraft.getInstance().getSoundManager()); run.run(); return true; } return false; }
        @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
    }
    /** Zeile mit Schalter rechts. */
    static class Toggle extends Button {
        final BooleanSupplier get; final int indent;
        Toggle(int x, int y, int w, String t, int indent, BooleanSupplier get, Consumer<Boolean> set) { super(x, y, w, 16, t, () -> { set.accept(!get.getAsBoolean()); Config.save(); }); this.get = get; this.indent = indent; }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) {
            var f = Minecraft.getInstance().font; boolean on = get.getAsBoolean();
            if (active && isHoveredOrFocused()) Draw.round(g, getX(), getY(), width, height, 0x20FFFFFF);
            g.drawString(f, getMessage(), getX() + 6 + indent, getY() + 4, !active ? 0xFF6B7280 : indent == 0 ? Draw.TEXT : 0xFFC5CBD3, false);
            int sx = getX() + width - 30, sy = getY() + 3;
            if (active && on) Draw.grad(g, sx, sy, 24, 10, Draw.hover2(), Draw.hover()); else Draw.round(g, sx, sy, 24, 10, active ? 0xFF4B5563 : 0xFF2A303A);
            if (knob < 0 || !Config.get().anim) knob = on ? 1 : 0; knob += ((on ? 1 : 0) - knob) * .3f; if (Math.abs((on ? 1 : 0) - knob) < .03f) knob = on ? 1 : 0; Draw.round(g, sx + 1 + Math.round(14 * knob), sy + 1, 8, 8, active ? 0xFFFFFFFF : 0xFF6B7280);
            String s = on ? "AN" : "AUS"; g.drawString(f, s, sx - 5 - f.width(s), getY() + 4, on && active ? Draw.ACCENT : 0xFF9AA3AF, false);
        }
    }
}
