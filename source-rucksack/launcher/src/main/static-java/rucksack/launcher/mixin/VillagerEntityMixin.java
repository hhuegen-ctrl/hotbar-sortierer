package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerData;
import net.minecraft.village.VillagerProfession;

/** Pfeilmacher (Fachmann-Stufe) handeln mit Windstoessen: kaufen und verkaufen, immer dabei. */
@Mixin(VillagerEntity.class)
public abstract class VillagerEntityMixin {
    @Inject(method = "fillRecipes", at = @At("RETURN"))
    private void rucksackplus$windCharges(ServerWorld world, CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        VillagerData data = self.getVillagerData();
        if (data.level() != 3 || !data.profession().matchesKey(VillagerProfession.FLETCHER)) {
            return;
        }
        TradeOfferList offers = self.getOffers();
        for (TradeOffer o : offers) {
            if (o.getSellItem().isOf(Items.WIND_CHARGE) || o.getDisplayedFirstBuyItem().isOf(Items.WIND_CHARGE)) {
                return; // schon vorhanden
            }
        }
        offers.add(new TradeOffer(new TradedItem(Items.EMERALD, 2), new ItemStack(Items.WIND_CHARGE, 3), 8, 10, 0.05f));
        offers.add(new TradeOffer(new TradedItem(Items.WIND_CHARGE, 8), new ItemStack(Items.EMERALD, 1), 12, 10, 0.05f));
    }
}
