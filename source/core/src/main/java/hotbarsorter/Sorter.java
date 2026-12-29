package hotbarsorter;

import java.util.ArrayDeque;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

/** Plant die Tausche und fuehrt pro Tick einen aus, damit kein Paket-Schwall entsteht. */
public final class Sorter {
    /** Eintrag: {Slot im Inventar-Fenster, Knopf, Art}. Art 0 = Tausch (SWAP), 1 = Shift-Klick (QUICK_MOVE). */
    private static final ArrayDeque<int[]> QUEUE = new ArrayDeque<>();

    private Sorter() {
    }

    /** Slot-Nummer im Spieler-Inventar-Fenster: Hotbar 0-8 -> 36-44, Rucksack 9-35 bleibt. */
    private static int screenSlot(int invIndex) {
        return invIndex < 9 ? 36 + invIndex : invIndex;
    }

    public static boolean isBusy() {
        return !QUEUE.isEmpty();
    }

    public static void start(MinecraftClient mc, int layoutIndex) {
        start(mc, layoutIndex, true);
    }

    public static void start(MinecraftClient mc, int layoutIndex, boolean allowBuy) {
        if (mc.player == null || mc.interactionManager == null) {
            return;
        }
        SorterConfig cfg = SorterConfig.get();
        String name = cfg.layouts.get(layoutIndex).name;
        PlayerInventory inv = mc.player.getInventory();

        ItemStack[] sim = new ItemStack[36];
        for (int i = 0; i < 36; i++) {
            sim[i] = inv.getStack(i).copy();
        }
        boolean[] done = new boolean[9];
        for (int i = 0; i < 9; i++) {
            SlotRule c = cfg.getRule(layoutIndex, i);
            if (!c.isNone() && c.matches(sim[i])) {
                done[i] = true; // liegt schon richtig
            }
        }

        QUEUE.clear();
        for (int i = 0; i < 9; i++) {
            SlotRule c = cfg.getRule(layoutIndex, i);
            if (c.isNone() || done[i]) {
                continue;
            }
            int src = -1;
            for (int s = 9; s < 36 && src < 0; s++) {
                if (c.matches(sim[s])) {
                    src = s;
                }
            }
            for (int s = 0; s < 9 && src < 0; s++) {
                if (s != i && !done[s] && c.matches(sim[s])) {
                    src = s;
                }
            }
            if (src < 0) {
                continue; // nichts Passendes gefunden
            }
            ItemStack tmp = sim[i];
            sim[i] = sim[src];
            sim[src] = tmp;
            done[i] = true;
            QUEUE.add(new int[] { screenSlot(src), i, 0 });
        }

        // Ruestung: nur leere Ruestungsslots fuellen (Shift-Klick legt das Teil an den richtigen Platz)
        for (int a = 36; a <= 39; a++) {
            SlotRule c = cfg.getRule(layoutIndex, a);
            if (c.isNone() || !c.isItem() || c.matches(inv.getStack(a)) || !inv.getStack(a).isEmpty()) {
                continue;
            }
            int src = findSource(c, sim, done);
            if (src < 0) {
                continue;
            }
            sim[src] = ItemStack.EMPTY;
            QUEUE.add(new int[] { screenSlot(src), 0, 1 });
        }

        // Zweithand: Tausch ueber die Taste "F" (Knopf 40)
        SlotRule off = cfg.getRule(layoutIndex, SorterConfig.OFFHAND);
        if (!off.isNone() && off.isItem() && !off.matches(inv.getStack(SorterConfig.OFFHAND))) {
            int src = findSource(off, sim, done);
            if (src >= 0) {
                sim[src] = ItemStack.EMPTY;
                QUEUE.add(new int[] { screenSlot(src), SorterConfig.OFFHAND, 0 });
            }
        }

        if (QUEUE.isEmpty()) {
            mc.player.sendMessage(Text.literal("Hotbar „" + name + "“: nichts zu tun"), true);
        } else {
            mc.player.sendMessage(Text.literal("Hotbar sortiert: " + name), true);
        }
        if (allowBuy && cfg.autoBuy) {
            Buyer.begin(mc, layoutIndex);
        }
    }

    /** Sucht ein passendes Teil im Rucksack, dann in unbelegten Hotbar-Slots. */
    private static int findSource(SlotRule rule, ItemStack[] sim, boolean[] done) {
        for (int s = 9; s < 36; s++) {
            if (rule.matches(sim[s])) {
                return s;
            }
        }
        for (int s = 0; s < 9; s++) {
            if (!done[s] && rule.matches(sim[s])) {
                return s;
            }
        }
        return -1;
    }

    public static void tick(MinecraftClient mc) {
        if (QUEUE.isEmpty()) {
            return;
        }
        if (mc.player == null || mc.interactionManager == null) {
            QUEUE.clear();
            return;
        }
        int[] a = QUEUE.poll();
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, a[0], a[1],
                a[2] == 1 ? SlotActionType.QUICK_MOVE : SlotActionType.SWAP, mc.player);
    }
}
