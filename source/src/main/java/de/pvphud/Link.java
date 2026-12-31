package de.pvphud;
import com.google.gson.Gson;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
/** Verschlüsselte Verbindung zu Freunden. Der Vermittler im Internet sieht nur Zufallsdaten: X25519-Schlüsseltausch, dann AES-GCM. */
final class Link {
    private static final Pattern CODE = Pattern.compile("PVP-([A-Za-z0-9_-]{43})(?![A-Za-z0-9_-])");
    private static final byte[] HEAD = HexFormat.of().parseHex("302a300506032b656e032100");
    private static final Gson GSON = new Gson(); private static final SecureRandom RND = new SecureRandom();
    record Peer(String code, SecretKeySpec out, SecretKeySpec in, String outTopic, String inTopic, long[] last) {}
    final String code; private final PrivateKey priv; private final byte[] pub;
    private final ScheduledExecutorService ex = Executors.newSingleThreadScheduledExecutor(r -> { Thread t = new Thread(r, "PvP-Mod Freunde"); t.setDaemon(true); return t; });
    private final HttpClient http = HttpClient.newBuilder().executor(ex).build(); private final List<Mqtt> hosts = new ArrayList<>();
    volatile java.util.function.BiConsumer<String, FriendEvent> events = (c, e) -> {};
    /** Treffpunkte für Freunde per Name: Thema -> Schlüssel. */
    private volatile Map<String, byte[]> meets = Map.of(); volatile java.util.function.BiConsumer<String, com.google.gson.JsonObject> hellos = (t, o) -> {};
    private volatile Map<String, Peer> peers = Map.of(); private final java.util.function.BiConsumer<String, FriendState> on;
    static String newKey() { try { return Base64.getEncoder().encodeToString(pair().getPrivate().getEncoded()) ; } catch (GeneralSecurityException e) { throw new IllegalStateException(e); } }
    private static KeyPair pair() throws GeneralSecurityException { return KeyPairGenerator.getInstance("X25519").generateKeyPair(); }
    Link(String key, List<String> uris, java.util.function.BiConsumer<String, FriendState> on) throws GeneralSecurityException {
        this.on = on; priv = KeyFactory.getInstance("X25519").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(key)));
        byte[] base = new byte[32]; base[0] = 9; pub = agree(base); code = "PVP-" + Base64.getUrlEncoder().withoutPadding().encodeToString(pub);
        for (String u : uris) hosts.add(new Mqtt(http, ex, u, this::receive));
    }
    /** Findet den Code auch mitten in einer kopierten Nachricht. */
    static String findCode(String text) { if (text == null) return null; Matcher m = CODE.matcher(text); return m.find() ? "PVP-" + m.group(1) : null; }
    private byte[] agree(byte[] raw) throws GeneralSecurityException {
        byte[] x = Arrays.copyOf(HEAD, 44); System.arraycopy(raw, 0, x, 12, 32); KeyAgreement a = KeyAgreement.getInstance("X25519"); a.init(priv);
        a.doPhase(KeyFactory.getInstance("X25519").generatePublic(new X509EncodedKeySpec(x)), true); return a.generateSecret();
    }
    private static byte[] mac(byte[] k, String l, byte[] d) throws GeneralSecurityException { Mac m = Mac.getInstance("HmacSHA256"); m.init(new SecretKeySpec(k, "HmacSHA256")); m.update(l.getBytes(StandardCharsets.UTF_8)); return m.doFinal(d); }
    boolean valid(String c) { try { return !c.equals(code) && peer(c) != null; } catch (GeneralSecurityException | IllegalArgumentException e) { return false; } }
    private Peer peer(String c) throws GeneralSecurityException {
        byte[] other = Base64.getUrlDecoder().decode(c.substring(4)), s = agree(other); HexFormat h = HexFormat.of();
        return new Peer(c, new SecretKeySpec(mac(s, "pvpmod1 key", pub), "AES"), new SecretKeySpec(mac(s, "pvpmod1 key", other), "AES"),
            "pvpmod1/" + h.formatHex(mac(s, "pvpmod1 topic", pub), 0, 16), "pvpmod1/" + h.formatHex(mac(s, "pvpmod1 topic", other), 0, 16), new long[2]);
    }
    void peers(Collection<String> codes) { peers(codes, meets); }
    void peers(Collection<String> codes, Map<String, byte[]> meet) {
        Map<String, Peer> m = new LinkedHashMap<>(); Set<String> t = new LinkedHashSet<>();
        for (String c : codes) try { Peer p = peers.get(c); if (p == null) p = peer(c); m.put(c, p); t.add(p.inTopic); } catch (GeneralSecurityException | RuntimeException e) { PvpMod.LOG.warn("Freundescode ungültig, wird übersprungen"); }
        peers = m; meets = Map.copyOf(meet); t.addAll(meets.keySet()); for (Mqtt h : hosts) h.topics(t);
    }
    boolean online() { for (Mqtt h : hosts) if (h.ready) return true; return false; }
    void send(String c, Object s) { Peer p = peers.get(c); if (p != null) seal(p.outTopic, p.out, s); }
    void hello(String topic, byte[] key, com.google.gson.JsonObject o) { seal(topic, new SecretKeySpec(key, "AES"), o); }
    private void seal(String topic, SecretKeySpec key, Object s) {
        if (!online()) return;
        try { ex.execute(() -> { try {
            byte[] n = new byte[12]; RND.nextBytes(n); Cipher a = Cipher.getInstance("AES/GCM/NoPadding"); a.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, n));
            byte[] e = a.doFinal(GSON.toJson(s).getBytes(StandardCharsets.UTF_8)), m = Arrays.copyOf(n, 12 + e.length); System.arraycopy(e, 0, m, 12, e.length);
            for (Mqtt h : hosts) h.publish(topic, m);
        } catch (GeneralSecurityException e) { PvpMod.LOG.warn("Senden fehlgeschlagen", e); } }); } catch (RejectedExecutionException ignored) {}
    }
    private void receive(String topic, byte[] m) {
        if (m.length < 28 || m.length > 16384) return;
        byte[] mk = meets.get(topic); if (mk != null) { try { Cipher a = Cipher.getInstance("AES/GCM/NoPadding"); a.init(Cipher.DECRYPT_MODE, new SecretKeySpec(mk, "AES"), new GCMParameterSpec(128, m, 0, 12)); var o = GSON.fromJson(new String(a.doFinal(m, 12, m.length - 12), StandardCharsets.UTF_8), com.google.gson.JsonObject.class); if (o != null) hellos.accept(topic, o); } catch (GeneralSecurityException | RuntimeException ignored) {} return; }
        for (Peer p : peers.values()) if (p.inTopic.equals(topic)) try {
            Cipher a = Cipher.getInstance("AES/GCM/NoPadding"); a.init(Cipher.DECRYPT_MODE, p.in, new GCMParameterSpec(128, m, 0, 12));
            com.google.gson.JsonObject j = GSON.fromJson(new String(a.doFinal(m, 12, m.length - 12), StandardCharsets.UTF_8), com.google.gson.JsonObject.class); if (j == null) return;
            if (j.has("k")) { FriendEvent e = GSON.fromJson(j, FriendEvent.class); if (e.t <= p.last[1] || !e.clean()) return; p.last[1] = e.t; events.accept(p.code, e); return; }
            FriendState s = GSON.fromJson(j, FriendState.class);
            // Kommt über beide Vermittler an: nur einmal und nie rückwärts verarbeiten.
            if (s == null || s.t <= p.last[0] || !s.clean()) return; p.last[0] = s.t; on.accept(p.code, s); return;
        } catch (GeneralSecurityException | RuntimeException e) { return; }
    }
    /** Erst nach allem schließen, was noch in der Warteschlange steht (Verschlüsseln, dann Senden), sonst geht die Abmeldung verloren. */
    void close() { try { ex.execute(() -> ex.execute(() -> { for (Mqtt h : hosts) h.close(); })); ex.schedule(ex::shutdownNow, 3, TimeUnit.SECONDS); } catch (RejectedExecutionException ignored) {} }
}
