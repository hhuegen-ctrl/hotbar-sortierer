package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.*;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.*;
import java.util.concurrent.*;
/** Musik im Menü der Mod. Im Spiel nur, wenn man es einschaltet, und dort mit eigener Lautstärke. Greift ein Spieler an, wird sie leise. */
final class Music {
    static final String[] TRACKS = {"neon", "feuer", "episch", "ruhig", "phonk", "dnb", "kampf"}, NAMES = {"AUS", "Passend", "Neon", "Feuer", "Episch", "Ruhig", "Phonk", "Drum+Bass", "Kampf", "Eigene"}; static final int OWN = 9, DUCK = 10;
    private static Song song;
    static String wanted(Minecraft mc) { Config c = Config.get(); if (c.music == 0 || level(mc) <= 0 || Media.playing()) return null; if (c.music == OWN) { String s = Songs.current(); return s == null ? null : "eigene/" + s; } return c.music == 1 ? Look.now().track() : TRACKS[c.music - 2]; }
    private static boolean menu(Minecraft mc) { return mc.screen instanceof Panel || mc.screen instanceof LayoutScreen; }
    static boolean ducked() { return Config.get().duck && Fight.attacked(); }
    static int level(Minecraft mc) { Config c = Config.get(); int v = menu(mc) ? c.volume : c.musicGame && mc.player != null ? c.gameVolume : 0; return ducked() ? Math.min(v, DUCK) : v; }
    static void tick(Minecraft mc) {
        String w = wanted(mc); if (song != null && !song.track.equals(w)) { song.end = true; song = null; } if (w == null) return;
        if (song != null && song.age > 40 && !mc.getSoundManager().isActive(song)) { boolean own = song.track.startsWith("eigene/"); song = null; if (own) { Songs.next(); return; } }
        mc.getMusicManager().stopPlaying(); if (song == null) { song = new Song(w); mc.getSoundManager().play(song); }
    }
    static void skip() { if (Config.get().music == OWN) Songs.next(); }
    static boolean playing() { return song != null && Minecraft.getInstance().getSoundManager().isActive(song); }
    static String current() { return song == null ? null : song.track; }
    static final class Song extends AbstractTickableSoundInstance {
        final String track; boolean end; int age;
        Song(String t) { super(SoundEvent.createVariableRangeEvent(PvpMod.id(t.startsWith("eigene/") ? "musik.eigene" : "musik." + t)), SoundSource.MASTER, SoundInstance.createUnseededRandom()); track = t; looping = !t.startsWith("eigene/"); delay = 0; relative = true; attenuation = Attenuation.NONE; volume = .001f; }
        @Override public boolean canStartSilent() { return true; }
        @Override public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary l, Identifier id, boolean repeat) {
            if (looping) return super.getAudioStream(l, id, repeat); String f = track.substring(7);
            return CompletableFuture.supplyAsync(() -> { try { return Songs.open(f); } catch (Exception | LinkageError e) { Songs.bad.add(f); PvpMod.LOG.warn("Lied nicht lesbar: {}", f, e); throw new CompletionException(e); } }, net.minecraft.util.Util.nonCriticalIoPool());
        }
        @Override public void tick() { age++; float to = end ? 0 : level(Minecraft.getInstance()) / 100f; volume += Math.max(-.05f, Math.min(.05f, to - volume)); if (end && volume < .01f) stop(); }
    }
}
