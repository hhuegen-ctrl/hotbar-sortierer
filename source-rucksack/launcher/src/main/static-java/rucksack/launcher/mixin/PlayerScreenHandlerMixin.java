package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import rucksack.launcher.Backpack;
import rucksack.launcher.BackpackInv;
import rucksack.launcher.BackpackSlot;

/** Haengt die 18 Rucksack-Plaetze (Slot 46 bis 63) rechts neben die drei Inventar-Reihen. */
@Mixin(PlayerScreenHandler.class)
public abstract class PlayerScreenHandlerMixin extends ScreenHandler {
    protected PlayerScreenHandlerMixin() {
        super(null, 0);
    }

    @Inject(method = "<init>(Lnet/minecraft/entity/player/PlayerInventory;ZLnet/minecraft/entity/player/PlayerEntity;)V",
            at = @At("TAIL"))
    private void rucksackplus$addSlots(PlayerInventory inventory, boolean onServer, PlayerEntity owner, CallbackInfo ci) {
        BackpackInv inv = new BackpackInv(owner);
        for (int row = 0; row < Backpack.ROWS; row++) {
            for (int col = 0; col < Backpack.COLS; col++) {
                this.addSlot(new BackpackSlot(inv, row * Backpack.COLS + col, 170 + col * 18, 84 + row * 18,
                        col / Backpack.COLS_PER_LEVEL, owner));
            }
        }
    }
}
