package de.pvphud;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.util.*;
import net.minecraft.world.entity.player.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import java.util.function.*;
/** Freunde per Minecraft-Name. Beide tragen sich gegenseitig ein, dann tauschen die Mods ihre Codes aus.
 *  Jede Nachricht ist mit dem Konto-Schlüssel unterschrieben, den Mojang jedem echten Konto gibt. Nur den Namen zu kennen reicht also nicht. */
final class Names {
    record Who(UUID id, String name) {}
    /** Schlägt den Namen bei Mojang nach. Im Test ersetzbar, genauso wie Schlüssel und Prüfung. */
    static Function<String, Who> lookup = n -> Minecraft.getInstance().services().profileRepository().findProfileByName(n).map(x -> new Who(x.id(), x.name())).orElse(null);
    static Supplier<java.util.concurrent.CompletableFuture<Optional<ProfileKeyPair>>> keys = () -> Minecraft.getInstance().getProfileKeyPairManager().prepareKeyPair();
    static Supplier<SignatureValidator> mojang = () -> Minecraft.getInstance().services().profileKeySignatureValidator();
    private static ProfileKeyPair pair; private static long keyAt; private static boolean asked; private static final Map<UUID, Long> sent = new HashMap<>(), replied = new HashMap<>();
    static boolean noKey() { return asked && pair == null; }
    static String check(String name) { return name.matches("[A-Za-z0-9_]{1,16}") ? null : "So heißt kein Konto: nur Buchstaben, Zahlen und _"; }
    private static byte[] hash(String label, UUID a, UUID b) {
        String x = a.toString(), y = b.toString(); if (x.compareTo(y) > 0) { String t = x; x = y; y = t; }
        try { return MessageDigest.getInstance("SHA-256").digest(("pvpmod1 " + label + "|" + x + "|" + y).getBytes(StandardCharsets.UTF_8)); } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    static String topic(UUID a, UUID b) { return "pvpmod1/n" + HexFormat.of().formatHex(hash("topic", a, b), 0, 16); }
    static byte[] key(UUID a, UUID b) { return hash("key", a, b); }
    private static byte[] text(UUID from, UUID to, String code, long t) { return ("pvpmod1 add|" + from + "|" + to + "|" + code + "|" + t).getBytes(StandardCharsets.UTF_8); }
    static JsonObject build(ProfileKeyPair k, UUID from, UUID to, String code, long t, boolean want) throws GeneralSecurityException {
        Signature s = Signature.getInstance("SHA256withRSA"); s.initSign(k.privateKey()); s.update(text(from, to, code, t)); var b = Base64.getEncoder(); var d = k.publicKey().data(); JsonObject o = new JsonObject();
        o.addProperty("f", from.toString()); o.addProperty("c", code); o.addProperty("t", t); o.addProperty("w", want); o.addProperty("x", d.expiresAt().toEpochMilli());
        o.addProperty("p", b.encodeToString(d.key().getEncoded())); o.addProperty("m", b.encodeToString(d.keySignature())); o.addProperty("s", b.encodeToString(s.sign())); return o;
    }
    /** Code des Freundes, wenn wirklich sein Konto unterschrieben hat, sonst null. */
    static String verify(JsonObject o, UUID from, UUID to, SignatureValidator mojang, long now) {
        try {
            if (mojang == null || !from.toString().equals(o.get("f").getAsString())) return null; String code = o.get("c").getAsString(); long t = o.get("t").getAsLong();
            if (Math.abs(now - t) > 900_000 || !code.equals(Link.findCode(code))) return null; var b = Base64.getDecoder();
            var data = new ProfilePublicKey.Data(Instant.ofEpochMilli(o.get("x").getAsLong()), Crypt.byteToPublicKey(b.decode(o.get("p").getAsString())), b.decode(o.get("m").getAsString()));
            if (data.hasExpired(ProfilePublicKey.EXPIRY_GRACE_PERIOD)) return null;
            return ProfilePublicKey.createValidated(mojang, from, data).createSignatureValidator().validate(text(from, to, code, t), b.decode(o.get("s").getAsString())) ? code : null;
        } catch (Exception e) { return null; }
    }
    static UUID me() { return Minecraft.getInstance().getUser().getProfileId(); }
    /** Läuft im Spiel-Thread, zweimal pro Sekunde. */
    static void tick(Link link) {
        boolean need = false; for (var f : Friends.data().list) if (f.id != null && f.code.isEmpty()) need = true;
        if (need) prepare(); if (!need || pair == null || !link.online()) return; long now = System.currentTimeMillis();
        for (var f : Friends.data().list) if (f.id != null && f.code.isEmpty() && now - sent.getOrDefault(f.id, 0L) >= 15000) { sent.put(f.id, now); send(link, f.id, true); }
    }
    private static void prepare() {
        long now = System.currentTimeMillis(); if (pair != null && !pair.dueRefresh() || now - keyAt < 60000) return; keyAt = now;
        keys.get().whenComplete((o, e) -> Minecraft.getInstance().execute(() -> { asked = true; if (o != null && o.isPresent()) pair = o.get(); else PvpMod.LOG.warn("Kein Konto-Schlüssel von Mojang bekommen, Freunde per Name warten noch", e); }));
    }
    private static void send(Link link, UUID to, boolean want) { try { link.hello(topic(me(), to), key(me(), to), build(pair, me(), to, link.code, System.currentTimeMillis(), want)); } catch (GeneralSecurityException e) { PvpMod.LOG.warn("Freundschaftsanfrage fehlgeschlagen", e); } }
    static void forget(UUID id) { sent.remove(id); replied.remove(id); }
    /** Kommt vom Netz-Thread. */
    static void receive(Link link, String topic, JsonObject o) {
        UUID me = me(), id; try { id = UUID.fromString(o.get("f").getAsString()); } catch (RuntimeException e) { return; } if (id.equals(me) || !topic.equals(topic(me, id))) return;
        String code = verify(o, id, me, mojang.get(), System.currentTimeMillis()); if (code == null || !link.valid(code)) return; long t = o.get("t").getAsLong(); boolean want = o.has("w") && o.get("w").getAsBoolean();
        Minecraft.getInstance().execute(() -> {
            var f = Friends.byId(id); if (f == null) return; if (t > f.at && !code.equals(f.code)) Friends.accept(f, code, t);
            if (!want) return; prepare(); long now = System.currentTimeMillis(); if (pair != null && now - replied.getOrDefault(id, 0L) >= 5000) { replied.put(id, now); send(link, id, false); }
        });
    }
}
