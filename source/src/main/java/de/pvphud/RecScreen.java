package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
/** Alle Aufnahmen und fertigen Videos. */
class RecScreen extends Panel {
    private final boolean videos; record One(Path p, long size, Rec.Info i) {} private List<One> list = List.of(); private int off; RecScreen(Screen p, boolean videos) { super(p, videos ? "Fertige Videos" : "Deine Aufnahmen", 400, 250); this.videos = videos; }
    static List<One> list(boolean videos) { Path d = videos ? Rec.dir() : Rec.raw(); if (!Files.isDirectory(d)) return List.of(); List<One> l = new ArrayList<>(); try (var s = Files.list(d)) { for (Path p : s.filter(x -> x.getFileName().toString().endsWith(videos ? ".mp4" : ".mkv")).sorted(Comparator.reverseOrder()).toList()) { Rec.Info i = videos ? null : Config.read(Rec.meta(p), Rec.Info.class); if (i != null && i.marks != null) i.marks.removeIf(m -> m == null || m.kind == null); l.add(new One(p, Files.size(p), i == null || i.marks == null || i.sounds == null || i.fps < 1 ? null : i)); } } catch (IOException ignored) {} return l; }
    private int rows() { return Math.max(1, (ph - 64) / 26); }
    @Override protected void init() {
        ph = Math.min(250, height - 4); place(); list = list(videos); off = Mth.clamp(off, 0, Math.max(0, list.size() - rows())); for (int i = 0; i < rows() && i + off < list.size(); i++) { One o = list.get(i + off); int y = py + 30 + i * 26; addRenderableWidget(new Ui.Button(px + pw - 196, y + 3, 56, 17, "Ansehen", () -> Util.getPlatform().openPath(o.p))); if (!videos) { var c = new Ui.Button(px + pw - 137, y + 3, 64, 17, "Schneiden", () -> minecraft.setScreen(new CutScreen(this, o.p, o.i))); c.active = o.i != null; addRenderableWidget(c.accent()); } addRenderableWidget(new Ui.Button(px + pw - 70, y + 3, 54, 17, "Löschen", () -> minecraft.setScreen(new SureScreen(this, videos ? "Video löschen?" : "Aufnahme löschen?", "Ja, löschen", () -> { try { Files.deleteIfExists(o.p); if (!videos) Files.deleteIfExists(Rec.meta(o.p)); } catch (IOException ignored) {} }, name(o.p), "Das geht nicht mehr zurück."))).danger()); }
        addRenderableWidget(new Ui.Button(px + 12, py + ph - 26, 110, 18, "Ordner öffnen", () -> { try { Files.createDirectories(Rec.dir()); } catch (IOException ignored) {} Util.getPlatform().openPath(Rec.dir()); })); addRenderableWidget(new Ui.Button(px + 126, py + ph - 26, 120, 18, videos ? "Zu den Aufnahmen" : "Zu den Videos", () -> minecraft.setScreen(new RecScreen(parent, !videos)))); addRenderableWidget(new Ui.Button(px + pw - 92, py + ph - 26, 80, 18, "Zurück", this::onClose).accent());
    }
    static String name(Path p) { return p.getFileName().toString().replaceFirst("\\.(mkv|mp4)$", "").replaceFirst("^(Aufnahme|Video) ", ""); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { off -= (int) Math.signum(v); rebuildWidgets(); return true; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); long all = list.stream().mapToLong(One::size).sum(); String s = all < 1 << 20 ? "" : String.format(Locale.GERMANY, "%.1f GB", all / 1073741824.0); g.drawString(font, s, px + pw - 12 - font.width(s), py + 10, Draw.MUTED, false); if (list.isEmpty()) Draw.center(g, font, videos ? "Noch kein Video. Schneide zuerst eine Aufnahme." : "Noch keine Aufnahme. Im Spiel startet sie mit " + PvpMod.name(PvpMod.REC) + ".", px + pw / 2, py + 110, Draw.MUTED); for (int i = 0; i < rows() && i + off < list.size(); i++) { One o = list.get(i + off); int y = py + 30 + i * 26; Draw.round(g, px + 12, y, pw - 24, 23, 0x18FFFFFF); g.drawString(font, font.plainSubstrByWidth(name(o.p), pw - 220), px + 18, y + 3, Draw.TEXT, false); g.drawString(font, (o.i == null ? "" : Rec.len(o.i.sec) + ", " + o.i.marks.size() + " Stellen, ") + Math.max(1, o.size >> 20) + " MB", px + 18, y + 13, Draw.MUTED, false); } }
}
