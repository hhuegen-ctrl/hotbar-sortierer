package de.pvphud;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.util.*;
import net.minecraft.world.entity.player.*;
import java.util.function.Supplier;
/** Startbildschirm im Design der Mod, mit dem eigenen Skin in 3D. Hat ein anderer Mod einen eigenen Startbildschirm, passiert nichts. */
public final class TitleLook {
    private static Supplier<PlayerSkin> skin; private static PlayerModel wide, thin; private static float turn = 20; static int drawn;
    public static boolean on() { return Config.get().titleLook; }
    /** Der eigene Skin, auch ohne Welt. */
    static PlayerSkin skin() { Minecraft mc = Minecraft.getInstance(); if (mc.player != null) return mc.player.getSkin(); if (skin == null) skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false); return skin.get(); }
    public static void background(GuiGraphics g, int w, int h) { Draw.tick(); Look l = Look.now(); if (Style.show(g, w, h)) { Style.fall(g, w, h); Style.title(g, w, h); return; } g.fillGradient(0, 0, w, h, 0xFF000000 | l.top(), 0xFF000000 | Draw.mix(0xFF000000 | l.bottom(), Draw.ACCENT2, .12f)); boolean a = Config.get().anim; float ox = a ? (w / 2f - Clicks.mx) * .02f : 0, oy = a ? (h / 2f - Clicks.my) * .02f : 0; if (Math.abs(ox) > 15) ox = 0; if (Math.abs(oy) > 15) oy = 0; g.pose().pushMatrix(); g.pose().translate(ox, oy); l.scene(g, -20, -20, w + 40, h + 40, 1, 110); g.pose().popMatrix(); Style.fall(g, w, h); Style.title(g, w, h); }
    private static boolean first;
    static void init() {
        ScreenEvents.AFTER_INIT.register((mc, s, w, h) -> {
            if (s instanceof TitleScreen && !first) { first = true; Perf.started(); var p = Crash.fresh(); if (p != null && System.getProperty("fabric.client.gametest") == null) mc.execute(() -> { if (mc.screen == s) mc.setScreen(new Crash(s, p)); }); }
            if (!on() || s.getClass() != TitleScreen.class) return; var l = Screens.getButtons(s);
            for (int i = 0; i < l.size(); i++) if (l.get(i) instanceof Button b && !(b instanceof SpriteIconButton) && !(b instanceof PlainTextButton) && b.active) { var n = new Ui.Button(b.getX(), b.getY(), b.getWidth(), b.getHeight(), b.getMessage().getString(), () -> b.onPress(new net.minecraft.client.input.MouseButtonInfo(0, 0))); l.set(i, b.getWidth() > 150 ? n.accent() : n); }
            int x = figure(w), y = h / 4 + 24, fh = Math.min(170, h - y - 46); if (x < 0) return; l.add(new Ui.Button(x + 2, y + fh + 4, 76, 18, "Skin-Editor", () -> mc.setScreen(new SkinScreen(s))));
            ScreenEvents.afterRender(s).register((q, g, mx, my, t) -> figure(g, mc, x, y, fh, mx, my));
        });
    }
    /** Platz rechts neben den Knöpfen, sonst -1. */
    private static int figure(int w) { int x = w / 2 + 128 + Math.max(0, (w / 2 - 128 - 80) / 2 - 10); return x + 80 > w ? -1 : x; }
    private static void figure(GuiGraphics g, Minecraft mc, int x, int y, int h, int mx, int my) {
        if (wide == null) { var m = mc.getEntityModels(); wide = new PlayerModel(m.bakeLayer(ModelLayers.PLAYER), false); thin = new PlayerModel(m.bakeLayer(ModelLayers.PLAYER_SLIM), true); } var s = skin(); float to = Mth.clamp((x + 40 - mx) * .18f, -60, 60) * -1; turn += (to - turn) * .15f;
        Deco.wave(s.model() == PlayerModelType.SLIM ? thin : wide); g.submitSkinRenderState(s.model() == PlayerModelType.SLIM ? thin : wide, s.body().texturePath(), .97f * h / 2.125f, Mth.clamp((y + h / 3f - my) * .06f, -18, 18), turn, -1.0625f, x, y, x + 80, y + h); String n = mc.getUser().getName(); Draw.text(g, mc.font, n, x + 40 - mc.font.width(n) / 2, y - 12); drawn++;
    }
}
