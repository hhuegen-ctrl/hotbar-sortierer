package rucksack;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;

/**
 * Hopper (und andere Rohre) duerfen das Lager eines Spawners leeren und fuellen. Erz-Bloecke, die gerade als
 * Erz-Lieferant im Lager liegen (bis zu MODULE_MAX je Sorte), bleiben dabei drin; nur Ueberschuss darf raus.
 */
public final class SpawnerStorage {
    private static boolean inited;

    private SpawnerStorage() {
    }

    /** Sicht des Lagers fuer Hopper: gleiche Slots wie das Lager, aber geschuetzte Erz-Bloecke koennen nicht entnommen werden. */
    static final class View implements WorldlyContainer {
        final Spawners.Entry e;
        final int[] all;

        View(Spawners.Entry e) {
            this.e = e;
            this.all = new int[e.box.getContainerSize()];
            for (int i = 0; i < all.length; i++) {
                all[i] = i;
            }
        }

        @Override
        public int[] getSlotsForFace(Direction dir) {
            return all;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
            return true;
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
            if (Spawners.DIAMOND_MOB.equals(e.mob)) {
                return true;   // der Diamant-Spawner liefert selbst Diamantbloecke, die muessen raus duerfen
            }
            for (Spawners.Module m : Spawners.MODULES) {
                if (stack.is(m.block())) {
                    int total = 0;
                    for (int i = 0; i < e.box.getContainerSize(); i++) {
                        if (e.box.getItem(i).is(m.block())) {
                            total += e.box.getItem(i).getCount();
                        }
                    }
                    return total > Spawners.MODULE_MAX;
                }
            }
            return true;
        }

        @Override public int getContainerSize() { return e.box.getContainerSize(); }
        @Override public boolean isEmpty() { return e.box.isEmpty(); }
        @Override public ItemStack getItem(int i) { return e.box.getItem(i); }
        @Override public ItemStack removeItem(int i, int n) { return e.box.removeItem(i, n); }
        @Override public ItemStack removeItemNoUpdate(int i) { return e.box.removeItemNoUpdate(i); }
        @Override public void setItem(int i, ItemStack s) { e.box.setItem(i, s); }
        @Override public void setChanged() { e.box.setChanged(); }
        @Override public boolean stillValid(Player p) { return e.box.stillValid(p); }
        @Override public void clearContent() { e.box.clearContent(); }
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        BlockEntityType<?> type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(Identifier.parse("minecraft:mob_spawner"));
        @SuppressWarnings("unchecked")
        BlockEntityType<SpawnerBlockEntity> st = (BlockEntityType<SpawnerBlockEntity>) type;
        ItemStorage.SIDED.registerForBlockEntity((be, dir) -> {
            Spawners.Entry e = Spawners.register(be);
            if (e.view == null) {
                e.view = new View(e);
            }
            return ContainerStorage.of((Container) e.view, dir);
        }, st);
    }
}
