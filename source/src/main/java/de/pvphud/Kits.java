package de.pvphud;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import java.util.*;
/** Kit-Bild: merkt sich, wie das Inventar aussehen soll, und zeigt, was fehlt. Sortiert nichts von selbst. */
class Kits extends Panel {
    static class Kit { String name = ""; Map<Integer, JsonElement> slots = new TreeMap<>(); } static class Data { List<Kit> list = new ArrayList<>(); } static final int SLOTS = 41, MAX = 10;
    private static final java.nio.file.Path FILE = Config.DIR.resolve("kits.json"); private static Data data; private static int pick; private ItemStack[] want; private long at; private ItemStack[] have; private List<String> missing = List.of(); private int right;
    static Data data() { if (data == null) { data = Config.read(FILE, Data.class); if (data == null || data.list == null) data = new Data(); data.list.removeIf(k -> k == null || k.slots == null); } return data; }
    /** null, wenn es geklappt hat. */
    static String save(String n) { var p = Minecraft.getInstance().player; if (p == null) return "Geht nur in einer Welt."; if (n.isBlank()) return "Gib deinem Kit einen Namen."; if (data().list.size() >= MAX) return "Mehr als 10 Kits gehen nicht."; Kit k = new Kit(); k.name = FriendEvent.text(n, 20); var ops = p.registryAccess().createSerializationContext(JsonOps.INSTANCE); for (int i = 0; i < SLOTS; i++) { ItemStack s = p.getInventory().getItem(i); int q = i; if (!s.isEmpty()) ItemStack.CODEC.encodeStart(ops, s).result().ifPresent(j -> k.slots.put(q, j)); } data().list.add(k); pick = data().list.size() - 1; Config.write(FILE, data); return null; }
    static ItemStack[] load(Kit k) { ItemStack[] r = new ItemStack[SLOTS]; Arrays.fill(r, ItemStack.EMPTY); var p = Minecraft.getInstance().player; if (p == null) return r; var ops = p.registryAccess().createSerializationContext(JsonOps.INSTANCE); k.slots.forEach((i, j) -> { if (i >= 0 && i < SLOTS) ItemStack.CODEC.parse(ops, j).result().ifPresent(s -> r[i] = s); }); return r; }
    /** Was fehlt im ganzen Inventar, egal in welchem Fach? */
    static List<String> missing(ItemStack[] want, ItemStack[] have) { Map<net.minecraft.world.item.Item, Integer> m = new LinkedHashMap<>(); for (ItemStack s : want) if (!s.isEmpty()) m.merge(s.getItem(), s.getCount(), Integer::sum); for (ItemStack s : have) if (!s.isEmpty() && m.containsKey(s.getItem())) m.merge(s.getItem(), -s.getCount(), Integer::sum); List<String> l = new ArrayList<>(); m.forEach((i, n) -> { if (n > 0) l.add(n + "x " + new ItemStack(i).getHoverName().getString()); }); return l; }
    Kits(Screen p) { super(p, "Kit-Bild", 340, 236); }
    @Override protected void init() {
        ph = Math.min(236, height - 4); place(); var l = data().list; pick = l.isEmpty() ? 0 : Math.floorMod(pick, l.size()); want = l.isEmpty() ? null : load(l.get(pick)); at = 0; int y = py + ph - 24; addRenderableWidget(new Ui.Button(px + 12, y, 100, 18, "Inventar merken", () -> minecraft.setScreen(new AskScreen(this, "Kit speichern", "So wie dein Inventar jetzt gerade ist.", "Name, z. B. Crystal-Kit", 20, List.of(), new AskScreen.Act("Speichern", Kits::save)))).accent());
        if (!l.isEmpty()) { addRenderableWidget(new Ui.Button(px + 118, y, 66, 18, "Löschen", () -> minecraft.setScreen(new SureScreen(this, "Kit löschen?", "Ja, löschen", () -> { data().list.remove(pick); Config.write(FILE, data); }, l.get(pick).name, "Dein echtes Inventar bleibt, wie es ist."))).danger()); if (l.size() > 1) { addRenderableWidget(new Ui.Button(px + 12, py + 29, 18, 16, "<", () -> { pick--; rebuildWidgets(); })); addRenderableWidget(new Ui.Button(px + 196, py + 29, 18, 16, ">", () -> { pick++; rebuildWidgets(); })); } } addRenderableWidget(new Ui.Button(px + pw - 102, y, 90, 18, "Zurück", this::onClose));
    }
    private int[] pos(int i) { int x = px + 14, y = py + 52; return i < 9 ? new int[]{x + 24 + i * 20, y + 68} : i < 36 ? new int[]{x + 24 + (i - 9) % 9 * 20, y + (i - 9) / 9 * 20} : i < 40 ? new int[]{x, y + (39 - i) * 20} : new int[]{x, y + 88}; }
    @Override void paint(GuiGraphics g, int mx, int my, float t) {
        super.paint(g, mx, my, t); if (want == null) { g.drawCenteredString(font, "Räum dein Inventar so ein, wie du es magst,", px + pw / 2, py + 90, Draw.TEXT); g.drawCenteredString(font, "und klick dann auf „Inventar merken“.", px + pw / 2, py + 102, Draw.TEXT); return; } var l = data().list; g.drawCenteredString(font, l.get(pick).name + (l.size() > 1 ? "  (" + (pick + 1) + "/" + l.size() + ")" : ""), px + 113, py + 33, Draw.ACCENT);
        if (System.currentTimeMillis() - at > 400 && minecraft.player != null) { at = System.currentTimeMillis(); have = new ItemStack[SLOTS]; Inventory v = minecraft.player.getInventory(); right = 0; for (int i = 0; i < SLOTS; i++) { have[i] = v.getItem(i); } missing = missing(want, have); } if (have == null) return; int ok = 0, all = 0;
        for (int i = 0; i < SLOTS; i++) { int[] p = pos(i); ItemStack w = want[i], h = have[i]; boolean good = w.isEmpty() || h.is(w.getItem()); if (!w.isEmpty()) { all++; if (good) ok++; } Draw.round(g, p[0], p[1], 18, 18, w.isEmpty() ? 0x14FFFFFF : good ? 0x407BE38B : 0x60FF5C5C); if (!w.isEmpty()) { g.renderItem(w, p[0] + 1, p[1] + 1); g.renderItemDecorations(font, w, p[0] + 1, p[1] + 1); if (mx >= p[0] && my >= p[1] && mx < p[0] + 18 && my < p[1] + 18) g.setTooltipForNextFrame(font, w, mx, my); } }
        int x = px + 224; g.drawString(font, ok + " von " + all + " richtig", x, py + 33, ok == all ? 0xFF7BE38B : 0xFFFFD54F, false); g.drawString(font, missing.isEmpty() ? "Du hast alles dabei" : "Das fehlt dir:", x, py + 50, missing.isEmpty() ? 0xFF7BE38B : 0xFFFF8A8A, false); for (int i = 0; i < Math.min(9, missing.size()); i++) g.drawString(font, i == 8 && missing.size() > 9 ? "und " + (missing.size() - 8) + " mehr" : font.plainSubstrByWidth(missing.get(i), pw - 236), x, py + 62 + i * 11, 0xFFC5CBD3, false); g.drawString(font, "Grün: liegt richtig. Rot: liegt falsch oder fehlt.", px + 14, py + ph - 38, Draw.MUTED, false);
    }
}
