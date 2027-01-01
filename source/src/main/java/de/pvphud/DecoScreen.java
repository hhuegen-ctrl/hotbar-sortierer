package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.world.entity.LivingEntity;
import org.joml.*;
/** Hut, Flügel und mehr aussuchen; links sieht man sich sofort. */
class DecoScreen extends Panel {
    private float turn = 200; private boolean spin; private double grab; DecoScreen(Screen p) { super(p, "Hüte, Flügel und mehr", 390, 262); }
    @Override protected void init() {
        ph = java.lang.Math.min(262, height - 4); place(); Deco.Set d = Deco.me(); int x = px + 150, y = py + 30; row(x, y, "Hut", Deco.HAT[d.hat], k -> { d.hat = step(d.hat, k, Config.get().secret ? 9 : 8); }); row(x, y + 19, "Flügel", Deco.WING[d.wings], k -> d.wings = step(d.wings, k, Deco.WING.length)); row(x, y + 38, "Schein", Deco.HALO[d.halo], k -> d.halo = step(d.halo, k, Deco.HALO.length)); row(x, y + 57, "Fußspuren", Deco.STEP[d.steps], k -> d.steps = step(d.steps, k, Deco.STEP.length)); row(x, y + 76, "Partikel", Deco.TRAIL[d.trail], k -> d.trail = step(d.trail, k, Deco.TRAIL.length));
        row(x, y + 95, "Name", "", k -> d.name = step(d.name, k, Deco.NAME.length)); row(x, y + 114, "Zeichen", Deco.BADGE[d.badge], k -> d.badge = step(d.badge, k, Deco.BADGE.length)); row(x, y + 133, "Umhang", Deco.CAPE[d.cape], k -> d.cape = step(d.cape, k, Deco.CAPE.length));
        for (int i = 0; i < 10; i++) { int k = i; addRenderableWidget(new Ui.Button(x + i % 5 * 46, py + 198 + i / 5 * 16, 44, 14, font.plainSubstrByWidth(Deco.DANCE[i], 42), () -> { minecraft.setScreen(null); Deco.start(k); })); }
        addRenderableWidget(new Ui.Toggle(px + 8, py + ph - 23, 190, "Bei Freunden zeigen", 0, () -> Config.get().friendDeco, v -> Config.get().friendDeco = v)); addRenderableWidget(new Ui.Button(px + pw - 102, py + ph - 24, 90, 18, "Fertig", this::onClose).accent());
    }
    private static int step(int v, int k, int n) { return java.lang.Math.floorMod(v + k, n); }
    private void row(int x, int y, String n, String v, java.util.function.IntConsumer c) { addRenderableWidget(new Ui.Button(x + 62, y, 18, 16, "<", () -> { c.accept(-1); Config.save(); rebuildWidgets(); })); addRenderableWidget(new Ui.Button(x + 82, y, 126, 16, v, () -> { c.accept(1); Config.save(); rebuildWidgets(); })); addRenderableWidget(new Ui.Button(x + 210, y, 18, 16, ">", () -> { c.accept(1); Config.save(); rebuildWidgets(); })); }
    /** Zeichnet jemanden groß ins Fenster. */
    static void figure(GuiGraphics g, LivingEntity e, int x, int y, int w, int h, float turn, boolean own) { var mc = net.minecraft.client.Minecraft.getInstance(); g.fillGradient(x, y, x + w, y + h, 0xFF2A3140, 0xFF12151C); var st = (EntityRenderState) mc.getEntityRenderDispatcher().getRenderer(e).createRenderState(e, 1); st.lightCoords = 15728880; st.shadowPieces.clear(); st.outlineColor = 0; if (st instanceof LivingEntityRenderState l) { l.bodyRot = turn; l.yRot = 0; l.xRot = 0; l.scale = 1; l.isInvisible = false; } if (st instanceof AvatarRenderState a) { a.capeFlap = 0; a.capeLean = 4; a.capeLean2 = 0; if (own) a.id = -77; } st.nameTag = null; g.submitEntityRenderState(st, java.lang.Math.min(w / 1.6f, h / 3f), new Vector3f(0, st.boundingBoxHeight / 2 + .25f, 0), new Quaternionf().rotateZ((float) java.lang.Math.PI), new Quaternionf(), x, y, x + w, y + h); }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean d) { if (super.mouseClicked(e, d)) return true; if (e.x() < px + 145 && e.y() < py + ph - 28) { spin = true; grab = e.x(); return true; } return false; }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) { if (spin) { turn += (float) (e.x() - grab); grab = e.x(); return true; } return super.mouseDragged(e, a, b); } @Override public boolean mouseReleased(MouseButtonEvent e) { spin = false; return super.mouseReleased(e); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); if (minecraft.player != null) figure(g, minecraft.player, px + 12, py + 30, 130, ph - 60, turn, true); else Draw.center(g, font, "Nur in einer Welt", px + 77, py + 120, Draw.MUTED); String[] n = {"Hut", "Flügel", "Schein", "Spuren", "Partikel", "Name", "Zeichen", "Umhang"}; for (int i = 0; i < 8; i++) g.drawString(font, n[i], px + 150, py + 34 + i * 19, Draw.SOFT, false); g.drawString(font, "Tanzen und Foto-Posen", px + 150, py + 187, Draw.MUTED, false);
    }
    @Override public void render(GuiGraphics g, int mx, int my, float t) { super.render(g, mx, my, t); Deco.Set d = Deco.me(); String s = minecraft.getUser().getName(); Draw.center(g, font, d.name == 0 ? net.minecraft.network.chat.Component.literal(s) : Deco.paint(s, d.name), px + 295, py + 129, 0xFFFFFFFF); }
}
