package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.*;
import java.util.*;
/** Regengeräusch, Lautstärke-Profile, Songtitel am Rand und der Ton, wenn ein Freund kommt. */
final class Sounds2 {
    // ---- Regen ----
    private static Rain rain; private static final class Rain extends AbstractTickableSoundInstance { boolean end; Rain() { super(SoundEvent.createVariableRangeEvent(PvpMod.id("regen")), SoundSource.MASTER, SoundInstance.createUnseededRandom()); looping = true; delay = 0; relative = true; attenuation = Attenuation.NONE; volume = .001f; } @Override public boolean canStartSilent() { return true; } @Override public void tick() { float to = end ? 0 : Config.get().rain / 100f * (Music.ducked() ? .1f : 1); volume += Math.max(-.02f, Math.min(.02f, to - volume)); if (end && volume < .01f) stop(); } }
    static boolean raining() { return rain != null && Minecraft.getInstance().getSoundManager().isActive(rain); } private static int age;
    private static void rain(Minecraft mc) { boolean on = Config.get().rain > 0; if (rain != null && !on) { rain.end = true; rain = null; } if (!on) return; if (rain != null && ++age > 40 && !mc.getSoundManager().isActive(rain)) rain = null; if (rain == null) { age = 0; rain = new Rain(); mc.getSoundManager().play(rain); } }
    // ---- Lautstärke-Profile: eigene Werte werden gemerkt und wieder hergestellt ----
    static final String[] PROFILES = {"Eigene", "PvP", "Farmen", "Nacht"}; private static final Map<SoundSource, double[]> SET = new EnumMap<>(Map.of(SoundSource.MASTER, new double[]{1, 1, .35}, SoundSource.MUSIC, new double[]{0, .5, .2}, SoundSource.RECORDS, new double[]{.3, .8, .3}, SoundSource.WEATHER, new double[]{.1, .4, .2}, SoundSource.BLOCKS, new double[]{.6, .4, .4}, SoundSource.HOSTILE, new double[]{.5, .4, .4}, SoundSource.NEUTRAL, new double[]{.3, .15, .2}, SoundSource.PLAYERS, new double[]{1, .6, .5}, SoundSource.AMBIENT, new double[]{.1, .4, .2}));
    static final String[] INFO = {"So, wie du es selbst eingestellt hast", "Schritte laut, alles andere leise", "Tiere, Blöcke und Monster leiser", "Alles leise, nichts erschreckt dich"};
    static void profile(int n) { Config c = Config.get(); var o = Minecraft.getInstance().options; if (c.profile == 0 && n != 0) { c.volumes.clear(); for (SoundSource s : SET.keySet()) c.volumes.put(s.getName(), o.getSoundSourceOptionInstance(s).get()); } if (n == 0) { for (SoundSource s : SET.keySet()) { Double v = c.volumes.get(s.getName()); if (v != null) o.getSoundSourceOptionInstance(s).set(Math.max(0, Math.min(1, v))); } } else SET.forEach((s, v) -> o.getSoundSourceOptionInstance(s).set(v[n - 1])); c.profile = n; o.save(); Config.save(); }
    // ---- Freund kommt online ----
    private static final Set<String> on = new HashSet<>(); private static long since; static int came;
    private static void friends(Minecraft mc) { if (!Config.get().friends || !Friends.connected()) { since = 0; on.clear(); return; } long t = System.currentTimeMillis(); if (since == 0) since = t; for (var f : Friends.data().list) { boolean o = Friends.state(f) != null; if (!o) { on.remove(f.code); continue; } if (on.add(f.code) && t - since > 8000) { came++; if (Tones.pick(Tones.On.FRIEND) > 0) { Tones.play(Tones.On.FRIEND); if (mc.player != null) PvpMod.msg((f.name.isEmpty() ? "Ein Freund" : f.name) + " ist jetzt online"); } } } }
    // ---- Songtitel ----
    static String title() { var m = Media.state; if (Media.on() && m != null && m.plays() && !m.title().isBlank()) return m.title(); String s = Music.current(); if (s == null || !Music.playing()) return ""; if (s.startsWith("eigene/")) return Songs.nice(s.substring(7)); int i = Arrays.asList(Music.TRACKS).indexOf(s); return i < 0 ? "" : Music.NAMES[i + 2]; }
    static void render(GuiGraphics g) { var mc = Minecraft.getInstance(); if (!Config.get().songTitle || mc.options.hideGui || mc.player == null) return; String t = title(); if (t.isEmpty()) return; var f = mc.font; if (f.width(t) > 170) t = f.plainSubstrByWidth(t, 164) + "…"; float z = .75f; int w = f.width(t) + 20, x = Math.round(g.guiWidth() / z) - w - 4, y = Math.round(g.guiHeight() / z) - 18; g.pose().pushMatrix(); g.pose().scale(z, z); Draw.round(g, x, y, w, 14, Draw.alpha(0x101318, .55f)); long q = net.minecraft.util.Util.getMillis(); for (int i = 0; i < 3; i++) { int h = 2 + Math.round(3 + 3 * (float) Math.sin(q / 170.0 + i * 2.1)); g.fill(x + 4 + i * 3, y + 11 - h, x + 6 + i * 3, y + 11, Draw.ACCENT); } g.drawString(f, t, x + 16, y + 3, 0xFFD5DAE1, false); g.pose().popMatrix(); }
    static void tick(Minecraft mc) { rain(mc); friends(mc); }
}
