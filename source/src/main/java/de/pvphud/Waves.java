package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.sounds.AudioStream;
import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.nio.*;
import java.util.*;
/** Hört beim Abspielen mit und zeichnet Wellen, die zur Musik der Mod tanzen. */
final class Waves {
    static final int BANDS = 24, N = 1024; private record Frame(double at, float[] v) {} private static final Deque<Frame> frames = new ArrayDeque<>(); private static Listener now; static final float[] level = new float[BANDS]; private static long drawn;
    /** Umhüllt den Ton eines Liedes; ändert daran nichts. */
    static final class Listener implements AudioStream {
        private final AudioStream in; private final AudioFormat f; private volatile double read; private volatile long start; volatile boolean end;
        Listener(AudioStream i) { in = i; f = i.getFormat(); } public AudioFormat getFormat() { return f; } public void close() throws IOException { in.close(); }
        public ByteBuffer read(int n) throws IOException {
            ByteBuffer b = in.read(n); if (b == null || b.remaining() < n / 4) end = true; if (b == null) return null; if (start == 0) start = System.nanoTime(); try { listen(b); } catch (RuntimeException ignored) {} return b;
        }
        private void listen(ByteBuffer b) {
            if (f.getSampleSizeInBits() != 16) return; ShortBuffer s = b.duplicate().order(ByteOrder.nativeOrder()).asShortBuffer(); int ch = f.getChannels(), all = s.remaining() / ch, hop = Math.max(256, (int) f.getSampleRate() / 25); double rate = f.getSampleRate();
            for (int o = 0; o + N <= all; o += hop) { float[] re = new float[N], im = new float[N]; for (int i = 0; i < N; i++) { float v = s.get((o + i) * ch) / 32768f; re[i] = v * (.5f - .5f * (float) Math.cos(2 * Math.PI * i / (N - 1))); } fft(re, im); float[] out = new float[BANDS]; for (int k = 0; k < BANDS; k++) { double lo = 45 * Math.pow(220, k / (double) BANDS), hi = 45 * Math.pow(220, (k + 1) / (double) BANDS); int a = Math.max(1, (int) (lo * N / rate)), e = Math.min(N / 2 - 1, Math.max(a, (int) (hi * N / rate))); float m = 0; for (int i = a; i <= e; i++) m = Math.max(m, (float) Math.hypot(re[i], im[i])); out[k] = Math.max(0, Math.min(1, (float) Math.pow(Math.log10(1 + m * (1 + k * .16)) / 2.3, 1.35))); } synchronized (frames) { if (now == this) { frames.add(new Frame(read + o / rate, out)); while (frames.size() > 400) frames.poll(); } } }
            read += all / rate;
        }
        /** Lied ist ganz geladen und hat höchstens noch 3 Sekunden; kurze Lieder spielen immer bis zum Schluss. */
        boolean ending() { return end && read > 15 && read - position() < 3; }
        /** Wo im Lied man gerade hört. Der Ton wird höchstens 4 Sekunden im Voraus geladen. */
        double position() { if (start == 0) return 0; double p = (System.nanoTime() - start) / 1e9; if (p < read - 4.5) { start = System.nanoTime() - (long) ((read - 4.2) * 1e9); p = read - 4.2; } return Math.min(p, read); }
    }
    static Listener wrap(AudioStream i) { Listener l = new Listener(i); synchronized (frames) { now = l; frames.clear(); } return l; }
    static void fft(float[] re, float[] im) { int n = re.length; for (int i = 1, j = 0; i < n; i++) { int b = n >> 1; for (; (j & b) != 0; b >>= 1) j ^= b; j ^= b; if (i < j) { float t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; } } for (int l = 2; l <= n; l <<= 1) { double a = -2 * Math.PI / l; for (int i = 0; i < n; i += l) for (int k = 0; k < l / 2; k++) { float c = (float) Math.cos(a * k), s = (float) Math.sin(a * k); int p = i + k, q = p + l / 2; float x = re[q] * c - im[q] * s, y = re[q] * s + im[q] * c; re[q] = re[p] - x; im[q] = im[p] - y; re[p] += x; im[p] += y; } } }
    private static void step() { long t = System.nanoTime(); float d = Math.min(.1f, (t - drawn) / 1e9f); drawn = t; float[] v = null; synchronized (frames) { Listener l = now; if (l != null && Music.playing()) { double p = l.position(); for (Frame f : frames) if (f.at <= p) v = f.v; else break; while (frames.size() > 2 && frames.peek().at < p - 1) frames.poll(); } } for (int i = 0; i < BANDS; i++) { float to = v == null ? 0 : v[i]; level[i] += (to - level[i]) * Math.min(1, d * (to > level[i] ? 22 : 7)); } }
    /** Am unteren Rand hinter dem Menü. */
    static void draw(GuiGraphics g, int w, int h) { if (!Config.get().waves) return; step(); float sum = 0; for (float l : level) sum += l; if (sum < .05f) return; int n = BANDS * 2, max = Math.min(70, h / 4); for (int i = 0; i < n; i++) { int k = i < BANDS ? BANDS - 1 - i : i - BANDS, a = w * i / n + 1, b = w * (i + 1) / n - 1, y = h - Math.round(level[k] * max); if (y < h) g.fillGradient(a, y, b, h, Draw.alpha(Draw.ACCENT, .75f), Draw.alpha(Draw.ACCENT2, .15f)); } }
}
