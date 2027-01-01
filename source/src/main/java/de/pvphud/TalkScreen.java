package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.*;
import java.util.*;
class TalkScreen extends Panel {
    private static String to = ""; private String text = "", info = ""; private int off; private EditBox box;
    TalkScreen(Screen p) { super(p, "Freunde-Chat", 320, 244); Talk.unread = 0; }
    private Friends.Friend friend() { for (var f : Friends.data().list) if (!to.isEmpty() && f.code.equals(to)) return f; return null; }
    @Override protected void init() {
        ph = Math.min(244, height - 6); place(); if (friend() == null) to = ""; int x = px + 10, i = 0; List<String[]> l = new ArrayList<>(); l.add(new String[]{"", "Alle"}); for (var f : Friends.data().list) if (!f.code.isEmpty() && !f.name.isEmpty()) l.add(new String[]{f.code, f.name});
        for (String[] s : l) { if (i++ >= 6) break; int w = Math.min(72, font.width(s[1]) + 12); if (x + w > px + pw - 10) break; var b = new Ui.Button(x, py + 28, w, 16, font.plainSubstrByWidth(s[1], w - 8), () -> { to = s[0]; off = 0; info = ""; rebuildWidgets(); }); addRenderableWidget(s[0].equals(to) ? b.accent() : b); x += w + 4; }
        box = new EditBox(font, px + 10, py + ph - 48, pw - 90, 18, Component.literal("Nachricht")); box.setMaxLength(200); box.setValue(text); box.setHint(Component.literal("Nachricht …").withColor(0x6B7280)); box.setResponder(s -> text = s); addRenderableWidget(box); setInitialFocus(box);
        addRenderableWidget(new Ui.Button(px + pw - 76, py + ph - 48, 66, 18, "Senden", this::send).accent()); addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 24, 100, 18, "Zurück", this::onClose));
    }
    private void send() { String s = Talk.send(friend(), text); info = s == null ? "" : s; if (s == null) { text = ""; off = 0; box.setValue(""); } }
    @Override public boolean keyPressed(KeyEvent e) { if (box.isFocused() && (e.key() == 257 || e.key() == 335)) { send(); return true; } return super.keyPressed(e); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off = Math.max(0, off + (int) Math.signum(v) * 2); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); int top = py + 50, bot = py + ph - 66, max = Math.max(1, (bot - top - 6) / 10); Draw.round(g, px + 10, top - 2, pw - 20, bot - top + 4, 0x60000000); List<net.minecraft.util.FormattedCharSequence> l = new ArrayList<>();
        for (var m : Talk.lines) { if (!to.isEmpty() && !m.code().equals(to) && !(m.mine() && m.code().isEmpty())) continue; l.addAll(font.split(Component.literal(m.name() + ": ").withColor(m.mine() ? Draw.ACCENT & 0xFFFFFF : 0x7BE38B).append(Component.literal(m.text()).withColor(0xF2F4F7)), pw - 32)); }
        off = Math.min(off, Math.max(0, l.size() - max)); int from = Math.max(0, l.size() - max - off); for (int i = 0; i < max && from + i < l.size(); i++) g.drawString(font, l.get(from + i), px + 16, top + 3 + i * 10, 0xFFFFFFFF, false);
        if (l.isEmpty()) g.drawCenteredString(font, "Noch keine Nachrichten", px + pw / 2, top + (bot - top) / 2 - 4, Draw.MUTED); String s = info.isEmpty() ? Talk.online().size() + (Talk.online().size() == 1 ? " Freund" : " Freunde") + " online, verschlüsselt" : info; g.drawString(font, s, px + 12, py + ph - 60, info.isEmpty() ? Draw.MUTED : 0xFFFFD54F, false);
    }
}
