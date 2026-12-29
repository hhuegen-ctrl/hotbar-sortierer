package rucksack.launcher.api;

import java.util.function.Consumer;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.Slot;

/** Schnittstelle vom festen Teil zum austauschbaren Kern (Server und Client). */
public interface Api {
    /** Der feste Teil gibt dem Kern die Moeglichkeit, Slots an das Spieler-Inventar zu haengen. */
    void addSlots(PlayerEntity owner, Consumer<Slot> adder);
}
