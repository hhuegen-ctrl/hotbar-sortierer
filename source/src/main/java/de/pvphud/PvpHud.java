package de.pvphud;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
public final class PvpHud {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] EMPTY = {"helmet", "chestplate", "leggings", "boots"};
    private static int lastHealth, shownHealth; private static long lastChange, blinkEnd;
    /** Dauerhaft eingeschaltete F3-Zeilen links oben (z. B. FPS): die Anzeige rückt darunter. */
    private static int debugLines;
    public static java.util.List<String> debugLines(java.util.List<String> l) {
        // Steht die FPS schon in unserer Anzeige, wird die doppelte F3-Zeile weggelassen.
        if (active() && Config.get().fps) { l = new java.util.ArrayList<>(l); l.removeIf(s -> s != null && s.matches("\\d+ fps T: .*")); while (!l.isEmpty() && (l.get(0) == null || l.get(0).isEmpty())) l.remove(0); }
        int n = 0; for (int i = 0; i < l.size(); i++) if (l.get(i) != null && !l.get(i).isEmpty()) n = i + 1; debugLines = n; return l; }
    /** Ersetzt die normale Lebens-/Hungeranzeige? Beim Zuschauen anderer Spieler bleibt alles normal. */
    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return Config.get().hud && mc.player != null && !mc.player.isSpectator() && mc.getCameraEntity() == mc.player && !mc.debugEntries.isOverlayVisible();
    }
    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.options.hideGui) return;
        LocalPlayer p = mc.player; Config c = Config.get(); Font f = mc.font; boolean fo = Focus.on(), co = c.coords && !fo;
        boolean bars = mc.gameMode != null && mc.gameMode.canHurtPlayer();
        BlockCoords bc = new BlockCoords(p.getBlockX(), p.getBlockY(), p.getBlockZ());
        int inner = Math.max(108, co ? bc.width(f) : 0);
        float max = Math.max((float) p.getAttributeValue(Attributes.MAX_HEALTH), Math.max(shownHealth, Mth.ceil(p.getHealth())));
        int abs = Mth.ceil(p.getAbsorptionAmount());
        int rows = Math.max(1, Mth.ceil((max + abs) / 20f)), rowH = Math.max(10 - (rows - 2), 3);
        int heartsH = (rows - 1) * rowH + 9;
        String info = fo ? "" : info(mc, p, c); inner = Math.max(inner, mc.font.width(info));
        int h = 0;
        if (!info.isEmpty()) h += 9 + 4; String mct = c.mcClock && !fo ? McTime.line(mc.level) : ""; inner = Math.max(inner, mct.isEmpty() ? 0 : f.width(mct) + 13); if (!mct.isEmpty()) h += 9 + 4;
        if (c.fps) h += 9 + 4;
        if (bars) h += heartsH + 3 + 9 + 5;
        if (co) h += 9 + 4;
        if (c.armor) h += 16 + 2 + 8 + 5;
        if (c.hands) h += 20;
        if (h == 0) return;
        int x = 0, y = 0, pad = 5, bw = inner + pad * 2, bh = h + pad * 2 - (c.hands ? 0 : 4);
        c.hudPos.begin(g, bw, bh, mc.getDebugOverlay().showDebugScreen() ? debugLines * 9 : 0);
        Draw.round(g, x, y, bw, bh, Draw.PANEL);
        x += pad; y += pad;
        if (c.fps) {
            int v = mc.getFps(); String s = String.valueOf(v);
            g.drawString(f, "FPS", x, y, Draw.ACCENT, true); g.drawString(f, s, x + f.width("FPS") + 4, y, v >= 60 ? Draw.GOOD : v >= 30 ? 0xFFFFD54F : 0xFFFF5C5C, true); if (c.mem) { String q = Perf.ram(); g.drawString(f, q, x + inner - f.width(q), y, Perf.memory() > 88 ? Draw.BAD : Draw.MUTED, true); } y += 9 + 4;
        }
        if (bars) {
            hearts(g, mc, p, x, y + (rows - 1) * rowH, rowH, max, abs); y += heartsH + 3;
            mc.gui.renderFood(g, p, y, x + 81); y += 9 + 5;
        }
        if (co) { bc.draw(g, f, x, y); y += 9 + 4; }
        if (!info.isEmpty()) { g.drawString(f, info, x, y, Draw.TEXT, true); y += 9 + 4; }
        if (!mct.isEmpty()) { boolean ni = McTime.night(mc.level.getDayTime()); Draw.round(g, x, y, 8, 8, ni ? 0xFFC9D4FF : 0xFFFFD54F); if (ni) Draw.round(g, x + 3, y - 1, 6, 6, 0xFF1A1E26); g.drawString(f, mct, x + 13, y, Draw.TEXT, true); y += 9 + 4; }
        if (c.armor) {
            int col = inner / 4;
            for (int i = 0; i < 4; i++) {
                ItemStack s = p.getItemBySlot(ARMOR[i]); int cx = x + i * col + col / 2;
                if (s.isEmpty()) { slot(g, EMPTY[i], cx - 8, y); Draw.center(g, f, "–", cx, y + 18, 0xFF6B7280); }
                else {
                    g.renderItem(s, cx - 8, y);
                    if (s.isDamageableItem()) Draw.center(g, f, String.valueOf(left(s)), cx, y + 18, color(s));
                }
            }
            y += 16 + 2 + 8 + 5;
        }
        if (c.hands) { hand(g, f, p, p.getMainHandItem(), "sword", x, y); hand(g, f, p, p.getOffhandItem(), "shield", x + inner / 2, y); }
        g.pose().popMatrix();
    }
    /** 10 Lebenspunkte sind 5 Herzen; angefangene halbe Herzen werden aufgerundet, damit bei Rest-Leben nie 0 steht. */
    static String heartText(float hp) { int half = Mth.ceil(hp); return half % 2 == 0 ? String.valueOf(half / 2) : half / 2 + ".5"; }
    private static float red; private static long redAt;
    /** Zielstärke 0 bis 1: genau ab der Grenze aus, darunter immer kräftiger. */
    static float redTarget(float hp, int below) { float limit = below * 2f; return below <= 0 || hp <= 0 || hp >= limit ? 0 : .45f + .55f * (1 - hp / limit); }
    static void red(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player; long now = Util.getMillis(); float dt = Math.min(.1f, (now - redAt) / 1000f); redAt = now;
        boolean ok = p != null && !p.isSpectator() && mc.gameMode != null && mc.gameMode.canHurtPlayer();
        float to = ok ? redTarget(p.getHealth(), Config.get().redBelow) : 0; red += (to - red) * Math.min(1, dt * 6); if (red < .01f) return;
        // Langsames Pulsieren (alle 1,6 Sekunden), kein Blitzen.
        float a = red * (.85f + .15f * Mth.sin(now % 1600 / 1600f * Mth.TWO_PI)) * .8f;
        g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("pvphud", "textures/rand.png"), 0, 0, 0, 0, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight(), Draw.alpha(0xE01010, a));
    }
    static int hidden, shown;
    public static boolean hideParticle(Object e) { if (e != Minecraft.getInstance().player) return false; boolean h = Config.get().hideParticles; if (h) hidden++; else shown++; return h; }
    /** Gehört zur PvP-Anzeige: ist die aus, ist auch das große Herz weg. */
    static boolean showNumber() { Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player; Config c = Config.get(); return c.hud && c.hearts > 0 && p != null && !p.isSpectator() && !Marker.active && !mc.options.hideGui && mc.getCameraEntity() == p && mc.gameMode != null && mc.gameMode.canHurtPlayer(); }
    static void number(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player; Config c = Config.get();
        if (!showNumber()) return;
        String a = heartText(p.getHealth()), b = p.getAbsorptionAmount() > 0 ? " +" + heartText(p.getAbsorptionAmount()) : ""; float s = c.hearts == 2 ? 1.7f : 1, r = p.getHealth() / p.getMaxHealth(); Font f = mc.font;
        int w = 11 + f.width(a) + f.width(b);
        g.pose().pushMatrix(); g.pose().translate(g.guiWidth() / 2f, g.guiHeight() - (active() ? 38 : 51)); g.pose().scale(s, s); g.pose().translate(-w / 2f, -8);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("hud/heart/container"), 0, -1, 9, 9); g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("hud/heart/full"), 0, -1, 9, 9);
        g.drawString(f, a, 11, 0, r > .5f ? 0xFFFFFFFF : r > .25f ? 0xFFFFD54F : 0xFFFF5C5C, true); if (!b.isEmpty()) g.drawString(f, b, 11 + f.width(a), 0, 0xFFFFD54F, true);
        g.pose().popMatrix();
    }
    private static final String[] DIR = {"Süden", "Westen", "Norden", "Osten"};
    private static String info(Minecraft mc, LocalPlayer p, Config c) {
        java.util.List<String> l = new java.util.ArrayList<>();
        if (c.ping) { var i = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID()); l.add(i == null ? "– ms" : i.getLatency() + " ms"); }
        if (c.facing) l.add(DIR[Mth.floor(p.getYRot() / 90 + .5) & 3]);
        if (c.clock) { var t = java.time.LocalTime.now(); l.add(String.format("%02d:%02d", t.getHour(), t.getMinute())); }
        if (c.playtime) l.add("heute " + Playtime.data().sec / 3600 + ":" + String.format("%02d", Playtime.data().sec / 60 % 60) + " h");
        return String.join("  ", l);
    }
    private static final java.util.Map<EquipmentSlot, Boolean> low = new java.util.EnumMap<>(EquipmentSlot.class);
    /** Meldet einmal, sobald ein Teil unter 10 % fällt. */
    static void warn(LocalPlayer p) {
        if (!Config.get().warn) { low.clear(); return; }
        for (EquipmentSlot s : EquipmentSlot.values()) { if (s.getType() != EquipmentSlot.Type.HUMANOID_ARMOR && s.getType() != EquipmentSlot.Type.HAND) continue;
            ItemStack i = p.getItemBySlot(s); boolean now = i.isDamageableItem() && left(i) * 10 < i.getMaxDamage();
            if (now && !low.getOrDefault(s, false)) { PvpMod.msg("Achtung: " + i.getHoverName().getString() + " hat nur noch " + left(i) + " Haltbarkeit!"); p.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), .6f, .8f); } low.put(s, now); }
    }
    private static void hearts(GuiGraphics g, Minecraft mc, LocalPlayer p, int x, int y, int rowH, float max, int abs) {
        int hp = Mth.ceil(p.getHealth()), tick = mc.gui.getGuiTicks(); long now = Util.getMillis();
        boolean blink = blinkEnd > tick && (blinkEnd - tick) / 3 % 2 == 1;
        if (hp != lastHealth && p.invulnerableTime > 0) { lastChange = now; blinkEnd = tick + (hp < lastHealth ? 20 : 10); }
        if (now - lastChange > 1000) { shownHealth = hp; lastChange = now; }
        if (blinkEnd > tick + 20) blinkEnd = 0;
        lastHealth = hp;
        int regen = p.hasEffect(MobEffects.REGENERATION) ? tick % Mth.ceil(max + 5) : -1;
        mc.gui.renderHearts(g, p, x, y, rowH, regen, max, hp, shownHealth, abs, blink);
    }
    private static void hand(GuiGraphics g, Font f, LocalPlayer p, ItemStack s, String empty, int x, int y) {
        if (s.isEmpty()) { slot(g, empty, x + 2, y + 1); g.drawString(f, "–", x + 23, y + 5, 0xFF6B7280, true); return; }
        g.renderItem(s, x + 2, y + 1);
        String count = "×" + count(p, s);
        if (s.isDamageableItem()) { g.drawString(f, String.valueOf(left(s)), x + 22, y, color(s), true); g.drawString(f, count, x + 22, y + 10, Draw.MUTED, true); }
        else g.drawString(f, count, x + 22, y + 5, Draw.TEXT, true);
    }
    /** Alles davon: Hotbar, Inventar und Nebenhand. Tränke usw. zählen nur bei gleicher Sorte. */
    static int count(LocalPlayer p, ItemStack s) {
        int n = 0; var inv = p.getInventory();
        for (ItemStack o : inv.getNonEquipmentItems()) if (same(o, s)) n += o.getCount();
        ItemStack off = p.getOffhandItem(); if (same(off, s)) n += off.getCount();
        return n;
    }
    private static boolean same(ItemStack a, ItemStack b) { return b.isDamageableItem() ? ItemStack.isSameItem(a, b) : ItemStack.isSameItemSameComponents(a, b); }
    private static int left(ItemStack s) { return s.getMaxDamage() - s.getDamageValue(); }
    private static int color(ItemStack s) { float r = left(s) / (float) s.getMaxDamage(); return r > .6f ? Draw.GOOD : r > .3f ? 0xFFFFD54F : r > .12f ? 0xFFFF9F5A : 0xFFFF5C5C; }
    private static void slot(GuiGraphics g, String n, int x, int y) { g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("container/slot/" + n), x, y, 16, 16, 0x70FFFFFF); }
    private record BlockCoords(int a, int b, int c) {
        int width(Font f) { return part(f, null, "X", a, 0, 0) + part(f, null, "Y", b, 0, 0) + part(f, null, "Z", c, 0, 0) - 7; }
        void draw(GuiGraphics g, Font f, int x, int y) { x += part(f, g, "X", a, x, y); x += part(f, g, "Y", b, x, y); part(f, g, "Z", c, x, y); }
        private static int part(Font f, GuiGraphics g, String n, int v, int x, int y) {
            int w = f.width(n) + 3; String s = Rec.mask(String.valueOf(v));
            if (g != null) { g.drawString(f, n, x, y, Draw.ACCENT, true); g.drawString(f, s, x + w, y, Draw.TEXT, true); }
            return w + f.width(s) + 7;
        }
    }
}
