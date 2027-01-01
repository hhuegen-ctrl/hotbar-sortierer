package de.pvphud;
import com.sun.jna.*;
import com.sun.jna.platform.win32.*;
import com.sun.jna.platform.win32.COM.Unknown;
import com.sun.jna.ptr.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
/** Eigener kleiner Prozess unter Windows: steuert Spotify und Amazon Music (nur diese beiden) über den Lautstärkemixer und die Medientasten.
 *  Getrennt von Minecraft, damit ein Fehler hier nie das Spiel abstürzen lässt. Ohne Minecraft-Klassen! Endet von selbst, wenn das Spiel zu ist. */
public final class MediaHelper {
    private static final Map<String, String> APPS = Map.of("spotify.exe", "Spotify", "amazon music.exe", "Amazon Music");
    private static final class Com extends Unknown {
        Com(Pointer p) { super(p); }
        int call(int i, Object... a) { Object[] b = new Object[a.length + 1]; b[0] = getPointer(); System.arraycopy(a, 0, b, 1, a.length); return _invokeNativeInt(i, b); }
        Com get(int i, Object... a) { PointerByReference r = new PointerByReference(); Object[] b = Arrays.copyOf(a, a.length + 1); b[a.length] = r; return call(i, b) == 0 && r.getValue() != null ? new Com(r.getValue()) : null; }
        Com as(String iid) { return get(0, new Guid.REFIID(new Guid.IID(iid))); }
    }
    private record Session(String app, int pid, Com vol, boolean active) {}
    private static float base = -1, duck = -1; private static Path save; private static String lastLine = "";
    private static String app(int pid) { return ProcessHandle.of(pid).flatMap(h -> h.info().command()).map(c -> APPS.get(c.substring(Math.max(c.lastIndexOf('\\'), c.lastIndexOf('/')) + 1).toLowerCase(Locale.ROOT))).orElse(null); }
    /** Alle Tonausgaben durchgehen, falls die Musik über ein anderes Gerät läuft als das Spiel. */
    private static List<Session> sessions() {
        List<Session> out = new ArrayList<>(); PointerByReference r = new PointerByReference();
        if (Ole32.INSTANCE.CoCreateInstance(new Guid.GUID("{BCDE0395-E52F-467C-8E3D-C4579291692E}"), null, WTypes.CLSCTX_ALL, new Guid.GUID("{A95664D2-9614-4F35-A746-DE8DB63617E6}"), r).intValue() != 0) return out;
        Com en = new Com(r.getValue()), devs = en.get(3, 0, 1); en.Release(); if (devs == null) return out; IntByReference n = new IntByReference(); devs.call(3, n);
        for (int d = 0; d < n.getValue(); d++) { Com dev = devs.get(4, d); if (dev == null) continue; Com man = dev.get(3, new Guid.REFIID(new Guid.IID("{77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F}")), WTypes.CLSCTX_ALL, Pointer.NULL); dev.Release(); if (man == null) continue; Com li = man.get(5); man.Release(); if (li == null) continue; IntByReference m = new IntByReference(); li.call(3, m);
            for (int i = 0; i < m.getValue(); i++) { Com s = li.get(4, i); if (s == null) continue; Com c2 = s.as("{BFB7FF88-7239-4FC9-8FA2-07C950BE9C6D}"); IntByReference pid = new IntByReference(), st = new IntByReference(); if (c2 != null) { c2.call(14, pid); c2.call(3, st); c2.Release(); } String a = pid.getValue() == 0 ? null : app(pid.getValue()); Com v = a == null ? null : s.as("{87CE5498-68D6-44E5-9215-6DA47EF883D8}"); s.Release(); if (v != null) out.add(new Session(a, pid.getValue(), v, st.getValue() == 1)); }
            li.Release(); }
        devs.Release(); return out;
    }
    private static float get(Com v) { FloatByReference f = new FloatByReference(); return v.call(4, f) == 0 ? f.getValue() : -1; }
    private static void put(Com v, float f) { v.call(3, Math.max(0, Math.min(1, f)), Pointer.NULL); }
    /** Spotify zeigt im Fenstertitel „Künstler - Lied“, solange etwas läuft. */
    private static String title() {
        String[] t = {""}; User32.INSTANCE.EnumWindows((w, x) -> { if (!User32.INSTANCE.IsWindowVisible(w)) return true; IntByReference pid = new IntByReference(); User32.INSTANCE.GetWindowThreadProcessId(w, pid); if (!"Spotify".equals(app(pid.getValue()))) return true; char[] b = new char[256]; int n = User32.INSTANCE.GetWindowText(w, b, 256); String s = new String(b, 0, Math.max(0, n)); if (s.contains(" - ")) { t[0] = s; return false; } return true; }, null); return t[0];
    }
    private static void step() {
        List<Session> l = sessions(); Session main = null; for (Session s : l) if (main == null || s.active && !main.active) main = s; float now = main == null ? -1 : get(main.vol);
        if (main != null && duck >= 0) { if (base < 0) { base = now; write(); } float to = Math.min(base, duck); for (Session s : l) if (get(s.vol) > to + .004f) put(s.vol, Math.max(to, get(s.vol) - .2f)); }
        else if (main != null && base >= 0) { boolean done = true; for (Session s : l) { float v = get(s.vol), to = Math.min(base, v + .06f); if (v < base - .004f) { put(s.vol, to); if (to < base - .004f) done = false; } } if (done) { base = -1; write(); } }
        String line = main == null ? "aus" : "an\t" + main.app + "\t" + (main.active ? 1 : 0) + "\t" + Math.round((base >= 0 ? base : now) * 100) + "\t" + Math.round(get(main.vol) * 100) + "\t" + (main.app.equals("Spotify") ? title().replaceAll("[\\p{Cntrl}]", " ") : ""); for (Session s : l) s.vol.Release();
        if (!line.equals(lastLine)) { lastLine = line; System.out.println(line); System.out.flush(); }
    }
    /** Merkt sich die alte Lautstärke auf der Festplatte, damit sie auch nach einem Absturz zurückkommt. */
    private static void write() { try { if (base < 0) Files.deleteIfExists(save); else Files.writeString(save, String.valueOf(base)); } catch (IOException ignored) {} }
    private static void volume(float v) { if (base >= 0) { base = v; write(); } if (duck < 0 || base < 0) { base = -1; write(); for (Session s : sessions()) { put(s.vol, v); s.vol.Release(); } } }
    private static void key(int vk) { User32.INSTANCE.keybd_event((byte) vk, (byte) 0, 1, 0); User32.INSTANCE.keybd_event((byte) vk, (byte) 0, 3, 0); }
    private interface User32 extends com.sun.jna.platform.win32.User32 { User32 INSTANCE = Native.load("user32", User32.class, com.sun.jna.win32.W32APIOptions.DEFAULT_OPTIONS); void keybd_event(byte vk, byte scan, int flags, int extra); }
    public static void main(String[] a) throws Exception {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8)); save = Path.of(a[0]); BlockingQueue<String> q = new LinkedBlockingQueue<>();
        Thread in = new Thread(() -> { try (BufferedReader r = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) { for (String s; (s = r.readLine()) != null; ) q.add(s); } catch (IOException ignored) {} q.add("ende"); }); in.setDaemon(true); in.start();
        Ole32.INSTANCE.CoInitializeEx(null, 0); if (Files.exists(save)) try { float f = Float.parseFloat(Files.readString(save).strip()); if (f > 0 && f <= 1) base = f; } catch (Exception ignored) {}
        while (true) {
            String c = q.poll(duck >= 0 || base >= 0 ? 80 : 700, TimeUnit.MILLISECONDS);
            if (c != null) switch (c.split(" ")[0]) {
                case "leise" -> duck = Integer.parseInt(c.split(" ")[1]) / 100f; case "normal" -> duck = -1; case "laut" -> volume(Integer.parseInt(c.split(" ")[1]) / 100f);
                case "pause" -> key(0xB3); case "weiter" -> key(0xB0); case "zurueck" -> key(0xB1);
                case "ende" -> { duck = -1; for (int i = 0; i < 40 && base >= 0; i++) { step(); if (lastLine.equals("aus")) break; } return; } default -> { } }
            step();
        }
    }
}
