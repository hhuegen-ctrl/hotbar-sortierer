package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.*;
/** Eigene Musik, solange ein Menü der Mod offen ist. Im Kampf bleibt es still, damit man Schritte hört. */
final class Music {
    static final String[] TRACKS = {"neon", "feuer", "episch", "ruhig"}, NAMES = {"AUS", "Passend", "Neon", "Feuer", "Episch", "Ruhig"};
    private static Song song;
    static String wanted(Minecraft mc) { Config c = Config.get(); if (c.music == 0 || c.volume <= 0 || !(mc.screen instanceof Panel || mc.screen instanceof LayoutScreen)) return null; return c.music == 1 ? Look.now().track() : TRACKS[c.music - 2]; }
    static void tick(Minecraft mc) {
        String w = wanted(mc); if (song != null && !song.track.equals(w)) { song.end = true; song = null; } if (w == null) return;
        if (song != null && song.age > 40 && !mc.getSoundManager().isActive(song)) song = null;
        if (song == null) { mc.getMusicManager().stopPlaying(); song = new Song(w); mc.getSoundManager().play(song); }
    }
    static boolean playing() { return song != null && Minecraft.getInstance().getSoundManager().isActive(song); }
    static String current() { return song == null ? null : song.track; }
    static final class Song extends AbstractTickableSoundInstance {
        final String track; boolean end; int age;
        Song(String t) { super(SoundEvent.createVariableRangeEvent(PvpMod.id("musik." + t)), SoundSource.MASTER, SoundInstance.createUnseededRandom()); track = t; looping = true; delay = 0; relative = true; attenuation = Attenuation.NONE; volume = .001f; }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() { age++; float to = end ? 0 : Config.get().volume / 100f; volume += Math.max(-.05f, Math.min(.05f, to - volume)); if (end && volume < .01f) stop(); }
    }
}
