package rucksack.launcher.api;

import java.util.function.Consumer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;

/** Schnittstelle vom festen Teil zum austauschbaren Kern (Server und Client). */
public interface Api {
    /** Der feste Teil gibt dem Kern die Moeglichkeit, Slots an das Spieler-Inventar zu haengen. */
    void addSlots(Player owner, Consumer<Slot> adder);
}
