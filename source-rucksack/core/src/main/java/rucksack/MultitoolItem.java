package rucksack;

import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;

/** Multitool: Rechtsklick entrindet (Axt), macht Pfade (Schaufel) und Ackerland (Hacke). */
public class MultitoolItem extends Item {
    public MultitoolItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        ActionResult r = Items.IRON_AXE.useOnBlock(context);
        if (r.isAccepted()) {
            return r;
        }
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isSneaking();
        Item first = sneaking ? Items.IRON_SHOVEL : Items.IRON_HOE;
        Item second = sneaking ? Items.IRON_HOE : Items.IRON_SHOVEL;
        r = first.useOnBlock(context);
        if (r.isAccepted()) {
            return r;
        }
        return second.useOnBlock(context);
    }
}
