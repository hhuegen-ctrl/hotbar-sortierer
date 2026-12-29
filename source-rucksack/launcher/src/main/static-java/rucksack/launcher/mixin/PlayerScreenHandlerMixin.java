package rucksack.launcher.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rucksack.launcher.api.Api;
import rucksack.launcher.api.Hooks;

/** Haken: der Kern darf Rucksack-Plaetze an das normale Inventar haengen. */
@Mixin(InventoryMenu.class)
public abstract class PlayerScreenHandlerMixin extends AbstractContainerMenu {
    protected PlayerScreenHandlerMixin() {
        super(null, 0);
    }

    @Inject(method = "<init>(Lnet/minecraft/world/entity/player/Inventory;ZLnet/minecraft/world/entity/player/Player;)V",
            at = @At("TAIL"))
    private void rucksackplus$addSlots(Inventory inventory, boolean onServer, Player owner, CallbackInfo ci) {
        Api api = Hooks.api;
        if (api != null) {
            api.addSlots(owner, s -> this.addSlot(s));
        }
    }
}
