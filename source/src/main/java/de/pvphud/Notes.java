package de.pvphud;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
/** Notizblock, für jeden Server und jede Welt getrennt. */
class Notes extends Panel {
    static class Data { String text = ""; } private static final int MAX = 3000; private final java.nio.file.Path file; String text;
    static java.nio.file.Path file() { return Config.DIR.resolve("notizen").resolve(Waypoints.worldKey() + ".json"); }
    static String read() { Data d = Config.read(file(), Data.class); return d == null || d.text == null ? "" : d.text.length() > MAX ? d.text.substring(0, MAX) : d.text; }
    static int lines() { String s = net.minecraft.client.Minecraft.getInstance().level == null ? "" : read(); return s.isBlank() ? 0 : (int) s.lines().filter(x -> !x.isBlank()).count(); }
    Notes(Screen p) { super(p, "Notizblock", 330, 244); file = file(); text = read(); }
    @Override protected void init() {
        ph = Math.min(244, height - 6); place(); MultiLineEditBox b = MultiLineEditBox.builder().setX(px + 12).setY(py + 40).setPlaceholder(Component.literal("Schreib hier alles auf, was du nicht vergessen willst …").withColor(0x6B7280)).build(font, pw - 24, ph - 74, Component.literal("Notiz")); b.setCharacterLimit(MAX); b.setValue(text); b.setValueListener(s -> text = s); addRenderableWidget(b); setInitialFocus(b);
        addRenderableWidget(new Ui.Button(px + pw / 2 - 50, py + ph - 26, 100, 18, "Fertig", this::onClose).accent());
    }
    /** Speichert immer beim Schließen, auch wenn man stirbt oder rausfliegt. */
    @Override public void removed() { Data d = new Data(); d.text = text; Config.write(file, d); super.removed(); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); String ip = Waypoints.serverIp(); g.drawString(font, font.plainSubstrByWidth(minecraft.hasSingleplayerServer() || ip == null ? "Nur für diese Welt" : "Nur für " + ip, pw - 24), px + 12, py + 28, Draw.MUTED, false); }
}
