package hotbarsorter;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Eine Regel fuer einen Hotbar-Slot: entweder eine Kategorie oder ein bestimmtes Item. */
public final class SlotRule {
    public static final String ITEM_PREFIX = "item:";

    private final Category category;
    private final Item item; // nur gesetzt, wenn die Regel ein bestimmtes Item ist
    private ItemStack iconStack;

    private SlotRule(Category category, Item item) {
        this.category = category;
        this.item = item;
    }

    public static SlotRule parse(String text) {
        if (text != null && text.startsWith(ITEM_PREFIX)) {
            Identifier id = Identifier.tryParse(text.substring(ITEM_PREFIX.length()));
            if (id != null && Registries.ITEM.containsId(id)) {
                Item it = Registries.ITEM.get(id);
                if (it != Items.AIR) {
                    return new SlotRule(Category.NONE, it);
                }
            }
            return new SlotRule(Category.NONE, null);
        }
        return new SlotRule(Category.fromName(text), null);
    }

    public static String toText(Item item) {
        return ITEM_PREFIX + Registries.ITEM.getId(item);
    }

    public boolean isItem() {
        return item != null;
    }

    public Category category() {
        return category;
    }

    public boolean isNone() {
        return item == null && category == Category.NONE;
    }

    public boolean matches(ItemStack stack) {
        if (item != null) {
            return !stack.isEmpty() && stack.isOf(item);
        }
        return category.matches(stack);
    }

    public String label() {
        if (item != null) {
            String n = item.getName().getString();
            return n.length() > 13 ? n.substring(0, 12) + "…" : n;
        }
        return category.label;
    }

    public ItemStack icon() {
        if (item != null) {
            if (iconStack == null) {
                iconStack = new ItemStack(item);
            }
            return iconStack;
        }
        return category.iconStack();
    }
}
