package rucksack.launcher;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

/** Ein Rucksack-Platz: erst nutzbar, wenn seine Spaltengruppe freigeschaltet ist. */
public class BackpackSlot extends Slot {
    private final PlayerEntity owner;
    private final int group;

    public BackpackSlot(Inventory inv, int index, int x, int y, int group, PlayerEntity owner) {
        super(inv, index, x, y);
        this.group = group;
        this.owner = owner;
    }

    @Override
    public boolean isEnabled() {
        return group < Backpack.level(owner);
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
