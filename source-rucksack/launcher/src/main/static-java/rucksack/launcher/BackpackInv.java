package rucksack.launcher;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.collection.DefaultedList;

/**
 * Die 18 Zusatz-Plaetze. Auf dem Server wird der Inhalt am Spieler gespeichert
 * (und beim ersten Zugriff von dort geladen), auf dem Client kommt er per Slot-Abgleich an.
 */
public class BackpackInv implements Inventory {
    private final PlayerEntity owner;
    private final DefaultedList<ItemStack> stacks = DefaultedList.ofSize(Backpack.SLOTS, ItemStack.EMPTY);
    private boolean loaded;

    public BackpackInv(PlayerEntity owner) {
        this.owner = owner;
    }

    private void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (owner instanceof ServerPlayerEntity sp) {
            List<ItemStack> saved = Backpack.contents(sp);
            for (int i = 0; i < Backpack.SLOTS && i < saved.size(); i++) {
                stacks.set(i, saved.get(i).copy());
            }
        }
    }

    @Override
    public int size() {
        return Backpack.SLOTS;
    }

    @Override
    public boolean isEmpty() {
        load();
        return stacks.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getStack(int slot) {
        load();
        return stacks.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        load();
        ItemStack r = Inventories.splitStack(stacks, slot, amount);
        if (!r.isEmpty()) {
            markDirty();
        }
        return r;
    }

    @Override
    public ItemStack removeStack(int slot) {
        load();
        ItemStack r = Inventories.removeStack(stacks, slot);
        markDirty();
        return r;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        load();
        stacks.set(slot, stack);
        markDirty();
    }

    @Override
    public void markDirty() {
        if (owner instanceof ServerPlayerEntity sp) {
            List<ItemStack> copy = new ArrayList<>(Backpack.SLOTS);
            for (ItemStack s : stacks) {
                copy.add(s.copy());
            }
            Backpack.setContents(sp, copy);
        }
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return true;
    }

    @Override
    public void clear() {
        load();
        stacks.clear();
        for (int i = 0; i < Backpack.SLOTS; i++) {
            stacks.add(ItemStack.EMPTY);
        }
        markDirty();
    }
}
