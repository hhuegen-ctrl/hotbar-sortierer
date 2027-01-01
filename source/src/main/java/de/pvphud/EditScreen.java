package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
class EditScreen extends Panel {
    final Waypoint w; final boolean neu; EditBox name, note; int color, cat; String n, o, dir; boolean share, fav;
    EditScreen(Screen p, Waypoint w, boolean neu) { super(p, neu ? "Neuer Waypoint" : "Waypoint bearbeiten", 240, 250); dir = w.folder == null ? "" : w.folder; fav = w.fav; this.w = w; this.neu = neu; color = w.color; cat = w.cat(); n = w.name; o = w.note; share = neu ? Config.get().shareNew : w.share; }
    @Override protected void init() {
        place();
        name = box(py + 42, 32, n, "z. B. Basis"); name.setResponder(s -> n = s); note = box(py + 74, 200, o, "Was willst du dazu schreiben?"); note.setResponder(s -> o = s);
        EditBox fo = box(py + 190, 16, dir, "Ordner, z. B. Farmen"); fo.setWidth(118); fo.setResponder(s -> dir = s); addRenderableWidget(new Ui.Button(px + 134, py + 189, 94, 18, ListScreen.folders().isEmpty() ? "Kein Ordner" : "Ordner wechseln", () -> { var l = new java.util.ArrayList<>(ListScreen.folders()); l.add(""); dir = l.get((l.indexOf(dir) + 1) % l.size()); rebuildWidgets(); }));
        addRenderableWidget(new Ui.Toggle(px + 6, py + 170, pw - 12, "★ Favorit", 0, () -> fav, v -> fav = v)); setInitialFocus(name);
        for (int i = 0; i < 3; i++) { int k = i; var b = new Ui.Button(px + 12 + i * 73, py + 129, 70, 18, Waypoint.CATS[i], () -> { cat = k; color = Waypoint.CAT_COLORS[k]; rebuildWidgets(); }); if (cat == i) b.base = b.hover = 0xFF000000 | (Waypoint.CAT_COLORS[i] >> 1 & 0x7F7F7F); addRenderableWidget(b); }
        if (w.death == 0) addRenderableWidget(new Ui.Toggle(px + 6, py + 154, pw - 12, "Mit Freunden teilen", 0, () -> share, v -> share = v));
        int y = py + ph - 28;
        addRenderableWidget(new Ui.Button(px + 12, y, neu ? 105 : 68, 18, "Speichern", this::store).accent());
        if (!neu) addRenderableWidget(new Ui.Button(px + 86, y, 68, 18, "Löschen", () -> { Waypoints.all().remove(w); Waypoints.save(); onClose(); }).danger());
        addRenderableWidget(new Ui.Button(px + pw - (neu ? 117 : 80), y, neu ? 105 : 68, 18, "Abbrechen", this::onClose));
    }
    private EditBox box(int y, int max, String v, String hint) {
        EditBox b = new EditBox(font, px + 12, y, pw - 24, 16, Component.literal(hint)); b.setMaxLength(max); b.setValue(v); b.setHint(Component.literal(hint).withColor(0x6B7280)); return addRenderableWidget(b);
    }
    private void store() {
        w.name = n.isBlank() ? "Waypoint " + (Waypoints.all().size() + (neu ? 1 : 0)) : n.strip(); w.note = o.strip(); w.color = color; w.cat = cat; w.share = share && w.death == 0; w.fav = fav; w.folder = FriendEvent.text(dir, 16); if (neu) Config.get().shareNew = share; Config.get().lastCat = cat; Config.save();
        if (neu) Waypoints.all().add(w);
        Waypoints.save(); onClose();
    }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); String s = w.size();
        g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, Draw.MUTED, false);
        g.drawString(font, "Name", px + 12, py + 31, Draw.MUTED, false); g.drawString(font, "Notiz", px + 12, py + 63, Draw.MUTED, false);
        g.drawString(font, "Kategorie", px + 12, py + 118, Draw.MUTED, false);
        for (int i = 0; i < Waypoint.COLORS.length; i++) {
            int x = px + 12 + i * 20, y = py + 99;
            if (Waypoint.COLORS[i] == color) Draw.round(g, x - 2, y - 2, 18, 18, 0xFFFFFFFF);
            Draw.round(g, x, y, 14, 14, 0xFF000000 | Waypoint.COLORS[i]);
        }
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) {
        for (int i = 0; i < Waypoint.COLORS.length; i++) { int x = px + 10 + i * 20; if (e.x() >= x && e.x() < x + 18 && e.y() >= py + 97 && e.y() < py + 115) { color = Waypoint.COLORS[i]; return true; } }
        return super.mouseClicked(e, d);
    }
    @Override public boolean keyPressed(KeyEvent e) { if ((e.key() == 257 || e.key() == 335) && (getFocused() == name || getFocused() == note)) { store(); return true; } return super.keyPressed(e); }
}
