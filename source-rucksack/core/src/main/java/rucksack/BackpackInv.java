package rucksack;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Die 18 Zusatz-Plaetze. Auf dem Server wird der Inhalt am Spieler gespeichert
 * (und beim ersten Zugriff von dort geladen), auf dem Client kommt er per Slot-Abgleich an.
 */
public class BackpackInv implements Container {
    private final Player owner;
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(Backpack.SLOTS, ItemStack.EMPTY);
    private boolean loaded;

    public BackpackInv(Player owner) {
        this.owner = owner;
    }

    private void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (owner instanceof ServerPlayer sp) {
            List<ItemStack> saved = Backpack.contents(sp);
            for (int i = 0; i < Backpack.SLOTS && i < saved.size(); i++) {
                stacks.set(i, saved.get(i).copy());
            }
        }
    }

    @Override
    public int getContainerSize() {
        return Backpack.SLOTS;
    }

    @Override
    public boolean isEmpty() {
        load();
        return stacks.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        load();
        return stacks.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        load();
        ItemStack r = ContainerHelper.removeItem(stacks, slot, amount);
        if (!r.isEmpty()) {
            setChanged();
        }
        return r;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        load();
        ItemStack r = ContainerHelper.takeItem(stacks, slot);
        setChanged();
        return r;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        load();
        stacks.set(slot, stack);
        setChanged();
    }

    @Override
    public void setChanged() {
        if (owner instanceof ServerPlayer sp) {
            List<ItemStack> copy = new ArrayList<>(Backpack.SLOTS);
            for (ItemStack s : stacks) {
                copy.add(s.copy());
            }
            Backpack.setContents(sp, copy);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        load();
        stacks.clear();
        for (int i = 0; i < Backpack.SLOTS; i++) {
            stacks.add(ItemStack.EMPTY);
        }
        setChanged();
    }
}
