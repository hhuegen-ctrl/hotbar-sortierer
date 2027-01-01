package de.pvphud;
import javazoom.jl.decoder.*;
import net.minecraft.client.sounds.*;
import javax.sound.sampled.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
/** Eigene Lieder aus dem Musik-Ordner: MP3, OGG und WAV. */
final class Songs {
    static final Path DIR = Config.DIR.resolve("musik"); private static List<Path> list = List.of(); private static long read; private static int index; static final Set<String> bad = java.util.concurrent.ConcurrentHashMap.newKeySet();
    static List<Path> list() {
        long now = System.currentTimeMillis(); if (now - read < 3000) return list; read = now;
        try { Files.createDirectories(DIR); try (var s = Files.list(DIR)) { list = s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(mp3|ogg|wav)") && !bad.contains(p.getFileName().toString())).sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT))).limit(500).toList(); } } catch (IOException | UncheckedIOException e) { list = List.of(); } return list;
    }
    /** Playlisten: 1 Kampf, 2 Bauen, 3 Farmen. */
    static final String[] LISTS = {"Alle Lieder", "Kampf", "Bauen", "Farmen"}; static class Lists { Map<String, Set<String>> map = new TreeMap<>(); } private static final Path FILE = Config.DIR.resolve("playlisten.json"); private static Lists lists;
    static Set<String> in(int l) { if (lists == null) { lists = Config.read(FILE, Lists.class); if (lists == null || lists.map == null) lists = new Lists(); } return lists.map.computeIfAbsent(LISTS[l], k -> new TreeSet<>()); }
    static void put(int l, String f, boolean on) { if (on) in(l).add(f); else in(l).remove(f); Config.write(FILE, lists); }
    /** Was gerade gespielt wird: die gewählte Playlist. */
    static List<Path> playing() { int l = Config.get().playlist; if (l == 0) return list(); Set<String> s = in(l); return list().stream().filter(p -> s.contains(p.getFileName().toString())).toList(); }
    static void refresh() { read = 0; bad.clear(); }
    static String current() { var l = playing(); return l.isEmpty() ? null : l.get(Math.floorMod(index, l.size())).getFileName().toString(); }
    static void next() { index++; } static void first() { index = 0; }
    static String nice(String f) { return f == null ? "" : f.replaceFirst("\\.[^.]+$", ""); }
    /** Öffnet ein Lied. Läuft im Ton-Thread. */
    static AudioStream open(String file) throws IOException {
        return open(DIR.resolve(file));
    }
    static AudioStream open(Path p) throws IOException {
        String e = p.getFileName().toString().toLowerCase(Locale.ROOT); if (e.endsWith(".ogg")) return new JOrbisAudioStream(new BufferedInputStream(Files.newInputStream(p)));
        if (e.endsWith(".mp3")) return new Mp3(new BufferedInputStream(Files.newInputStream(p), 65536)); return new Wav(p);
    }
    private static ByteBuffer direct(byte[] b, int n) { return ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder()).put(b, 0, n).flip(); }
    private static final class Wav implements AudioStream {
        private final AudioInputStream in; private final AudioFormat f;
        Wav(Path p) throws IOException { try { AudioInputStream a = AudioSystem.getAudioInputStream(new BufferedInputStream(Files.newInputStream(p))); AudioFormat o = a.getFormat(); if (o.getChannels() > 2) { a.close(); throw new IOException("Zu viele Kanäle"); } f = new AudioFormat(o.getSampleRate(), 16, o.getChannels(), true, false); in = AudioSystem.getAudioInputStream(f, a); } catch (UnsupportedAudioFileException | IllegalArgumentException x) { throw new IOException(x); } }
        public AudioFormat getFormat() { return f; } public ByteBuffer read(int n) throws IOException { byte[] b = in.readNBytes(n / f.getFrameSize() * f.getFrameSize()); return direct(b, b.length / f.getFrameSize() * f.getFrameSize()); } public void close() throws IOException { in.close(); }
    }
    private static final class Mp3 implements AudioStream {
        private final InputStream raw; private final Bitstream bits; private final Decoder dec = new Decoder(); private final AudioFormat f; private byte[] first; private boolean end;
        Mp3(InputStream i) throws IOException { raw = i; bits = new Bitstream(i); first = frame(); if (first == null) { close(); throw new IOException("Kein MP3-Ton gefunden"); } f = new AudioFormat(dec.getOutputFrequency(), 16, dec.getOutputChannels(), true, false); }
        private byte[] frame() throws IOException {
            for (int broken = 0; !end; ) try { Header h = bits.readFrame(); if (h == null) { end = true; return null; } SampleBuffer s = (SampleBuffer) dec.decodeFrame(h, bits); bits.closeFrame(); byte[] o = new byte[s.getBufferLength() * 2]; ByteBuffer.wrap(o).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(s.getBuffer(), 0, s.getBufferLength()); return o; }
            catch (JavaLayerException | RuntimeException e) { bits.closeFrame(); if (++broken > 50) { end = true; return null; } }
            return null;
        }
        public AudioFormat getFormat() { return f; }
        public ByteBuffer read(int n) throws IOException { ByteArrayOutputStream o = new ByteArrayOutputStream(n + 8192); if (first != null) { o.writeBytes(first); first = null; } while (o.size() < n) { byte[] b = frame(); if (b == null) break; o.writeBytes(b); } return direct(o.toByteArray(), o.size()); }
        public void close() throws IOException { try { bits.close(); } catch (BitstreamException ignored) {} raw.close(); }
    }
}
