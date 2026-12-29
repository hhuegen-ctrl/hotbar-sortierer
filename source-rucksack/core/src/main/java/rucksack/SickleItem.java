package rucksack;

import net.minecraft.item.Item;

/** Sichel: erntet beim Abbauen von Gras, Blumen, Zuckerrohr und reifem Getreide gleich die Umgebung mit. */
public class SickleItem extends Item {
    public final int radius;

    public SickleItem(Settings settings, int radius) {
        super(settings);
        this.radius = radius;
    }
}
