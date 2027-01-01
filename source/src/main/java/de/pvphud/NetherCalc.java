package de.pvphud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
/** Rechnet Koordinaten zwischen Oberwelt und Nether um, damit Portale zusammenpassen. */
class NetherCalc extends Panel {
    private String x = "", z = ""; private boolean fromNether; private String info = "";
    NetherCalc(Screen p) { super(p, "Nether-Rechner", 300, 190); var pl = net.minecraft.client.Minecraft.getInstance().player; if (pl != null) { fromNether = Waypoints.dim().equals("minecraft:the_nether"); x = String.valueOf(pl.getBlockX()); z = String.valueOf(pl.getBlockZ()); } }
    static long convert(long v, boolean fromNether) { return fromNether ? v * 8 : Math.floorDiv(v, 8); }
    private static Long num(String s) { return s.strip().matches("-?\\d{1,8}") ? Long.valueOf(s.strip()) : null; }
    @Override protected void init() { place(); addRenderableWidget(new Ui.Button(px + 12, py + 30, pw - 24, 16, fromNether ? "Vom Nether in die Oberwelt" : "Von der Oberwelt in den Nether", () -> { fromNether = !fromNether; info = ""; rebuildWidgets(); }).accent()); box(px + 30, x, v -> x = v); box(px + 176, z, v -> z = v); addRenderableWidget(new Ui.Button(px + 12, py + ph - 26, 170, 18, "Als Waypoint merken", this::mark)); addRenderableWidget(new Ui.Button(px + pw - 102, py + ph - 26, 90, 18, "Zurück", this::onClose).accent()); }
    private void box(int a, String v, java.util.function.Consumer<String> set) { EditBox b = new EditBox(font, a, py + 54, 100, 18, Component.literal("Zahl")); b.setMaxLength(9); b.setValue(v); b.setResponder(set); addRenderableWidget(b); }
    private void mark() { Long a = num(x), b = num(z); if (a == null || b == null || minecraft.player == null) { info = "Trag zuerst X und Z ein"; return; } BlockPos p = new BlockPos((int) convert(a, fromNether), minecraft.player.getBlockY(), (int) convert(b, fromNether)); Waypoint w = Waypoint.of(p, p, fromNether ? "minecraft:overworld" : "minecraft:the_nether"); w.name = "Portal bauen"; w.color = 0xB388FF; Waypoints.all().add(w); Waypoints.save(); info = "Gemerkt! Du siehst ihn " + (fromNether ? "in der Oberwelt" : "im Nether"); }
    @Override void paint(GuiGraphics g, int mx, int my, float t) { super.paint(g, mx, my, t); g.drawString(font, "X", px + 16, py + 59, Draw.TEXT, false); g.drawString(font, "Z", px + 162, py + 59, Draw.TEXT, false); Long a = num(x), b = num(z); Draw.round(g, px + 12, py + 82, pw - 24, 42, 0x60000000); g.drawCenteredString(font, fromNether ? "Portal in der Oberwelt bei:" : "Portal im Nether bauen bei:", px + pw / 2, py + 88, 0xFFC5CBD3); g.pose().pushMatrix(); g.pose().translate(px + pw / 2f, py + 103); g.pose().scale(1.5f, 1.5f); g.drawCenteredString(font, a == null || b == null ? "–" : "X " + convert(a, fromNether) + "   Z " + convert(b, fromNether), 0, 0, Draw.ACCENT); g.pose().popMatrix(); g.drawCenteredString(font, info.isEmpty() ? "1 Block im Nether sind 8 Blöcke in der Oberwelt" : info, px + pw / 2, py + 136, info.isEmpty() ? Draw.MUTED : 0xFFFFD54F); }
}
