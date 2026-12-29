package rucksack;

import net.minecraft.world.item.Item;

/** Sichel: erntet beim Abbauen von Gras, Blumen, Zuckerrohr und reifem Getreide gleich die Umgebung mit. */
public class SickleItem extends Item {
    public final int radius;

    public SickleItem(Properties settings, int radius) {
        super(settings);
        this.radius = radius;
    }
}
