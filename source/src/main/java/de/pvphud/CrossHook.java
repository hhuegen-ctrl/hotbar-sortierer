package de.pvphud;
/** Brücke für den Mixin. */
public final class CrossHook { public static boolean draw(net.minecraft.client.gui.GuiGraphics g) { if (!Cross.active()) return false; Cross.hud(g); return true; } public static void title(String s) { Fight.said(s, true); } }
