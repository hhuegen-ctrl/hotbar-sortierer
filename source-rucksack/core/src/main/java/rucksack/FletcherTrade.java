package rucksack;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** Fletcher (Pfeilmacher): 1 Stick = 1 Smaragd, ohne Limit, ohne Preisaenderung. */
public final class FletcherTrade {
    static final int UNLIMITED = 1_000_000;
    private static boolean inited;

    private FletcherTrade() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!level.isClientSide() && entity instanceof Villager v && isFletcher(v)) {
                fix(v.getOffers());
            }
            return InteractionResult.PASS;
        });
    }

    public static boolean isFletcher(Villager v) {
        return v.getVillagerData().profession().is(VillagerProfession.FLETCHER);
    }

    private static boolean isStickDeal(MerchantOffer o) {
        return o.getItemCostA().item().value() == Items.STICK && o.getResult().is(Items.EMERALD);
    }

    private static MerchantOffer fresh() {
        return new MerchantOffer(new ItemCost(Items.STICK, 1), new ItemStack(Items.EMERALD, 1), UNLIMITED, 2, 0.0f);
    }

    /** Macht aus dem Stick-Handel "1 Stick fuer 1 Smaragd, unendlich"; fehlt er, wird er vorne eingefuegt. Gibt zurueck, ob etwas geaendert wurde. */
    public static boolean fix(MerchantOffers offers) {
        boolean found = false;
        boolean changed = false;
        for (int i = 0; i < offers.size(); i++) {
            MerchantOffer o = offers.get(i);
            if (!isStickDeal(o)) {
                continue;
            }
            found = true;
            boolean ok = o.getItemCostA().count() == 1 && o.getResult().getCount() == 1 && o.getMaxUses() >= UNLIMITED
                    && o.getPriceMultiplier() == 0.0f && o.getItemCostB().isEmpty();
            if (!ok) {
                offers.set(i, fresh());
                changed = true;
            }
        }
        if (!found) {
            offers.add(0, fresh());
            changed = true;
        }
        return changed;
    }
}
