package rucksack;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Items;

/** /xpbank: Level einzahlen und spaeter exakt (Erfahrungspunkte) wieder abheben. */
public final class XpBank {
    public static AttachmentType<Long> BANK;
    private static boolean inited;
    private static final int[] DEPOSIT = { 10, 11, 12, 13 };
    private static final int[] WITHDRAW = { 19, 20, 21, 22 };
    private static final int[] AMOUNT = { 1, 5, 10, -1 };           // -1 = alles

    private XpBank() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        BANK = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "xp_bank"),
                b -> b.persistent(Codec.LONG).copyOnDeath().initializer(() -> 0L));
    }

    public static long balance(ServerPlayer p) {
        Long b = p.getAttached(BANK);
        return b == null ? 0 : b;
    }

    /** Erfahrungspunkte, die man insgesamt braucht, um Level l zu erreichen. */
    public static long pointsAt(long l) {
        if (l <= 16) {
            return l * l + 6 * l;
        }
        if (l <= 31) {
            return (long) (2.5 * l * l - 40.5 * l + 360);
        }
        return (long) (4.5 * l * l - 162.5 * l + 2220);
    }

    public static long total(ServerPlayer p) {
        return pointsAt(p.experienceLevel) + Math.round(p.experienceProgress * p.getXpNeededForNextLevel());
    }

    static void setTotal(ServerPlayer p, long total) {
        total = Math.max(0, total);
        int l = 0;
        while (pointsAt(l + 1) <= total) {
            l++;
        }
        p.setExperienceLevels(l);
        p.setExperiencePoints((int) (total - pointsAt(l)));
    }

    public static String levelsText(long points) {
        return String.format(java.util.Locale.GERMANY, "%,d", points) + " XP";
    }

    /** Zahlt n Level ein (n < 0: alles). Gibt die eingezahlten Punkte zurueck. */
    public static long deposit(ServerPlayer p, int n) {
        long cur = p.experienceLevel;
        long a;
        if (n < 0) {
            a = total(p);
        } else {
            long k = Math.min(n, cur);
            a = pointsAt(cur) - pointsAt(cur - k);
        }
        if (a <= 0) {
            p.sendSystemMessage(Component.literal("Du hast nichts zum Einzahlen.").withStyle(ChatFormatting.RED));
            return 0;
        }
        setTotal(p, total(p) - a);
        p.setAttached(BANK, balance(p) + a);
        p.sendSystemMessage(Component.literal("Eingezahlt: " + levelsText(a) + ". Kontostand: " + levelsText(balance(p)) + ".").withStyle(ChatFormatting.GREEN));
        return a;
    }

    /** Hebt n Level ab (n < 0: alles). Gibt die abgehobenen Punkte zurueck. */
    public static long withdraw(ServerPlayer p, int n) {
        long bank = balance(p);
        long a;
        if (n < 0) {
            a = bank;
        } else {
            long cur = p.experienceLevel;
            a = Math.min(bank, pointsAt(cur + n) - pointsAt(cur));
        }
        if (a <= 0) {
            p.sendSystemMessage(Component.literal("Auf der Bank ist nichts.").withStyle(ChatFormatting.RED));
            return 0;
        }
        setTotal(p, total(p) + a);
        p.setAttached(BANK, bank - a);
        p.sendSystemMessage(Component.literal("Abgehoben: " + levelsText(a) + ". Kontostand: " + levelsText(balance(p)) + ".").withStyle(ChatFormatting.GREEN));
        return a;
    }

    public static void open(ServerPlayer p) {
        Gui.open(p, Component.literal("XP-Bank"), 3, XpBank::fill, (pl, slot, gui) -> {
            for (int i = 0; i < AMOUNT.length; i++) {
                if (slot == DEPOSIT[i]) {
                    deposit(pl, AMOUNT[i]);
                    gui.refresh();
                    return;
                }
                if (slot == WITHDRAW[i]) {
                    withdraw(pl, AMOUNT[i]);
                    gui.refresh();
                    return;
                }
            }
        });
    }

    static void fill(ServerPlayer p, SimpleContainer box) {
        box.setItem(4, Gui.item(Items.EXPERIENCE_BOTTLE, Component.literal("Kontostand: " + levelsText(balance(p))).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Gui.grey("Du hast jetzt Level " + p.experienceLevel + ".")));
        for (int i = 0; i < AMOUNT.length; i++) {
            String t = AMOUNT[i] < 0 ? "alles" : AMOUNT[i] + (AMOUNT[i] == 1 ? " Level" : " Level");
            box.setItem(DEPOSIT[i], Gui.item(Items.DYE.lime(), Component.literal("Einzahlen: " + t).withStyle(ChatFormatting.GREEN)));
            box.setItem(WITHDRAW[i], Gui.item(Items.DYE.red(), Component.literal("Abheben: " + t).withStyle(ChatFormatting.RED)));
        }
    }
}
