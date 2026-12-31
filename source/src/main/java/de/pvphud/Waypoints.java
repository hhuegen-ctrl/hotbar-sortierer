package de.pvphud;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import java.util.*;
public class Waypoints {
    static class Data { List<Waypoint> list = new ArrayList<>(); Map<String, List<Waypoint>> friends = new TreeMap<>(); }
    private static String key; private static Data data = new Data();
    /** Eigene Datei pro Welt bzw. Server. */
    static String worldKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        if (mc.getSingleplayerServer() != null)
            return "welt_" + clean(mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString());
        String ip = serverIp();
        return ip == null ? "server_unbekannt" : "server_" + clean(ip);
    }
    static String serverIp() {
        var s = Minecraft.getInstance().getCurrentServer();
        return s == null ? null : s.ip.toLowerCase(Locale.ROOT).trim();
    }
    private static String clean(String s) { return s.replaceAll("[^A-Za-z0-9._-]", "_") + "_" + Integer.toHexString(s.hashCode()); }
    private static Object lastLevel = new Object();
    static void sync() {
        Object level = Minecraft.getInstance().level; if (level == lastLevel) return; lastLevel = level;
        String k = worldKey();
        if (Objects.equals(k, key)) return;
        key = k; data = new Data();
        if (k != null) { Data d = Config.read(Config.DIR.resolve("waypoints").resolve(k + ".json"), Data.class); if (d != null && d.list != null) { d.list.removeIf(Objects::isNull); if (d.friends == null) d.friends = new TreeMap<>(); d.friends.values().removeIf(Objects::isNull); data = d; } }
    }
    public static List<Waypoint> all() { sync(); return data.list; }
    public static List<Waypoint> here() {
        String d = dim(); List<Waypoint> r = new ArrayList<>();
        for (Waypoint w : all()) if (w.dim.equals(d)) { if (w.death > 0) w.extra = Combat.timer(w.death); r.add(w); }
        return r;
    }
    /** Eigene und die von Freunden geteilten Waypoints dieser Welt. */
    public static List<Waypoint> shown() {
        List<Waypoint> r = here(); if (!Config.get().friendWaypoints || !Config.get().friends) return r; String d = dim();
        for (var f : Friends.data().list) if (f.show) for (Waypoint w : data.friends.getOrDefault(f.code, List.of())) if (w.dim.equals(d)) { w.extra = "  von " + (f.name.isEmpty() ? "Freund" : f.name); r.add(w); }
        return r;
    }
    static List<Waypoint> from(String code) { sync(); return data.friends.getOrDefault(code, List.of()); }
    static void friend(String code, List<Waypoint> l) { sync(); if (Config.GSON.toJson(l).equals(Config.GSON.toJson(from(code)))) return; if (l.isEmpty()) data.friends.remove(code); else data.friends.put(code, l); save(); }
    public static String dim() { var l = Minecraft.getInstance().level; return l == null ? "" : l.dimension().identifier().toString(); }
    public static void save() { sync(); if (key != null) Config.write(Config.DIR.resolve("waypoints").resolve(key + ".json"), data); }
}
