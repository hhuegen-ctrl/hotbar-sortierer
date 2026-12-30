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
        ensureFortune(out, p, st.fortune());
        Rank.ensure(out, p, Enchantments.UNBREAKING, st.unb());
        if (st.mending()) {
            Rank.ensure(out, p, Enchantments.MENDING, 1);
        }
        Rank.ensure(out, p, Enchantments.SWEEPING_EDGE, st.sweep());
        Rank.ensure(out, p, Enchantments.FIRE_ASPECT, st.fire());
        Rank.ensure(out, p, Enchantments.KNOCKBACK, st.knock());
        if (stage >= STAGES.length) {
            ensureSilk(out, p);   // ganz oben hat das Multitool beides (eins ist aktiv, das andere geparkt, Umschalten mit V)
        }
        if (st.unbreakable()) {
            out.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        }
        out.set(DataComponents.LORE, fullLore(out, p, stage));
        return out;
    }

    private static int dormant(ItemStack s, String key) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : d.copyTag().getIntOr(key, 0);
    }

    private static void setDormant(ItemStack s, String key, int v) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putInt(key, v));
    }

    /** Glueck und Behutsamkeit vertragen sich nicht (siehe ModeSwitch): ist Behutsamkeit aktiv, wird Glueck geparkt statt dazugelegt. */
    static void ensureFortune(ItemStack s, ServerPlayer p, int target) {
        if (target <= 0) {
            return;
        }
        int liveF = Rank.levelOf(s, p, Enchantments.FORTUNE);
        if (liveF >= target || dormant(s, ModeSwitch.K_FORTUNE) >= target) {
            return;
        }
        if (Rank.levelOf(s, p, Enchantments.SILK_TOUCH) > 0) {
            setDormant(s, ModeSwitch.K_FORTUNE, target);
        } else {
            Rank.ensure(s, p, Enchantments.FORTUNE, target);
        }
    }

    /** Behutsamkeit sicherstellen: aktiv, wenn nichts anderes aktiv ist, sonst geparkt (Umschalten mit V). */
    static void ensureSilk(ItemStack s, ServerPlayer p) {
        if (Rank.levelOf(s, p, Enchantments.SILK_TOUCH) > 0 || dormant(s, ModeSwitch.K_SILK) > 0) {
            return;
        }
        if (Rank.levelOf(s, p, Enchantments.FORTUNE) > 0) {
            setDormant(s, ModeSwitch.K_SILK, 1);
        } else {
            Rank.ensure(s, p, Enchantments.SILK_TOUCH, 1);
        }
    }

    /** Rang-Anzeige plus die Zeile mit dem aktiven Modus (Behutsamkeit / Glueck). */
    static ItemLore fullLore(ItemStack s, ServerPlayer p, int stage) {
        List<Component> l = new java.util.ArrayList<>(lore(stage).lines());
        int silk = Rank.levelOf(s, p, Enchantments.SILK_TOUCH);
        int fort = Rank.levelOf(s, p, Enchantments.FORTUNE);
        if (silk > 0 || fort > 0 || dormant(s, ModeSwitch.K_SILK) > 0 || dormant(s, ModeSwitch.K_FORTUNE) > 0) {
            Component mode = silk > 0 ? Component.literal("Behutsamkeit").withStyle(ChatFormatting.AQUA)
                    : fort > 0 ? Component.literal("Glück " + fort).withStyle(ChatFormatting.GREEN)
                    : Component.literal("keine (geparkt)").withStyle(ChatFormatting.GRAY);
            l.add(Component.literal("Modus (Taste V): ").withStyle(ChatFormatting.GRAY).append(mode));
        }
        if (stage >= STAGES.length) {
            l.add(Component.literal("Baut 3×3 ab (Shift: nur ein Block)").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return new ItemLore(l);
    }

    // ---------------------------------------------------------------- 3x3 abbauen (nur auf der hoechsten Stufe)

    private static final java.util.Map<java.util.UUID, Object[]> FACE = new java.util.HashMap<>();
    private static boolean breaking;
    private static boolean inited;

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> {
            if (!breaking && world instanceof net.minecraft.server.level.ServerLevel && player instanceof ServerPlayer sp && canArea(sp)) {
                net.minecraft.world.phys.HitResult h = sp.pick(sp.blockInteractionRange(), 1.0f, false);
                if (h instanceof net.minecraft.world.phys.BlockHitResult b && b.getBlockPos().equals(pos)) {
                    FACE.put(sp.getUUID(), new Object[] { pos.immutable(), b.getDirection() });
                }
            }
            return true;
        });
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (breaking || !(world instanceof net.minecraft.server.level.ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
                return;
            }
            Object[] f = FACE.remove(sp.getUUID());
            if (f != null && f[0].equals(pos) && canArea(sp)) {
                breakArea(sl, sp, pos, (net.minecraft.core.Direction) f[1]);
            }
        });
    }

    /** 3x3-Abbau gilt nur auf der hoechsten Stufe, mit dem Rang-Multitool in der Hand, nicht beim Schleichen und nicht im Kreativmodus. */
    static boolean canArea(ServerPlayer p) {
        return !p.isCreative() && !p.isSpectator() && !p.isShiftKeyDown() && isRankTool(p.getMainHandItem())
                && Rank.stage(Rank.kills(p)) >= STAGES.length;
    }

    /** Bricht die 8 Bloecke rund um pos ab (3x3x1, quer zur getroffenen Seite). pos selbst ist schon weg. Gibt die Zahl der Bloecke zurueck. */
    static int breakArea(net.minecraft.server.level.ServerLevel w, ServerPlayer p, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction face) {
        int n = 0;
        breaking = true;
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) {
                        continue;
                    }
                    net.minecraft.core.BlockPos q = switch (face.getAxis()) {
                        case X -> pos.offset(0, a, b);
                        case Y -> pos.offset(a, 0, b);
                        default -> pos.offset(a, b, 0);
                    };
                    net.minecraft.world.level.block.state.BlockState st = w.getBlockState(q);
                    ItemStack tool = p.getMainHandItem();
                    if (tool.isEmpty() || st.isAir() || !st.getFluidState().isEmpty() || st.getDestroySpeed(w, q) < 0.0f
                            || w.getBlockEntity(q) != null || !tool.isCorrectToolForDrops(st)) {
                        continue;
                    }
                    if (p.gameMode.destroyBlock(q)) {
                        n++;
                    }
                }
            }
        } finally {
            breaking = false;
        }
        return n;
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
