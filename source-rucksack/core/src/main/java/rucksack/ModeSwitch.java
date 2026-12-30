package rucksack;

import java.util.List;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Behutsamkeit und Glueck vertragen sich nicht auf einem Gegenstand. Das Multitool merkt sich die
 * gerade abgeschaltete Verzauberung und tauscht sie beim Umschalten gegen die aktive.
 */
public final class ModeSwitch {
    static final String K_SILK = "rk_silk";
    static final String K_FORTUNE = "rk_fortune";

    private ModeSwitch() {
    }

    public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(ToggleModePayload.ID, ToggleModePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ToggleModePayload.ID, (payload, context) -> toggle(context.player()));
    }

    /** Zustand: welche Stufen gerade aktiv bzw. geparkt sind. */
    public static void toggle(ServerPlayer p) {
        ItemStack stack = p.getMainHandItem();
        if (!(stack.getItem() instanceof MultitoolItem)) {
            p.sendOverlayMessage(Component.literal("Halte das Multitool in der Hand."));
            return;
        }
        Registry<Enchantment> reg = p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> silk = reg.getOrThrow(Enchantments.SILK_TOUCH);
        Holder<Enchantment> fortune = reg.getOrThrow(Enchantments.FORTUNE);
        int liveS = EnchantmentHelper.getItemEnchantmentLevel(silk, stack);
        int liveF = EnchantmentHelper.getItemEnchantmentLevel(fortune, stack);
        CompoundTag nbt = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int dormS = nbt.getIntOr(K_SILK, 0);
        int dormF = nbt.getIntOr(K_FORTUNE, 0);

        int nLiveS = 0;
        int nLiveF = 0;
        int nDormS = 0;
        int nDormF = 0;
        if (liveS > 0) {
            // Behutsamkeit aktiv: Glueck holen (falls geparkt), Behutsamkeit parken
            nDormS = liveS;
            nLiveF = dormF;
            nDormF = 0;
            if (liveF > 0) { // Sonderfall beide aktiv: Glueck parken
                nLiveS = liveS;
                nDormS = 0;
                nLiveF = 0;
                nDormF = liveF;
            }
        } else if (liveF > 0) {
            nDormF = liveF;
            nLiveS = dormS;
            nDormS = 0;
        } else if (dormF > 0 || dormS > 0) {
            // nichts aktiv: gespeicherte Verzauberung(en) wieder holen, Glueck zuerst
            if (dormF > 0) {
                nLiveF = dormF;
                nDormS = dormS;
            } else {
                nLiveS = dormS;
            }
        } else {
            p.sendOverlayMessage(Component.literal("Das Multitool hat weder Behutsamkeit noch Glück."));
            return;
        }

        final int fS = nLiveS;
        final int fF = nLiveF;
        EnchantmentHelper.updateEnchantments(stack, b -> {
            b.set(silk, fS);
            b.set(fortune, fF);
        });
        final int fDS = nDormS;
        final int fDF = nDormF;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, n -> {
            n.putInt(K_SILK, fDS);
            n.putInt(K_FORTUNE, fDF);
        });
        Component mode = nLiveS > 0 ? Component.literal("Behutsamkeit").withStyle(ChatFormatting.AQUA)
                : nLiveF > 0 ? Component.literal("Glück " + roman(nLiveF)).withStyle(ChatFormatting.GREEN)
                : Component.literal("keine (Behutsamkeit/Glück geparkt)").withStyle(ChatFormatting.GRAY);
        if (ToolRank.isRankTool(stack)) {
            stack.set(DataComponents.LORE, ToolRank.fullLore(stack, p, Math.max(1, Rank.stage(Rank.kills(p)))));
        } else {
            stack.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Modus: ").withStyle(ChatFormatting.GRAY).append(mode))));
        }
        p.sendOverlayMessage(Component.literal("Multitool-Modus: ").append(mode));
    }

    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            default -> String.valueOf(n);
        };
    }
}
