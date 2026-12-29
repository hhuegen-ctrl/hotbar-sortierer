package rucksack;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Normales 9x6-Kistenfenster, aber gesperrte Slots und der Knopf unten sind nicht anfassbar. */
public class BackpackHandler extends GenericContainerScreenHandler {
    private final BackpackView view;
    private final ServerPlayerEntity owner;

    public BackpackHandler(int syncId, PlayerInventory playerInventory, BackpackView view, ServerPlayerEntity owner) {
        super(ScreenHandlerType.GENERIC_9X6, syncId, playerInventory, view, 6);
        this.view = view;
        this.owner = owner;
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (slotIndex >= 0 && slotIndex < BackpackView.TOTAL && view.isBlocked(slotIndex)) {
            if (slotIndex == BackpackView.UPGRADE_SLOT && actionType == SlotActionType.PICKUP
                    && player instanceof ServerPlayerEntity sp) {
                upgrade(sp);
            }
            sendContentUpdates();
            return;
        }
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public boolean canInsertIntoSlot(ItemStack stack, Slot slot) {
        if (slot.inventory == view && view.isBlocked(slot.getIndex())) {
            return false; // Doppelklick darf keine Platzhalter einsammeln
        }
        return super.canInsertIntoSlot(stack, slot);
    }

    private void upgrade(ServerPlayerEntity sp) {
        int level = Backpack.level(sp);
        if (Backpack.BASE_ROWS + level >= Backpack.MAX_ROWS) {
            sp.sendMessage(Text.literal("Dein Rucksack ist schon voll ausgebaut.").formatted(Formatting.GOLD), true);
            return;
        }
        if (!sp.isCreative() && sp.experienceLevel < Backpack.COST_LEVELS) {
            sp.sendMessage(Text.literal("Dir fehlen " + (Backpack.COST_LEVELS - sp.experienceLevel)
                    + " Level (Kosten: " + Backpack.COST_LEVELS + ").").formatted(Formatting.RED), true);
            return;
        }
        if (!sp.isCreative()) {
            sp.addExperienceLevels(-Backpack.COST_LEVELS);
        }
        Backpack.setLevel(sp, level + 1);
        view.refresh(false);
        sp.sendMessage(Text.literal("Rucksack ausgebaut: jetzt " + (Backpack.BASE_ROWS + level + 1) + " Reihen.")
                .formatted(Formatting.GREEN), true);
        sp.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
    }
}
