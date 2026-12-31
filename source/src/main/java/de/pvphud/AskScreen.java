package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.function.Function;
/** Kleines Fenster mit einem Textfeld, Vorschlägen und ein oder zwei Knöpfen. Eine Aktion gibt null zurück, wenn alles geklappt hat, sonst die Fehlermeldung. */
class AskScreen extends Panel {
    record Act(String name, Function<String, String> run) {}
    final String hint; final int max; final List<String> tips; final List<Act> acts; String text = "", info;
    AskScreen(Screen p, String title, String info, String hint, int max, List<String> tips, Act... acts) { super(p, title, 260, tips.isEmpty() ? 118 : tips.size() > 3 ? 162 : 140); this.info = info; this.hint = hint; this.max = max; this.tips = tips; this.acts = List.of(acts); }
    @Override protected void init() {
        place(); EditBox b = new EditBox(font, px + 12, py + 44, pw - 24, 18, Component.literal(hint)); b.setMaxLength(max); b.setValue(text); b.setHint(Component.literal(hint).withColor(0x6B7280)); b.setResponder(s -> text = s); addRenderableWidget(b); setInitialFocus(b);
        for (int i = 0; i < Math.min(6, tips.size()); i++) { String t = tips.get(i); addRenderableWidget(new Ui.Button(px + 12 + i % 3 * 80, py + 68 + i / 3 * 21, 76, 18, t, () -> { text = t; rebuildWidgets(); })); }
        int n = acts.size() + 1, w = (pw - 24 - (n - 1) * 6) / n; for (int i = 0; i < acts.size(); i++) { Act a = acts.get(i); addRenderableWidget(new Ui.Button(px + 12 + i * (w + 6), py + ph - 28, w, 18, a.name, () -> go(a)).accent()); }
        addRenderableWidget(new Ui.Button(px + 12 + (n - 1) * (w + 6), py + ph - 28, w, 18, "Zurück", this::onClose));
    }
    private void go(Act a) { String s = a.run.apply(text.strip()); if (s != null) info = s; else if (minecraft.screen == this) onClose(); }
    @Override public boolean keyPressed(KeyEvent e) { if (getFocused() instanceof EditBox && (e.key() == 257 || e.key() == 335)) { go(acts.get(0)); return true; } return super.keyPressed(e); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); g.drawString(font, font.plainSubstrByWidth(info, pw - 24), px + 12, py + 30, 0xFFC5CBD3, false); }
}
