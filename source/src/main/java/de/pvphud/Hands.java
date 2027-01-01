package de.pvphud;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;
import net.minecraft.client.renderer.item.*;
/** Wie groß die Items in der eigenen Hand aussehen. Ändert nur das Bild, nicht die Reichweite. */
public final class Hands {
    static final String[] NAMES = {"Waffen", "Schild", "Totem", "Alles andere"}; static final int MIN = 40, MAX = 160;
    static int kind(ItemStack s) { return s.is(Items.SHIELD) ? 1 : s.is(Items.TOTEM_OF_UNDYING) ? 2 : s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES) || s.is(Items.MACE) || s.is(Items.TRIDENT) || s.is(Items.BOW) || s.is(Items.CROSSBOW) ? 0 : 3; }
    public static float scale(ItemStack s) { return Config.get().hand[kind(s)] / 100f; }
    static void next(int k) { int[] h = Config.get().hand; h[k] = h[k] >= MAX ? MIN : h[k] + 10; }
}
