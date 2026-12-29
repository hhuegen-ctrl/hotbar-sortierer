package rucksack.launcher;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

/** Ein Rucksack-Platz: erst nutzbar, wenn seine Reihe freigeschaltet ist. */
public class BackpackSlot extends Slot {
    private final PlayerEntity owner;
    private final int row;

    public BackpackSlot(Inventory inv, int index, int x, int y, int row, PlayerEntity owner) {
        super(inv, index, x, y);
        this.row = row;
        this.owner = owner;
    }

    @Override
    public boolean isEnabled() {
        return row < Backpack.level(owner);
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
