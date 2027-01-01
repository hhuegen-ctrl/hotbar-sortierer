package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.*;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
/** Eigene Töne für Treffer, Kill und Totem. Spielt nur ab, was passiert ist. */
final class Tones {
    enum On { HIT("treffer", "Treffer"), KILL("kill", "Kill"), TOTEM("totem", "Totem"), FRIEND("freund", "Freund kommt online"); final String file, title; On(String f, String t) { file = f; title = t; } }
    static final String[] NAMES = {"Normal", "Pling", "Glocke", "Amboss", "Level-Up", "Ding", "Kristall", "Donner", "Eigener"}; static final int OWN = 8; static final Path DIR = Config.DIR.resolve("toene");
    private static final Map<LivingEntity, Integer> hurt = new WeakHashMap<>(); private static final Map<On, Tone> playing = new EnumMap<>(On.class); static int hits, played;
    private static SoundEvent event(int n) { return switch (n) { case 1 -> SoundEvents.NOTE_BLOCK_PLING.value(); case 2 -> SoundEvents.NOTE_BLOCK_BELL.value(); case 3 -> SoundEvents.ANVIL_LAND; case 4 -> SoundEvents.PLAYER_LEVELUP; case 5 -> SoundEvents.ARROW_HIT_PLAYER; case 6 -> SoundEvents.AMETHYST_BLOCK_CHIME; case 7 -> SoundEvents.LIGHTNING_BOLT_THUNDER; default -> null; }; }
    /** Datei im Ordner, zum Beispiel kill.mp3. */
    static Path own(On o) { for (String e : List.of("ogg", "mp3", "wav")) { Path p = DIR.resolve(o.file + "." + e); if (Files.isRegularFile(p)) return p; } return null; }
    static int pick(On o) { return Config.get().tones[o.ordinal()]; }
    static String name(On o) { return o == On.FRIEND && pick(o) == 0 ? "AUS" : pick(o) == OWN && own(o) == null ? "Datei fehlt" : NAMES[pick(o)]; }
    /** true, wenn ein eigener Ton statt dem normalen läuft. */
    static boolean play(On o) {
        if (o == On.KILL) Rec.mark(Rec.Kind.KILL);
        int n = pick(o); if (n == 0) return false; Path p = n == OWN ? own(o) : null; if (n == OWN && p == null) return false; var sm = Minecraft.getInstance().getSoundManager(); Tone old = playing.get(o); if (old != null) old.end();
        Tone t = new Tone(p == null ? event(n).location() : PvpMod.id("musik.eigene"), p, Config.get().toneVolume / 100f); playing.put(o, t); sm.play(t); played++; return true;
    }
    static void tick(Minecraft mc) {
        if (mc.player == null) { hurt.clear(); return; } 
        for (var e : mc.level.entitiesForRendering()) if (e instanceof LivingEntity l && l != mc.player) { int h = l.hurtTime; Integer b = hurt.put(l, h); if (h > (b == null ? 0 : b)) { var d = l.getLastDamageSource(); if (d != null && d.getEntity() == mc.player) { hits++; play(On.HIT); Combo.hit(l instanceof net.minecraft.world.entity.player.Player); } } }
    }
    static void folder() { try { Files.createDirectories(DIR); } catch (IOException ignored) {} net.minecraft.util.Util.getPlatform().openPath(DIR); }
    private static final class Tone extends AbstractTickableSoundInstance {
        private final Path file; private int age;
        Tone(Identifier id, Path f, float v) { super(SoundEvent.createVariableRangeEvent(id), SoundSource.MASTER, SoundInstance.createUnseededRandom()); file = f; volume = v; relative = true; attenuation = Attenuation.NONE; }
        void end() { stop(); }
        /** Auch ein ganzes Lied hört nach 8 Sekunden auf. */
        @Override public void tick() { if (++age > 160) stop(); }
        @Override public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary l, Identifier id, boolean repeat) { if (file == null) return super.getAudioStream(l, id, repeat); return CompletableFuture.supplyAsync(() -> { try { return Songs.open(file); } catch (Exception | LinkageError e) { PvpMod.LOG.warn("Ton nicht lesbar: {}", file, e); throw new CompletionException(e); } }, net.minecraft.util.Util.nonCriticalIoPool()); }
    }
}
