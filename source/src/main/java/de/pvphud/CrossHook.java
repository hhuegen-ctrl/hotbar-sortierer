package de.pvphud;
/** Brücke für den Mixin. */
public final class CrossHook {
    /** Eigener Ton statt dem normalen, wenn mein eigenes Totem auslöst. */
    public static boolean totem(net.minecraft.world.entity.Entity e) { Rec.mark(e == net.minecraft.client.Minecraft.getInstance().player ? Rec.Kind.TOTEM : Rec.Kind.GEGNER); if (e == net.minecraft.client.Minecraft.getInstance().player) Report.totem(); return e == net.minecraft.client.Minecraft.getInstance().player && Tones.play(Tones.On.TOTEM); } public static boolean draw(net.minecraft.client.gui.GuiGraphics g) { if (!Cross.active()) return false; Cross.hud(g); return true; } public static void title(String s) { Fight.said(s, true); } }
