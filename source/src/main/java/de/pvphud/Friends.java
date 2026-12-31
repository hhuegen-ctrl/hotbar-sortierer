package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
public final class Friends {
    static class Friend { String code = "", name = ""; boolean show = true; UUID id; long at; }
    static class Data { String key; List<Friend> list = new ArrayList<>(); List<String> relays = new ArrayList<>(List.of("wss://broker.hivemq.com:8884/mqtt", "wss://broker.emqx.io:8084/mqtt")); }
    record Seen(FriendState s, long at) {}
    static final int MAX = 20; private static final java.nio.file.Path FILE = Config.DIR.resolve("freunde.json");
    private static Data data; private static Link link; private static final Map<String, Seen> seen = new ConcurrentHashMap<>();
    private static String lastSent = ""; private static long lastAt, lastSlow; private static boolean told; private static int tick;
    static Data data() {
        if (data == null) { data = Config.read(FILE, Data.class); if (data == null) data = new Data(); if (data.list == null) data.list = new ArrayList<>(); data.list.removeIf(f -> f == null || f.id == null && Link.findCode(f.code) == null); for (Friend f : data.list) { if (f.name == null) f.name = ""; if (Link.findCode(f.code) == null) f.code = ""; }; if (data.relays == null || data.relays.isEmpty()) data.relays = new Data().relays; if (data.key == null) { data.key = Link.newKey(); save(); } }
        return data;
    }
    static void save() { Config.write(FILE, data()); }
    private static Link make(List<String> relays) { try { return new Link(data().key, relays, (c, s) -> { s.at = System.nanoTime(); seen.put(c, new Seen(s, s.at)); }); } catch (GeneralSecurityException | RuntimeException e) { PvpMod.LOG.error("Freunde-Schlüssel unlesbar, es wird ein neuer angelegt", e); data().key = Link.newKey(); save(); try { return new Link(data().key, relays, (c, s) -> { s.at = System.nanoTime(); seen.put(c, new Seen(s, s.at)); }); } catch (GeneralSecurityException x) { throw new IllegalStateException(x); } } }
    static String myCode() { if (link != null) return link.code; Link l = make(List.of()); String c = l.code; l.close(); return c; }
    /** Verbindet nur, wenn es Freunde gibt und die Funktion an ist. */
    static void refresh() {
        boolean want = Config.get().friends && !data().list.isEmpty();
        if (!want) { if (link != null) { bye(); link.close(); link = null; } seen.clear(); return; }
        if (link == null) { link = make(data().relays); link.events = (c, e) -> Minecraft.getInstance().execute(() -> Share.receive(c, e)); Link l = link; l.hellos = (t, o) -> Names.receive(l, t, o); } Map<String, byte[]> meet = new HashMap<>(); for (Friend f : data().list) if (f.id != null) meet.put(Names.topic(Names.me(), f.id), Names.key(Names.me(), f.id)); link.peers(data().list.stream().map(f -> f.code).filter(c -> !c.isEmpty()).toList(), meet); lastSent = "";
    }
    static Friend byId(UUID id) { for (Friend f : data().list) if (id.equals(f.id)) return f; return null; }
    /** Name oder Code. Der Name wird im Hintergrund bei Mojang nachgeschlagen, die Antwort kommt über done. */
    static void addName(String text, java.util.function.Consumer<String> done) {
        String n = text.strip(); if (Link.findCode(n) != null) { done.accept(add(n)); return; } if (n.isEmpty()) { done.accept("Schreib zuerst den Minecraft-Namen hinein."); return; }
        String bad = Names.check(n); if (bad != null) { done.accept(bad); return; } if (n.equalsIgnoreCase(me())) { done.accept("Das bist du selbst."); return; } done.accept("Suche " + n + " …");
        net.minecraft.util.Util.nonCriticalIoPool().execute(() -> { Names.Who w = null; try { w = Names.lookup.apply(n); } catch (RuntimeException e) { PvpMod.LOG.warn("Name nicht nachgeschlagen", e); } Names.Who x = w; Minecraft.getInstance().execute(() -> done.accept(x == null ? n + " nicht gefunden. Richtig geschrieben?" : add(x))); });
    }
    private static String add(Names.Who w) {
        if (w.id().equals(Names.me())) return "Das bist du selbst."; if (byId(w.id()) != null) return w.name() + " hast du schon eingetragen.";
        Friend f = null; for (Friend x : data().list) if (x.name.equalsIgnoreCase(w.name())) f = x; boolean neu = f == null; if (neu) { if (data().list.size() >= MAX) return "Mehr als " + MAX + " Freunde gehen nicht."; f = new Friend(); data().list.add(f); }
        f.id = w.id(); f.name = w.name(); save(); Config.get().friends = true; Config.save(); refresh(); return neu ? "Jetzt muss " + w.name() + " dich eintragen: " + me() : w.name() + " hast du schon.";
    }
    /** Der Freund hat mich auch eingetragen und sein Konto ist bestätigt. */
    static void accept(Friend f, String code, long at) {
        for (Friend x : List.copyOf(data().list)) if (x != f && x.code.equals(code)) { f.show = x.show; data().list.remove(x); }
        boolean neu = f.code.isEmpty(); seen.remove(f.code); f.code = code; f.at = at; save(); refresh(); if (neu) PvpMod.msg(f.name + " ist jetzt dein Freund"); if (Minecraft.getInstance().screen instanceof FriendsScreen s) { if (neu) s.info = f.name + " ist jetzt dein Freund!"; s.again(); }
    }
    static String add(String text) {
        String c = Link.findCode(text); if (c == null) return "Kein Code in der Zwischenablage. Kopiere zuerst den Code deines Freundes.";
        if (c.equals(myCode())) return "Das ist dein eigener Code. Du brauchst den von deinem Freund.";
        for (Friend f : data().list) if (f.code.equals(c)) return "Diesen Freund hast du schon."; if (data().list.size() >= MAX) return "Mehr als " + MAX + " Freunde gehen nicht.";
        Link l = make(List.of()); boolean ok = l.valid(c); l.close(); if (!ok) return "Dieser Code ist ungültig.";
        Friend f = new Friend(); f.code = c; data().list.add(f); save(); Config.get().friends = true; Config.save(); refresh(); return "Hinzugefügt! Dein Freund muss deinen Code auch einfügen.";
    }
    static void remove(Friend f) { if (link != null) { FriendState s = new FriendState(); s.n = me(); s.t = System.currentTimeMillis(); link.send(f.code, s); } if (f.id != null) Names.forget(f.id); data().list.remove(f); seen.remove(f.code); save(); refresh(); }
    static FriendState state(Friend f) { Seen s = seen.get(f.code); return s == null || !s.s.on || System.nanoTime() - s.at > 16_000_000_000L ? null : s.s; }
    static boolean connected() { return link != null && link.online(); }
    private static String me() { return Minecraft.getInstance().getUser().getName(); }
    static String serverId() { String ip = Waypoints.serverIp(); if (ip == null) return null; try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(ip.getBytes(StandardCharsets.UTF_8)), 0, 8); } catch (NoSuchAlgorithmException e) { return null; } }
    private static int apples(net.minecraft.world.entity.player.Player p, net.minecraft.world.item.Item i) { int n = 0; for (var s : p.getInventory().getNonEquipmentItems()) if (s.is(i)) n += s.getCount(); if (p.getOffhandItem().is(i)) n += p.getOffhandItem().getCount(); return n; }
    /** Im Kampf wichtigste Effekte zuerst, danach nach Restzeit. */
    private static final List<String> RANK = List.of("strength", "speed", "resistance", "fire_resistance", "regeneration", "absorption", "slow_falling", "invisibility", "weakness", "poison", "slowness", "wither");
    private static FriendState.Fx[] top(net.minecraft.world.entity.player.Player p) {
        record R(int rank, FriendState.Fx f) {} List<R> l = new ArrayList<>();
        for (var e : p.getActiveEffects()) { var id = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value()); if (id == null || !e.showIcon()) continue; var f = new FriendState.Fx(); f.i = id.toString(); f.a = Mth.clamp(e.getAmplifier(), 0, 255); f.d = e.isInfiniteDuration() ? -1 : Mth.clamp((e.getDuration() + 19) / 20, 0, 999999); int r = RANK.indexOf(id.getPath()); l.add(new R(r < 0 ? 99 : r, f)); }
        l.sort(Comparator.comparingInt(R::rank).thenComparingInt(r -> r.f.d < 0 ? Integer.MIN_VALUE : -r.f.d)); return l.stream().limit(3).map(R::f).toArray(FriendState.Fx[]::new);
    }
    /** Vergleichstext: ablaufende Zeit allein zählt nicht als Änderung. */
    private static String key(FriendState s) { int[] d = new int[s.fx.length]; long sec = System.nanoTime() / 1_000_000_000L; for (int i = 0; i < d.length; i++) { d[i] = s.fx[i].d; if (d[i] >= 0) s.fx[i].d = (int) ((d[i] + sec + 2) / 5 % 999999); } String j = Config.GSON.toJson(s); for (int i = 0; i < d.length; i++) s.fx[i].d = d[i]; return j; }
    /** Nur im Test: Einzelspielerwelt zählt als gemeinsamer Server. */
    static boolean testLocal;
    static boolean sameServer(FriendState s) { return here(s.srv); }
    static boolean here(String srv) { return testLocal || srv != null && srv.equals(serverId()); }
    private static long lastEvent; static void event(String code, FriendEvent e) { if (link == null) return; e.t = lastEvent = Math.max(lastEvent + 1, System.currentTimeMillis()); link.send(code, Config.GSON.fromJson(Config.GSON.toJsonTree(e), FriendEvent.class)); }
    static boolean low(FriendState s) { return s.hp > 0 && s.hp < 8; }
    private static final Map<String, Long> helped = new HashMap<>(); private static final Set<String> wasLow = new HashSet<>();
    private static void help() {
        for (Friend f : data().list) { FriendState s = state(f); boolean l = s != null && low(s); if (!l) { wasLow.remove(f.code); continue; } if (!wasLow.add(f.code) || !f.show || !Config.get().helpAlarm) continue; long now = System.currentTimeMillis(); if (now - helped.getOrDefault(f.code, 0L) < 10000) continue; helped.put(f.code, now);
            Alerts.show(s.n + " braucht Hilfe! " + PvpHud.heartText(s.hp) + " \u2764", 0xFF6B6B, 3000); Alerts.sound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 1, 1.4f); }
    }
    static FriendState mine(Minecraft mc) {
        var p = mc.player; FriendState s = new FriendState(); s.on = true; s.n = me(); s.hp = Mth.clamp(Math.round(p.getHealth() * 2) / 2f, 0, 2048); s.max = Mth.clamp(p.getMaxHealth(), 1, 2048); s.abs = Mth.clamp(Math.round(p.getAbsorptionAmount()), 0, 2048); s.food = Mth.clamp(p.getFoodData().getFoodLevel(), 0, 20);
        EquipmentSlot[] e = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}; s.a = new FriendState.Item[4]; for (int i = 0; i < 4; i++) s.a[i] = FriendState.Item.of(p.getItemBySlot(e[i]), 1);
        s.m = FriendState.Item.of(p.getMainHandItem(), PvpHud.count(p, p.getMainHandItem())); s.o = FriendState.Item.of(p.getOffhandItem(), PvpHud.count(p, p.getOffhandItem()));
        s.ga = apples(p, net.minecraft.world.item.Items.GOLDEN_APPLE); s.ega = apples(p, net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE); s.fx = top(p); s.srv = serverId(); s.dim = Waypoints.dim(); if (Config.get().shareCoords) s.pos = new int[]{p.getBlockX(), p.getBlockY(), p.getBlockZ()}; return s;
    }
    static void tick(Minecraft mc) {
        if (link == null || ++tick % 10 != 0) return; Names.tick(link);
        if (mc.player == null) { if (told) { bye(); told = false; } return; }
        help(); if (!link.online()) return;
        FriendState s = mine(mc); String j = key(s); long now = System.currentTimeMillis(); boolean beat = now - lastAt >= 5000, slow = now - lastSlow >= 10000;
        // Bei vielen Freunden seltener senden, damit der Vermittler nicht überlastet wird.
        int online = 0; for (Friend f : data().list) if (state(f) != null) online++;
        if (j.equals(lastSent) && !beat && !slow || now - lastAt < online * 150L) return; s.t = now; boolean any = false;
        for (Friend f : data().list) { boolean on = state(f) != null; if (on || slow) { link.send(f.code, s); any = true; } }
        if (slow) lastSlow = now; if (any) { lastSent = j; lastAt = now; told = true; }
        for (Friend f : data().list) { Seen x = seen.get(f.code); if (x != null && !x.s.n.equals(f.name)) { f.name = x.s.n; save(); } }
    }
    static void bye() { if (link == null) return; FriendState s = new FriendState(); s.n = me(); s.t = System.currentTimeMillis(); for (Friend f : data().list) link.send(f.code, s); lastSent = ""; }
}
