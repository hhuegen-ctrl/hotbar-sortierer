package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

import net.minecraft.screen.slot.Slot;
import rucksack.launcher.api.SlotOps;

/** Macht die Hoehe eines Slots aenderbar (nur fuer die Anzeige im Inventar-Fenster). */
@Mixin(Slot.class)
public abstract class SlotMixin implements SlotOps {
    @Mutable
    @Final
    @Shadow
    public int y;

    @Override
    public void ruckSetY(int newY) {
        this.y = newY;
    }
}
