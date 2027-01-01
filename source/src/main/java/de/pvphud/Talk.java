package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import java.util.*;
/** Freunde-Chat und „Komm her“. Läuft über dieselbe verschlüsselte Verbindung wie die Werte, auch zwischen verschiedenen Servern. */
final class Talk {
    record Line(String code, String name, String text, boolean mine) {} record Call(String code, String name, FriendEvent e, long at) {}
    static final List<Line> lines = new ArrayList<>(); static final Map<String, Call> calls = new LinkedHashMap<>(); static int unread; private static final Map<String, Deque<Long>> rate = new HashMap<>(); private static long lastSend, lastCall;
    static List<Friends.Friend> online() { return Friends.data().list.stream().filter(f -> Friends.state(f) != null).toList(); }
    private static void add(Line l) { lines.add(l); while (lines.size() > 200) lines.remove(0); }
    /** null, wenn es geklappt hat. */
    static String send(Friends.Friend to, String text) {
        String t = FriendEvent.text(text, 200); if (t.isEmpty()) return "Schreib zuerst etwas hinein."; var l = to == null ? online() : Friends.state(to) == null ? List.<Friends.Friend>of() : List.of(to); if (l.isEmpty()) return to == null ? "Gerade ist kein Freund online." : to.name + " ist gerade offline."; long now = System.currentTimeMillis(); if (now - lastSend < 400) return "Nicht so schnell!"; lastSend = now;
        for (var f : l) { FriendEvent e = new FriendEvent(); e.k = "msg"; e.msg = t; Friends.event(f.code, e); } add(new Line(to == null ? "" : to.code, "Du" + (to == null ? "" : " an " + to.name), t, true)); return null;
    }
    static String call(Friends.Friend to) {
        Minecraft mc = Minecraft.getInstance(); String ip = Waypoints.serverIp(); if (mc.player == null || ip == null || mc.hasSingleplayerServer() && !Friends.testLocal) return "Das geht nur auf einem Server."; var l = to == null ? online() : Friends.state(to) == null ? List.<Friends.Friend>of() : List.of(to); if (l.isEmpty()) return to == null ? "Gerade ist kein Freund online." : to.name + " ist gerade offline."; long now = System.currentTimeMillis(); if (now - lastCall < 5000) return "Warte kurz, bevor du nochmal rufst."; lastCall = now;
        for (var f : l) { FriendEvent e = new FriendEvent(); e.k = "come"; e.host = ip; e.srv = Friends.serverId(); e.dim = Waypoints.dim(); e.x = mc.player.getBlockX(); e.y = mc.player.getBlockY(); e.z = mc.player.getBlockZ(); Friends.event(f.code, e); } PvpMod.msg(l.size() == 1 ? l.get(0).name + " gerufen" : l.size() + " Freunde gerufen"); return null;
    }
    static void receive(Friends.Friend f, FriendEvent e) {
        long now = System.currentTimeMillis(); var q = rate.computeIfAbsent(f.code, k -> new ArrayDeque<>()); while (!q.isEmpty() && now - q.peek() > 5000) q.poll(); if (q.size() >= 8) return; q.add(now); String n = f.name.isEmpty() ? "Freund" : f.name; Minecraft mc = Minecraft.getInstance();
        if (e.k.equals("come")) { calls.put(f.code, new Call(f.code, n, e, now)); Alerts.show(n + " ruft dich! Drück " + PvpMod.name(PvpMod.MENU), 0x7BE38B, 5000); Alerts.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 1.2f); return; }
        if (!Config.get().friendChat) return; add(new Line(f.code, n, e.msg, false)); if (mc.screen instanceof TalkScreen) return; unread++;
        if (mc.player != null) { mc.player.displayClientMessage(Component.literal("[Freund] ").withColor(Draw.ACCENT & 0xFFFFFF).append(Component.literal(n + ": ").withColor(0x7BE38B)).append(Component.literal(e.msg).withColor(0xF2F4F7)), false); Alerts.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, .6f, 1.5f); }
    }
    static List<Call> open() { long now = System.currentTimeMillis(); calls.values().removeIf(c -> now - c.at > 180_000 || Friends.data().list.stream().noneMatch(f -> f.code.equals(c.code))); return new ArrayList<>(calls.values()); }
}
