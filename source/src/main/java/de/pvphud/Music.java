package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.*;
/** Eigene Musik im Menü der Mod. Im Spiel nur, wenn man es einschaltet, und dort mit eigener Lautstärke. */
final class Music {
    static final String[] TRACKS = {"neon", "feuer", "episch", "ruhig"}, NAMES = {"AUS", "Passend", "Neon", "Feuer", "Episch", "Ruhig"};
    private static Song song;
    static String wanted(Minecraft mc) { Config c = Config.get(); if (c.music == 0 || level(mc) <= 0) return null; return c.music == 1 ? Look.now().track() : TRACKS[c.music - 2]; }
    private static boolean menu(Minecraft mc) { return mc.screen instanceof Panel || mc.screen instanceof LayoutScreen; }
    static int level(Minecraft mc) { Config c = Config.get(); return menu(mc) ? c.volume : c.musicGame && mc.player != null ? c.gameVolume : 0; }
    static void tick(Minecraft mc) {
        String w = wanted(mc); if (song != null && !song.track.equals(w)) { song.end = true; song = null; } if (w == null) return;
        if (song != null && song.age > 40 && !mc.getSoundManager().isActive(song)) song = null;
        mc.getMusicManager().stopPlaying(); if (song == null) { song = new Song(w); mc.getSoundManager().play(song); }
    }
    static boolean playing() { return song != null && Minecraft.getInstance().getSoundManager().isActive(song); }
    static String current() { return song == null ? null : song.track; }
    static final class Song extends AbstractTickableSoundInstance {
        final String track; boolean end; int age;
        Song(String t) { super(SoundEvent.createVariableRangeEvent(PvpMod.id("musik." + t)), SoundSource.MASTER, SoundInstance.createUnseededRandom()); track = t; looping = true; delay = 0; relative = true; attenuation = Attenuation.NONE; volume = .001f; }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() { age++; float to = end ? 0 : level(Minecraft.getInstance()) / 100f; volume += Math.max(-.05f, Math.min(.05f, to - volume)); if (end && volume < .01f) stop(); }
    }
}
