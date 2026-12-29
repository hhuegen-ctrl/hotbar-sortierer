package hotbarsorter;

import java.util.function.Predicate;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

/** Was in einem Hotbar-Slot liegen soll. */
public enum Category {
    NONE("Leer", Items.BARRIER, s -> false),
    SWORD("Schwert", Items.DIAMOND_SWORD, s -> s.isIn(ItemTags.SWORDS)),
    AXE("Axt", Items.DIAMOND_AXE, s -> s.isIn(ItemTags.AXES)),
    PICKAXE("Spitzhacke", Items.DIAMOND_PICKAXE, s -> s.isIn(ItemTags.PICKAXES)),
    SHOVEL("Schaufel", Items.DIAMOND_SHOVEL, s -> s.isIn(ItemTags.SHOVELS)),
    MACE("Streitkolben", Items.MACE, s -> s.isOf(Items.MACE)),
    RANGED("Fernkampf", Items.BOW, s -> s.isOf(Items.BOW) || s.isOf(Items.CROSSBOW)),
    SHIELD("Schild", Items.SHIELD, s -> s.isOf(Items.SHIELD)),
    TOTEM("Totem", Items.TOTEM_OF_UNDYING, s -> s.isOf(Items.TOTEM_OF_UNDYING)),
    GOLDEN_APPLE("Goldapfel", Items.GOLDEN_APPLE,
            s -> s.isOf(Items.GOLDEN_APPLE) || s.isOf(Items.ENCHANTED_GOLDEN_APPLE)),
    ENDER_PEARL("Enderperle", Items.ENDER_PEARL, s -> s.isOf(Items.ENDER_PEARL)),
    POTION("Trank", Items.SPLASH_POTION,
            s -> s.isOf(Items.POTION) || s.isOf(Items.SPLASH_POTION) || s.isOf(Items.LINGERING_POTION)),
    WIND_CHARGE("Windstoß", Items.WIND_CHARGE, s -> s.isOf(Items.WIND_CHARGE)),
    WATER_BUCKET("Wassereimer", Items.WATER_BUCKET, s -> s.isOf(Items.WATER_BUCKET)),
    LAVA_BUCKET("Lavaeimer", Items.LAVA_BUCKET, s -> s.isOf(Items.LAVA_BUCKET)),
    COBWEB("Spinnennetz", Items.COBWEB, s -> s.isOf(Items.COBWEB)),
    ELYTRA("Elytra", Items.ELYTRA, s -> s.isOf(Items.ELYTRA)),
    FIREWORK("Feuerwerk", Items.FIREWORK_ROCKET, s -> s.isOf(Items.FIREWORK_ROCKET)),
    END_CRYSTAL("Kristall", Items.END_CRYSTAL, s -> s.isOf(Items.END_CRYSTAL)),
    OBSIDIAN("Obsidian", Items.OBSIDIAN, s -> s.isOf(Items.OBSIDIAN)),
    ANCHOR("Anker", Items.RESPAWN_ANCHOR, s -> s.isOf(Items.RESPAWN_ANCHOR)),
    GLOWSTONE("Glowstone", Items.GLOWSTONE, s -> s.isOf(Items.GLOWSTONE)),
    FOOD("Essen", Items.COOKED_BEEF, s -> s.contains(DataComponentTypes.FOOD)),
    BLOCK("Blöcke", Items.COBBLESTONE, s -> s.getItem() instanceof BlockItem);

    public final String label;
    private final Item icon;
    private final Predicate<ItemStack> matcher;
    private ItemStack iconStack;

    Category(String label, Item icon, Predicate<ItemStack> matcher) {
        this.label = label;
        this.icon = icon;
        this.matcher = matcher;
    }

    public boolean matches(ItemStack stack) {
        return !stack.isEmpty() && matcher.test(stack);
    }

    public ItemStack iconStack() {
        if (iconStack == null) {
            iconStack = new ItemStack(icon);
        }
        return iconStack;
    }

    public Category next(boolean backwards) {
        Category[] all = values();
        int i = (ordinal() + (backwards ? all.length - 1 : 1)) % all.length;
        return all[i];
    }

    public static Category fromName(String name) {
        if (name == null) {
            return NONE;
        }
        try {
            return valueOf(name);
        } catch (IllegalArgumentException e) {
            return NONE;
        }
    }
}
