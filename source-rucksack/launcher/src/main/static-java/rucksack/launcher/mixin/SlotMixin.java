package rucksack.launcher.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import rucksack.launcher.api.SlotOps;

/** Macht die Hoehe eines Slots aenderbar (nur fuer die Anzeige im Inventar-Fenster). */
@Mixin(Slot.class)
public abstract class SlotMixin implements SlotOps {
    @Mutable
    @Final
    @Shadow
    public int y;

    @Mutable
    @Final
    @Shadow
    public int x;

    @Override
    public void ruckSetX(int newX) {
        this.x = newX;
    }

    @Override
    public void ruckSetY(int newY) {
        this.y = newY;
    }
}
