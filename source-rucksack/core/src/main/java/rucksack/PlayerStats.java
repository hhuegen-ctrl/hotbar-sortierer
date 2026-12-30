package rucksack;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.stats.Stats;

/** /stats: Spielstatistik als Menue. */
public final class PlayerStats {
    private PlayerStats() {
    }

    static int custom(ServerPlayer p, Identifier id) {
        return p.getStats().getValue(Stats.CUSTOM.get(id));
    }

    static long mined(ServerPlayer p) {
        long sum = 0;
        for (Block b : BuiltInRegistries.BLOCK) {
            sum += p.getStats().getValue(Stats.BLOCK_MINED, b);
        }
        return sum;
    }

    static String time(int ticks) {
        long s = ticks / 20L;
        return (s / 3600) + " h " + ((s / 60) % 60) + " min";
    }

    static String num(long n) {
        return String.format(java.util.Locale.GERMANY, "%,d", n);
    }

    public static void open(ServerPlayer p) {
        Gui.open(p, Component.literal("Deine Statistik"), 3, PlayerStats::fill, null);
    }

    static void line(SimpleContainer box, int slot, net.minecraft.world.item.Item icon, String name, String value) {
        box.setItem(slot, Gui.item(icon, Component.literal(name).withStyle(ChatFormatting.GOLD), Component.literal(value).withStyle(ChatFormatting.WHITE)));
    }

    static void fill(ServerPlayer p, SimpleContainer box) {
        line(box, 10, Items.CLOCK, "Spielzeit", time(custom(p, Stats.PLAY_TIME)));
        line(box, 11, Items.IRON_SWORD, "Mobs getötet", num(custom(p, Stats.MOB_KILLS)));
        line(box, 12, Items.SKELETON_SKULL, "Tode", num(custom(p, Stats.DEATHS)));
        line(box, 13, Items.DIAMOND_PICKAXE, "Blöcke abgebaut", num(mined(p)));
        line(box, 14, Items.LEATHER_BOOTS, "Zu Fuß gelaufen", num(custom(p, Stats.WALK_ONE_CM) / 100) + " Blöcke");
        line(box, 15, Items.RABBIT_FOOT, "Sprünge", num(custom(p, Stats.JUMP)));
        line(box, 16, Items.NETHERITE_SWORD, "Schaden ausgeteilt", num(custom(p, Stats.DAMAGE_DEALT) / 10) + " Punkte");
        line(box, 19, Items.WHEAT, "Tiere gezüchtet", num(custom(p, Stats.ANIMALS_BRED)));
        line(box, 20, Items.FISHING_ROD, "Fische gefangen", num(custom(p, Stats.FISH_CAUGHT)));
        line(box, 21, Items.EXPERIENCE_BOTTLE, "Level / beste Level", p.experienceLevel + " / " + Skills.earned(p));
        line(box, 22, Items.ENCHANTED_BOOK, "Skillpunkte frei", Skills.free(p) + " von " + Skills.earned(p));
        line(box, 23, Items.EMERALD, "XP-Bank", XpBank.levelsText(XpBank.balance(p)));
        line(box, 24, Items.SUNFLOWER, "Tag (alle 20 Minuten Spielzeit)", String.valueOf(HardcoreStart.day(p.level().getServer())));
    }
}
