package rucksack;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;

/** Multitool: Rechtsklick entrindet (Axt), macht Pfade (Schaufel) und Ackerland (Hacke). */
public class MultitoolItem extends Item {
    public MultitoolItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult r = Items.IRON_AXE.useOn(context);
        if (r.consumesAction()) {
            return r;
        }
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        Item first = sneaking ? Items.IRON_SHOVEL : Items.IRON_HOE;
        Item second = sneaking ? Items.IRON_HOE : Items.IRON_SHOVEL;
        r = first.useOn(context);
        if (r.consumesAction()) {
            return r;
        }
        return second.useOn(context);
    }
}
