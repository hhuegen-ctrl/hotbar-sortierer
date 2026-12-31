package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.effect.*;
import java.util.*;
/** Trank-Effekte mit Restzeit, ersetzt die normalen Symbole oben rechts. */
final class Effects {
    static boolean active() { return PvpHud.active() && Config.get().effects; }
    static String time(MobEffectInstance e) {
        if (e.isInfiniteDuration()) return "∞";
        int s = (e.getDuration() + 19) / 20; return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
    }
    static String name(MobEffectInstance e) {
        String n = e.getEffect().value().getDisplayName().getString(); int a = e.getAmplifier() + 1;
        return a <= 1 ? n : n + " " + (a <= 5 ? new String[]{"II", "III", "IV", "V"}[a - 2] : String.valueOf(a));
    }
    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); boolean edit = mc.screen instanceof LayoutScreen;
        if (mc.options.hideGui || mc.screen != null && mc.screen.showsActiveEffects()) return;
        List<MobEffectInstance> l = new ArrayList<>();
        for (MobEffectInstance e : mc.player.getActiveEffects()) if (e.showIcon()) l.add(e);
        if (l.isEmpty() && edit) { l.add(new MobEffectInstance(MobEffects.STRENGTH, 1800, 1)); l.add(new MobEffectInstance(MobEffects.SPEED, 1640, 1)); l.add(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 9600)); }
        if (l.isEmpty()) return;
        // Was zuerst abläuft, steht oben.
        l.sort(Comparator.comparingInt(e -> e.isInfiniteDuration() ? Integer.MAX_VALUE : e.getDuration()));
        Font f = mc.font; int tw = 0; for (var e : l) tw = Math.max(tw, Math.max(f.width(name(e)), f.width(time(e))));
        int w = tw + 34, h = l.size() * 22 + 6; Layout p = Config.get().fxPos;
        p.begin(g, w, h, 0); Draw.round(g, 0, 0, w, h, Draw.PANEL);
        for (int i = 0; i < l.size(); i++) {
            var e = l.get(i); int y = 4 + i * 22;
            g.blitSprite(RenderPipelines.GUI_TEXTURED, Gui.getMobEffectSprite(e.getEffect()), 5, y, 18, 18);
            g.drawString(f, name(e), 28, y, Draw.TEXT, true);
            boolean soon = !e.isInfiniteDuration() && e.getDuration() <= 200;
            int c = soon ? (e.getDuration() / 5 % 2 == 0 ? 0xFFFF5C5C : 0xFFFFB0B0) : !e.isInfiniteDuration() && e.getDuration() <= 600 ? 0xFFFFD54F : e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL ? 0xFFFF9F5A : 0xFF7BE38B;
            g.drawString(f, time(e), 28, y + 10, c, true);
        }
        g.pose().popMatrix();
    }
}
