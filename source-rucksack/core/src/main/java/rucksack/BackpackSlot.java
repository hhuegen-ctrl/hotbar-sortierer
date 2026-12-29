package rucksack;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Ein Rucksack-Platz: nutzbar, sobald der Rucksack die noetige Ausbaustufe hat. */
public class BackpackSlot extends Slot {
    private final Player owner;
    private final int needLevel;

    public BackpackSlot(Container inv, int index, int x, int y, int needLevel, Player owner) {
        super(inv, index, x, y, Slot.Section.INVENTORY);
        this.needLevel = needLevel;
        this.owner = owner;
    }

    @Override
    public boolean isActive() {
        // Im Kreativ-Inventar werden alle Plaetze neu angeordnet und wuerden die Hotbar ueberdecken: dort ausblenden
        return Backpack.level(owner) >= needLevel
                && !(owner.level().isClientSide() && ClientCheck.inCreativeScreen());
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return isActive();
    }

    @Override
    public boolean mayPickup(Player player) {
        return isActive();
    }
}
