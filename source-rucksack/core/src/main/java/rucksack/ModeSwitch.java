package rucksack;

import java.util.List;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Behutsamkeit und Glueck vertragen sich nicht auf einem Gegenstand. Das Multitool merkt sich die
 * gerade abgeschaltete Verzauberung und tauscht sie beim Umschalten gegen die aktive.
 */
public final class ModeSwitch {
    private static final String K_SILK = "rk_silk";
    private static final String K_FORTUNE = "rk_fortune";

    private ModeSwitch() {
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(ToggleModePayload.ID, ToggleModePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ToggleModePayload.ID, (payload, context) -> toggle(context.player()));
    }

    /** Zustand: welche Stufen gerade aktiv bzw. geparkt sind. */
    public static void toggle(ServerPlayerEntity p) {
        ItemStack stack = p.getMainHandStack();
        if (!(stack.getItem() instanceof MultitoolItem)) {
            p.sendMessage(Text.literal("Halte das Multitool in der Hand."), true);
            return;
        }
        Registry<Enchantment> reg = p.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        RegistryEntry<Enchantment> silk = reg.getOrThrow(Enchantments.SILK_TOUCH);
        RegistryEntry<Enchantment> fortune = reg.getOrThrow(Enchantments.FORTUNE);
        int liveS = EnchantmentHelper.getLevel(silk, stack);
        int liveF = EnchantmentHelper.getLevel(fortune, stack);
        NbtCompound nbt = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
        int dormS = nbt.getInt(K_SILK, 0);
        int dormF = nbt.getInt(K_FORTUNE, 0);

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
            p.sendMessage(Text.literal("Das Multitool hat weder Behutsamkeit noch Glück."), true);
            return;
        }

        final int fS = nLiveS;
        final int fF = nLiveF;
        EnchantmentHelper.apply(stack, b -> {
            b.set(silk, fS);
            b.set(fortune, fF);
        });
        final int fDS = nDormS;
        final int fDF = nDormF;
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> {
            n.putInt(K_SILK, fDS);
            n.putInt(K_FORTUNE, fDF);
        });
        Text mode = nLiveS > 0 ? Text.literal("Behutsamkeit").formatted(Formatting.AQUA)
                : nLiveF > 0 ? Text.literal("Glück " + roman(nLiveF)).formatted(Formatting.GREEN)
                : Text.literal("keine (Behutsamkeit/Glück geparkt)").formatted(Formatting.GRAY);
        stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal("Modus: ").formatted(Formatting.GRAY).append(mode))));
        p.sendMessage(Text.literal("Multitool-Modus: ").append(mode), true);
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
