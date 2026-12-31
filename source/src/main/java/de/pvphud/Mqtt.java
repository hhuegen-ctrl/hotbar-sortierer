package de.pvphud;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BiConsumer;
/** Sehr kleiner MQTT-3.1.1-Client über WebSocket. Alles läuft auf einem eigenen Hintergrund-Thread, nie im Spiel-Thread. */
final class Mqtt {
    private final HttpClient http; private final ScheduledExecutorService ex; private final URI uri; private final BiConsumer<String, byte[]> on;
    private WebSocket ws; private int gen, fails; private CompletableFuture<?> tail = CompletableFuture.completedFuture(null); private int queued;
    private ByteArrayOutputStream in = new ByteArrayOutputStream(); private Set<String> topics = new LinkedHashSet<>(); private long lastIn; private boolean closed;
    volatile boolean ready;
    Mqtt(HttpClient http, ScheduledExecutorService ex, String uri, BiConsumer<String, byte[]> on) { this.http = http; this.ex = ex; this.uri = URI.create(uri); this.on = on; ex.execute(this::connect); ex.scheduleWithFixedDelay(this::ping, 20, 20, TimeUnit.SECONDS); }
    private void connect() {
        if (closed) return; int my = ++gen; in.reset(); tail = CompletableFuture.completedFuture(null); queued = 0;
        http.newWebSocketBuilder().subprotocols("mqtt").connectTimeout(Duration.ofSeconds(10)).buildAsync(uri, new WebSocket.Listener() {
            @Override public CompletionStage<?> onBinary(WebSocket w, ByteBuffer b, boolean last) { byte[] a = new byte[b.remaining()]; b.get(a); run(() -> { if (my == gen) data(a); }); w.request(1); return null; }
            @Override public CompletionStage<?> onClose(WebSocket w, int c, String r) { run(() -> lost(my)); return null; }
            @Override public void onError(WebSocket w, Throwable t) { run(() -> lost(my)); }
        }).whenComplete((w, t) -> run(() -> {
            if (my != gen || closed) { if (w != null) w.abort(); return; }
            if (t != null) { lost(my); return; }
            ws = w; lastIn = System.nanoTime();
            ByteArrayOutputStream o = new ByteArrayOutputStream(); str(o, "MQTT"); o.write(4); o.write(2); o.write(0); o.write(60); str(o, "pvp" + UUID.randomUUID().toString().replace("-", "").substring(0, 18));
            send(0x10, o.toByteArray());
        }));
    }
    private void run(Runnable r) { try { ex.execute(r); } catch (RejectedExecutionException ignored) {} }
    private void lost(int my) {
        if (my != gen) return; gen++; ready = false; if (ws != null) ws.abort(); ws = null; if (closed) return;
        long wait = Math.min(60, 5L << Math.min(4, fails++)); try { ex.schedule(this::connect, wait, TimeUnit.SECONDS); } catch (RejectedExecutionException ignored) {}
    }
    private void ping() { if (ws == null) return; if (System.nanoTime() - lastIn > 65_000_000_000L) lost(gen); else if (ready) send(0xC0, new byte[0]); }
    private void data(byte[] a) {
        lastIn = System.nanoTime(); in.writeBytes(a); byte[] b = in.toByteArray(); int p = 0;
        while (p < b.length) {
            int len = 0, sh = 0, q = p + 1; boolean full = false;
            while (q < b.length && sh < 28) { int d = b[q++] & 255; len |= (d & 127) << sh; sh += 7; if ((d & 128) == 0) { full = true; break; } }
            if (len > 65536 || sh >= 28 && !full) { lost(gen); return; }
            if (!full || q + len > b.length) break;
            int my = gen; packet(b[p] & 255, Arrays.copyOfRange(b, q, q + len)); if (my != gen) return; p = q + len;
        }
        in.reset(); in.write(b, p, b.length - p);
    }
    private void packet(int h, byte[] b) {
        switch (h >> 4) {
            case 2 -> { if (b.length < 2 || b[1] != 0) { lost(gen); return; } ready = true; fails = 0; sub(topics); }
            case 3 -> { if (b.length < 2) return; int n = (b[0] & 255) << 8 | b[1] & 255, o = 2 + n + ((h & 6) != 0 ? 2 : 0); if (o <= b.length) on.accept(new String(b, 2, n, StandardCharsets.UTF_8), Arrays.copyOfRange(b, o, b.length)); }
            default -> { }
        }
    }
    void topics(Set<String> t) { run(() -> { Set<String> add = new LinkedHashSet<>(t), del = new LinkedHashSet<>(topics); add.removeAll(topics); del.removeAll(t); topics = new LinkedHashSet<>(t); if (!ready) return; sub(add); for (String s : del) { ByteArrayOutputStream o = new ByteArrayOutputStream(); o.write(0); o.write(2); str(o, s); send(0xA2, o.toByteArray()); } }); }
    private void sub(Set<String> t) { for (String s : t) { ByteArrayOutputStream o = new ByteArrayOutputStream(); o.write(0); o.write(1); str(o, s); o.write(0); send(0x82, o.toByteArray()); } }
    void publish(String topic, byte[] msg) { run(() -> { if (!ready || queued > 80) return; ByteArrayOutputStream o = new ByteArrayOutputStream(); str(o, topic); o.writeBytes(msg); send(0x30, o.toByteArray()); }); }
    private static void str(ByteArrayOutputStream o, String s) { byte[] b = s.getBytes(StandardCharsets.UTF_8); o.write(b.length >> 8); o.write(b.length); o.writeBytes(b); }
    private void send(int h, byte[] body) {
        if (ws == null) return; WebSocket w = ws; int my = gen; ByteArrayOutputStream o = new ByteArrayOutputStream(); o.write(h); int n = body.length; do { int d = n & 127; n >>= 7; o.write(n > 0 ? d | 128 : d); } while (n > 0); o.writeBytes(body);
        queued++; tail = tail.thenCompose(x -> w.sendBinary(ByteBuffer.wrap(o.toByteArray()), true)).whenComplete((x, t) -> run(() -> { if (my != gen) return; queued--; if (t != null) lost(my); }));
    }
    void close() { run(() -> { closed = true; ready = false; gen++; WebSocket w = ws; ws = null; if (w != null) tail.whenComplete((x, t) -> w.sendClose(WebSocket.NORMAL_CLOSURE, "").orTimeout(2, TimeUnit.SECONDS).whenComplete((y, z) -> w.abort())); }); }
}
