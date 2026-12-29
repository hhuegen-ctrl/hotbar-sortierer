package rucksack;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

/** Ein Rucksack-Platz: nutzbar, sobald der Rucksack die noetige Ausbaustufe hat. */
public class BackpackSlot extends Slot {
    private final PlayerEntity owner;
    private final int needLevel;

    public BackpackSlot(Inventory inv, int index, int x, int y, int needLevel, PlayerEntity owner) {
        super(inv, index, x, y);
        this.needLevel = needLevel;
        this.owner = owner;
    }

    @Override
    public boolean isEnabled() {
        return Backpack.level(owner) >= needLevel;
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return isEnabled();
    }

    @Override
    public boolean canTakeItems(PlayerEntity player) {
        return isEnabled();
    }
}
