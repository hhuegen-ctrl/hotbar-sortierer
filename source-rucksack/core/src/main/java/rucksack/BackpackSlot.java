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
        // Im Kreativ-Inventar werden alle Plaetze neu angeordnet und wuerden die Hotbar ueberdecken: dort ausblenden
        return Backpack.level(owner) >= needLevel
                && !(owner.getEntityWorld().isClient() && ClientCheck.inCreativeScreen());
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
