package rucksack;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Das Start-Multitool waechst mit den Kills mit (gleiche Stufen wie die Ruestung, siehe Rank):
 * Schaerfe, Effizienz, Pluenderung, Glueck, Fegeklinge, Feuer, Rueckstoss, Haltbarkeit, Reparatur, am Ende Netherit und unzerbrechlich.
 */
public final class ToolRank {
    static final String MARK = "rucksack_rank_tool";

    /** Absolute Verzauberungsstufen je Rang (immer der ganze Stand, nicht nur das Neue). */
    public record TStage(String reward, int sharp, int eff, int loot, int fortune, int unb, boolean mending, int sweep, int fire, int knock,
            boolean netherite, boolean unbreakable) {
    }

    public static final TStage[] STAGES = {
        new TStage("Schärfe I, Effizienz I", 1, 1, 0, 0, 0, false, 0, 0, 0, false, false),
        new TStage("Schärfe II, Effizienz II", 2, 2, 0, 0, 0, false, 0, 0, 0, false, false),
        new TStage("Schärfe III, Effizienz III, Plünderung I, Glück I", 3, 3, 1, 1, 0, false, 0, 0, 0, false, false),
        new TStage("Netherit-Multitool, Effizienz IV", 3, 4, 1, 1, 0, false, 0, 0, 0, true, false),
        new TStage("Schärfe IV, Plünderung II, Glück II", 4, 4, 2, 2, 0, false, 0, 0, 0, true, false),
        new TStage("Haltbarkeit III, Effizienz V", 4, 5, 2, 2, 3, false, 0, 0, 0, true, false),
        new TStage("Reparatur (Mending), Schärfe V", 5, 5, 2, 2, 3, true, 0, 0, 0, true, false),
        new TStage("Plünderung III, Glück III, Fegeklinge III", 5, 5, 3, 3, 3, true, 3, 0, 0, true, false),
        new TStage("Verbrennung II, Rückstoß II", 5, 5, 3, 3, 3, true, 3, 2, 2, true, false),
        new TStage("Schärfe VI, Effizienz VI", 6, 6, 3, 3, 3, true, 3, 2, 2, true, false),
        new TStage("Das Multitool geht nie mehr kaputt", 6, 6, 3, 3, 3, true, 3, 2, 2, true, true),
    };

    private ToolRank() {
    }

    public static boolean isRankTool(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d != null && d.copyTag().getBooleanOr(MARK, false);
    }

    public static void mark(ItemStack s) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putBoolean(MARK, true));
    }

    private static boolean isMultitool(ItemStack s) {
        return s.is(ModItems.MULTITOOL_DIAMOND) || s.is(ModItems.MULTITOOL_NETHERITE);
    }

    /** Alle Diamant-/Netherit-Multitools im Inventar gehoeren ab jetzt zum Rang (einmal, fuer Spieler, die das Startpaket schon haben). */
    public static void markInventory(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (isMultitool(s)) {
                mark(s);
            }
        }
    }

    /** Bringt ein markiertes Multitool auf den Stand der Stufe. Gibt das (evtl. neue) Stueck zurueck. */
    static ItemStack level(ItemStack s, ServerPlayer p, int stage) {
        if (!isRankTool(s) || stage <= 0) {
            return s;
        }
        TStage st = STAGES[stage - 1];
        ItemStack out = s;
        if (st.netherite() && s.is(ModItems.MULTITOOL_DIAMOND)) {
            out = new ItemStack(ModItems.MULTITOOL_NETHERITE);
            out.applyComponents(s.getComponentsPatch());
        }
        Rank.ensure(out, p, Enchantments.SHARPNESS, st.sharp());
        Rank.ensure(out, p, Enchantments.EFFICIENCY, st.eff());
        Rank.ensure(out, p, Enchantments.LOOTING, st.loot());
        Rank.ensure(out, p, Enchantments.FORTUNE, st.fortune());
        Rank.ensure(out, p, Enchantments.UNBREAKING, st.unb());
        if (st.mending()) {
            Rank.ensure(out, p, Enchantments.MENDING, 1);
        }
        Rank.ensure(out, p, Enchantments.SWEEPING_EDGE, st.sweep());
        Rank.ensure(out, p, Enchantments.FIRE_ASPECT, st.fire());
        Rank.ensure(out, p, Enchantments.KNOCKBACK, st.knock());
        if (st.unbreakable()) {
            out.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        }
        out.set(DataComponents.LORE, lore(stage));
        return out;
    }

    /** Anzeige im Item: welcher Rang, und was als Naechstes kommt (aendert sich nur beim Aufstieg, nicht bei jedem Kill). */
    static ItemLore lore(int stage) {
        List<Component> l = new java.util.ArrayList<>();
        l.add(Component.literal("Kampfrang-Multitool: Stufe " + stage + " von " + STAGES.length).withStyle(ChatFormatting.GOLD).withoutShadow());
        l.add(Component.literal(STAGES[stage - 1].reward()).withStyle(ChatFormatting.AQUA));
        if (stage < STAGES.length) {
            l.add(Component.literal("Nächste Stufe bei " + Rank.fmtNum(Rank.STAGES[stage].kills()) + " Kills: " + STAGES[stage].reward()).withStyle(ChatFormatting.GRAY));
        } else {
            l.add(Component.literal("Höchste Stufe erreicht").withStyle(ChatFormatting.GREEN));
        }
        return new ItemLore(l);
    }

    /** Setzt alle markierten Multitools im Inventar (und in den Haenden) passend zu den Kills. */
    public static void apply(ServerPlayer p, int stage) {
        if (stage <= 0) {
            return;
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (isRankTool(s)) {
                ItemStack n = level(s, p, stage);
                if (n != s) {
                    p.getInventory().setItem(i, n);
                }
            }
        }
    }
}
